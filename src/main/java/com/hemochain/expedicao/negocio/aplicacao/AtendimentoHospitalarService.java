package com.hemochain.expedicao.negocio.aplicacao;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import io.micrometer.core.annotation.Counted;
import io.micrometer.observation.annotation.Observed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;
import com.hemochain.expedicao.negocio.dominio.ContagemDoAtendimento;
import com.hemochain.expedicao.negocio.dominio.Entrega;
import com.hemochain.expedicao.negocio.dominio.PrazoDeConfirmacao;
import com.hemochain.expedicao.negocio.dominio.RegraDeAssociacao;
import com.hemochain.expedicao.negocio.dominio.eventos.ConfirmacaoAtrasada;
import com.hemochain.expedicao.negocio.dominio.eventos.EntregaRegistrada;
import com.hemochain.expedicao.negocio.dominio.eventos.RecebimentoConfirmado;
import com.hemochain.expedicao.negocio.dominio.eventos.UtilizacaoRegistrada;
import com.hemochain.requisicao.negocio.aplicacao.FichaDaRequisicao;

/**
 * Casos de uso da expedicao (US10): atestar entrega, confirmar recebimento, registrar utilizacao e
 * sinalizar confirmacoes atrasadas. Coordena requisicao e estoque pelas portas, na mesma transacao.
 */
@Service
public class AtendimentoHospitalarService {
    private static final Logger log = LoggerFactory.getLogger(AtendimentoHospitalarService.class);
    static final String ORIGEM_PENDENCIAS = "SISTEMA:PENDENCIAS";
    private final RequisicoesParaAtendimento requisicoes;
    private final EstoqueParaExpedicao estoque;
    private final RepositorioDeEntregas entregas;
    private final CompatibilidadeParaEntrega compatibilidade;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;
    private final PrazoDeConfirmacao prazo;

    public AtendimentoHospitalarService(RequisicoesParaAtendimento requisicoes, EstoqueParaExpedicao estoque,
            RepositorioDeEntregas entregas, CompatibilidadeParaEntrega compatibilidade,
            ApplicationEventPublisher eventos, Clock relogio,
            @Value("${recebimento.prazo:PT24H}") Duration prazo) {
        this.requisicoes = requisicoes;
        this.estoque = estoque;
        this.entregas = entregas;
        this.compatibilidade = compatibilidade;
        this.eventos = eventos;
        this.relogio = relogio;
        this.prazo = new PrazoDeConfirmacao(prazo);
    }

    @Counted(value = "hemochain.entrega.tentativas", description = "Tentativas de registrar entrega, separadas por resultado do metodo; nao comprova commit")
    @Observed(name = "hemochain.entrega.registro", contextualName = "registrar-entrega")
    @Transactional
    public Entrega registrarEntrega(Long requisicaoId, Long bolsaId) {
        log.info("Tentativa de registrar entrega hospitalar");
        RequisicaoAtendida requisicao = requisicoes.bloquear(requisicaoId);
        requisicoes.exigirQuantidadePendente(requisicao.id(), entregas.daRequisicao(requisicao.id()).size());
        BolsaParaEntrega bolsa = estoque.bloquear(bolsaId);
        RegraDeAssociacao.exigirAssociacaoPermitida(requisicao.tipoComponente(), bolsa.tipoComponente(),
                compatibilidade.podeDoarHemacias(bolsa.tipoSanguineo(), requisicao.tipoSanguineo()));
        estoque.registrarEntrega(bolsaId);
        Entrega entrega = entregas.salvar(Entrega.registrar(requisicao.id(), bolsaId, agora(), prazo));
        eventos.publishEvent(new EntregaRegistrada(bolsaId, requisicao.id(), requisicao.hospitalId(),
                entrega.origemEntrega()));
        atualizarSituacao(requisicao.id());
        log.info("Registro de entrega processado; commit sujeito a transacao");
        return entrega;
    }

    @Observed(name = "hemochain.entrega.recebimento", contextualName = "confirmar-recebimento")
    @Transactional
    public Entrega receber(Long requisicaoId, Long entregaId, Long hospitalId,
            CondicaoRecebimento condicao, String observacao) {
        RequisicaoAtendida requisicao = requisicoes.bloquearDoHospital(requisicaoId, hospitalId);
        Entrega entrega = buscarEntrega(requisicao.id(), entregaId);
        String origem = origemHospital(hospitalId);
        entrega.receber(condicao, observacao, agora(), origem);
        if (condicao == CondicaoRecebimento.INTEGRA) {
            estoque.confirmarRecebimentoIntegro(entrega.bolsaId());
        } else {
            estoque.bloquearPorNaoConformidade(entrega.bolsaId());
        }
        entregas.salvar(entrega);
        eventos.publishEvent(new RecebimentoConfirmado(entrega.bolsaId(), requisicao.id(), condicao, observacao, origem));
        atualizarSituacao(requisicao.id());
        return entrega;
    }

    @Transactional
    public Entrega utilizar(Long requisicaoId, Long entregaId, Long hospitalId) {
        RequisicaoAtendida requisicao = requisicoes.bloquearDoHospital(requisicaoId, hospitalId);
        Entrega entrega = buscarEntrega(requisicao.id(), entregaId);
        String origem = origemHospital(hospitalId);
        entrega.utilizar(agora(), origem);
        estoque.registrarUtilizacao(entrega.bolsaId());
        entregas.salvar(entrega);
        eventos.publishEvent(new UtilizacaoRegistrada(entrega.bolsaId(), requisicao.id(), origem));
        atualizarSituacao(requisicao.id());
        return entrega;
    }

    @Transactional(readOnly = true)
    public List<Entrega> listar(Long requisicaoId, boolean gestor, Long hospitalId) {
        requisicoes.consultar(requisicaoId, gestor, hospitalId);
        return entregas.daRequisicao(requisicaoId);
    }

    @Transactional
    public List<Entrega> verificarPendencias() {
        Instant agora = agora();
        // Mesmo bloqueio do recebimento; revalida a condicao apos adquirir o lock.
        for (Long id : entregas.requisicoesComConfirmacaoAtrasada(agora)) {
            requisicoes.bloquear(id);
            for (Entrega entrega : entregas.daRequisicao(id)) {
                if (entrega.alertarAtraso(agora)) {
                    entregas.salvar(entrega);
                    eventos.publishEvent(new ConfirmacaoAtrasada(entrega.bolsaId(), id, entrega.prazoConfirmacao(),
                            ORIGEM_PENDENCIAS));
                }
            }
            atualizarSituacao(id);
        }
        return entregas.pendentesComAlerta();
    }

    /** Monta a leitura com requisicao e bolsa para a API. */
    @Transactional(readOnly = true)
    public List<EntregaDetalhada> detalhar(List<Entrega> lista) {
        Map<Long, FichaDaRequisicao> fichas = lista.stream().map(Entrega::requisicaoId).distinct()
                .collect(Collectors.toMap(Function.identity(), requisicoes::ficha));
        return lista.stream()
                .map(e -> EntregaDetalhada.de(e, fichas.get(e.requisicaoId()), estoque.ficha(e.bolsaId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public EntregaDetalhada detalhar(Entrega entrega) {
        return detalhar(List.of(entrega)).get(0);
    }

    private void atualizarSituacao(Long requisicaoId) {
        requisicoes.atualizarSituacao(requisicaoId, ContagemDoAtendimento.de(entregas.daRequisicao(requisicaoId)));
    }

    private Entrega buscarEntrega(Long requisicaoId, Long entregaId) {
        return entregas.buscar(entregaId).filter(e -> e.requisicaoId().equals(requisicaoId))
                .orElseThrow(() -> new RecursoNaoEncontrado("Entrega nao encontrada nesta requisicao."));
    }

    private static String origemHospital(Long id) { return "PERFIL:HOSPITAL_SOLICITANTE;HOSPITAL:" + id; }
    private Instant agora() { return relogio.instant().truncatedTo(ChronoUnit.MICROS); }
}
