package com.hemochain.service;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

import com.hemochain.compartilhado.dominio.*;
import java.time.*;
import java.util.List;
import io.micrometer.core.annotation.Counted;
import io.micrometer.observation.annotation.Observed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.hemochain.entity.*;
import com.hemochain.repository.*;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.MovimentacaoDeEstoque;
import com.hemochain.estoque.dados.BolsaJpa;
import com.hemochain.rastreabilidade.negocio.aplicacao.RastreabilidadeService;
import com.hemochain.rastreabilidade.negocio.dominio.TipoEventoBolsa;

@Service
public class AtendimentoHospitalarService {
    private static final Logger log = LoggerFactory.getLogger(AtendimentoHospitalarService.class);
    private final RequisicaoRepository requisicoes;
    private final MovimentacaoDeEstoque estoque;
    private final jakarta.persistence.EntityManager em;
    private final EntregaHospitalarRepository entregas;
    private final CompatibilidadeHemacias compatibilidade;
    private final RastreabilidadeService rastreabilidade;
    private final Clock relogio;
    private final Duration prazo;

    public AtendimentoHospitalarService(RequisicaoRepository requisicoes, MovimentacaoDeEstoque estoque,
            jakarta.persistence.EntityManager em,
            EntregaHospitalarRepository entregas, CompatibilidadeHemacias compatibilidade,
            RastreabilidadeService rastreabilidade, Clock relogio,
            @Value("${recebimento.prazo:PT24H}") Duration prazo) {
        if (prazo.isZero() || prazo.isNegative()) throw new IllegalArgumentException("Prazo deve ser positivo.");
        this.requisicoes = requisicoes;
        this.estoque = estoque;
        this.em = em;
        this.entregas = entregas;
        this.compatibilidade = compatibilidade;
        this.rastreabilidade = rastreabilidade;
        this.relogio = relogio;
        this.prazo = prazo;
    }

    @Counted(value = "hemochain.entrega.tentativas", description = "Tentativas de registrar entrega, separadas por resultado do metodo; nao comprova commit")
    @Observed(name = "hemochain.entrega.registro", contextualName = "registrar-entrega")
    @Transactional
    public EntregaHospitalar registrarEntrega(Long requisicaoId, Long bolsaId) {
        log.info("Tentativa de registrar entrega hospitalar");
        RequisicaoHospitalar r = bloquear(requisicaoId);
        List<EntregaHospitalar> existentes = entregas.findByRequisicaoIdOrderByEntregueEmAscIdAsc(r.getId());
        if (existentes.size() >= r.getQuantidade()) conflito("Quantidade solicitada ja atendida.");
        FichaDaBolsa b = estoque.bloquear(bolsaId);
        if (b.status() != StatusBolsa.DISPONIVEL || !b.validade().isAfter(hoje())) {
            conflito("A entrega exige bolsa disponivel e valida.");
        }
        // A tabela ABO/Rh existente aplica-se somente a hemacias: nao generalizar para plasma/plaquetas.
        if (r.getTipoComponente() != TipoComponente.CONCENTRADO_HEMACIAS
                || b.tipoComponente() != TipoComponente.CONCENTRADO_HEMACIAS) {
            conflito("Nesta entrega, a associacao hospitalar suporta somente concentrado de hemacias.");
        }
        if (!compatibilidade.podeDoarHemacias(b.tipoSanguineo(), r.getTipoSanguineo())) {
            conflito("Bolsa incompativel com o receptor.");
        }
        Instant agora = agora();
        estoque.registrarEntrega(bolsaId);
        EntregaHospitalar entrega = entregas.save(new EntregaHospitalar(r, em.getReference(BolsaJpa.class, bolsaId), agora, agora.plus(prazo)));
        rastreabilidade.registrar(bolsaId, TipoEventoBolsa.ENTREGA_REGISTRADA, entrega.getOrigemEntrega(),
                "Atestacao de entrega ocorrida; requisicao=" + r.getId() + "; hospital=" + r.getHospital().getId());
        atualizarStatus(r);
        log.info("Registro de entrega processado; commit sujeito a transacao");
        return entrega;
    }

    @Observed(name = "hemochain.entrega.recebimento", contextualName = "confirmar-recebimento")
    @Transactional
    public EntregaHospitalar receber(Long requisicaoId, Long entregaId, Long hospitalId,
            CondicaoRecebimento condicao, String observacao) {
        RequisicaoHospitalar r = bloquear(requisicaoId);
        exigirHospital(r, hospitalId);
        EntregaHospitalar e = buscarEntrega(r, entregaId);
        if (e.getRecebidaEm() != null) conflito("Recebimento ja confirmado.");
        if (condicao == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a condicao.");
        FichaDaBolsa b = estoque.bloquear(e.getBolsa().getId());
        if (b.status() != StatusBolsa.ENTREGUE) conflito("Bolsa nao esta entregue.");
        if (condicao == CondicaoRecebimento.NAO_CONFORME && (observacao == null || observacao.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Descreva a nao conformidade.");
        }
        if (condicao == CondicaoRecebimento.INTEGRA && !b.validade().isAfter(hoje())) {
            conflito("Bolsa vencida: registre recebimento nao conforme.");
        }
        String origem = origemHospital(hospitalId);
        e.receber(condicao, observacao, agora(), origem);
        if (condicao == CondicaoRecebimento.INTEGRA) estoque.confirmarRecebimentoIntegro(b.id());
        else estoque.bloquearPorNaoConformidade(b.id());
        rastreabilidade.registrar(b.id(), condicao == CondicaoRecebimento.INTEGRA
                ? TipoEventoBolsa.RECEBIDA : TipoEventoBolsa.RECEBIDA_NAO_CONFORME, origem,
                "requisicao=" + r.getId() + "; condicao=" + condicao + "; observacao=" + (observacao == null ? "" : observacao));
        atualizarStatus(r);
        return e;
    }

    @Transactional
    public EntregaHospitalar utilizar(Long requisicaoId, Long entregaId, Long hospitalId) {
        RequisicaoHospitalar r = bloquear(requisicaoId);
        exigirHospital(r, hospitalId);
        EntregaHospitalar e = buscarEntrega(r, entregaId);
        FichaDaBolsa b = estoque.bloquear(e.getBolsa().getId());
        if (e.getRecebidaEm() == null || e.getCondicao() != CondicaoRecebimento.INTEGRA
                || e.getUtilizadaEm() != null || b.status() != StatusBolsa.RECEBIDA
                || !b.validade().isAfter(hoje())) {
            conflito("Uso exige recebimento integro, bolsa valida e ainda nao utilizada.");
        }
        String origem = origemHospital(hospitalId);
        e.utilizar(agora(), origem);
        estoque.registrarUtilizacao(b.id());
        rastreabilidade.registrar(b.id(), TipoEventoBolsa.UTILIZADA, origem, "requisicao=" + r.getId());
        atualizarStatus(r);
        return e;
    }

    @Transactional(readOnly = true)
    public List<EntregaHospitalar> listar(Long requisicaoId, boolean gestor, Long hospitalId) {
        RequisicaoHospitalar r = requisicoes.findById(requisicaoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisicao nao encontrada."));
        if (!gestor) exigirHospital(r, hospitalId);
        return entregas.findByRequisicaoIdOrderByEntregueEmAscIdAsc(requisicaoId);
    }

    @Transactional
    public List<EntregaHospitalar> verificarPendencias() {
        Instant agora = agora();
        // Mesmo bloqueio do recebimento; revalida a condicao apos adquirir o lock.
        for (Long id : entregas.requisicoesAtrasadas(agora)) {
            RequisicaoHospitalar r = bloquear(id);
            for (EntregaHospitalar e : entregas.findByRequisicaoIdOrderByEntregueEmAscIdAsc(id)) {
                if (e.getRecebidaEm() == null && e.getPrazoConfirmacao().isBefore(agora) && e.getAlertaEm() == null) {
                    e.alertar(agora);
                    rastreabilidade.registrar(e.getBolsa().getId(), TipoEventoBolsa.CONFIRMACAO_ATRASADA,
                            "SISTEMA:PENDENCIAS", "requisicao=" + id + "; prazo=" + e.getPrazoConfirmacao());
                }
            }
            atualizarStatus(r);
        }
        return entregas.findByRecebidaEmIsNullAndAlertaEmIsNotNullOrderByPrazoConfirmacaoAsc();
    }

    private void atualizarStatus(RequisicaoHospitalar r) {
        List<EntregaHospitalar> lista = entregas.findByRequisicaoIdOrderByEntregueEmAscIdAsc(r.getId());
        long recebidas = lista.stream().filter(e -> e.getRecebidaEm() != null).count();
        long usadas = lista.stream().filter(e -> e.getUtilizadaEm() != null).count();
        StatusRequisicao status;
        if (lista.stream().anyMatch(e -> e.getRecebidaEm() == null && e.getAlertaEm() != null)) {
            status = StatusRequisicao.RECEBIMENTO_PENDENTE;
        } else if (lista.stream().anyMatch(e -> e.getCondicao() == CondicaoRecebimento.NAO_CONFORME)) {
            status = StatusRequisicao.NAO_CONFORME;
        } else if (usadas == r.getQuantidade()) status = StatusRequisicao.UTILIZADA;
        else if (usadas > 0) status = StatusRequisicao.PARCIALMENTE_UTILIZADA;
        else if (recebidas == r.getQuantidade()) status = StatusRequisicao.RECEBIDA;
        else if (recebidas > 0) status = StatusRequisicao.PARCIALMENTE_RECEBIDA;
        else if (lista.size() == r.getQuantidade()) status = StatusRequisicao.ENTREGUE;
        else if (!lista.isEmpty()) status = StatusRequisicao.PARCIALMENTE_ENTREGUE;
        else status = StatusRequisicao.SOLICITADA;
        r.setStatus(status);
    }

    private RequisicaoHospitalar bloquear(Long id) {
        return requisicoes.buscarParaAtualizacao(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Requisicao nao encontrada."));
    }
    private EntregaHospitalar buscarEntrega(RequisicaoHospitalar r, Long id) {
        return entregas.findById(id).filter(e -> e.getRequisicao().getId().equals(r.getId())).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Entrega nao encontrada nesta requisicao."));
    }
    public static void exigirHospital(RequisicaoHospitalar r, Long hospitalId) {
        if (hospitalId == null || !r.getHospital().getId().equals(hospitalId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operacao restrita ao hospital da requisicao.");
        }
    }
    private static String origemHospital(Long id) { return "PERFIL:HOSPITAL_SOLICITANTE;HOSPITAL:" + id; }
    private LocalDate hoje() { return LocalDate.now(relogio); }
    private Instant agora() { return relogio.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS); }
    private static void conflito(String mensagem) { throw new ResponseStatusException(HttpStatus.CONFLICT, mensagem); }
}
