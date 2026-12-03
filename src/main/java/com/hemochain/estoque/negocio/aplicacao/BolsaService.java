package com.hemochain.estoque.negocio.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.estoque.negocio.dominio.Bolsa;
import com.hemochain.estoque.negocio.dominio.CodigoBolsa;
import com.hemochain.estoque.negocio.dominio.PrazosDeValidade;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;
import com.hemochain.estoque.negocio.dominio.VolumeMl;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaAtualizada;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaCadastrada;

/** Casos de uso do estoque: cadastrar, consultar e corrigir bolsas. As regras ficam no agregado Bolsa. */
@Service
public class BolsaService {
    static final String ORIGEM_GESTOR = "PERFIL:GESTOR_HEMOCENTRO";
    private final RepositorioDeBolsas bolsas;
    private final RepositorioDeAlertas alertas;
    private final ValidadeService validade;
    private final PrazosDeValidade prazos;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public BolsaService(RepositorioDeBolsas bolsas, RepositorioDeAlertas alertas, ValidadeService validade,
            PrazosDeValidade prazos, ApplicationEventPublisher eventos, Clock relogio) {
        this.bolsas = bolsas;
        this.alertas = alertas;
        this.validade = validade;
        this.prazos = prazos;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    @Transactional
    public FichaDaBolsa cadastrar(DadosDaBolsa dados) {
        LocalDate hoje = LocalDate.now(relogio);
        CodigoBolsa codigo = new CodigoBolsa(dados.codigo());
        if (bolsas.existeCodigo(codigo, null)) {
            throw new RegraDeNegocioViolada("Codigo de bolsa ja cadastrado.");
        }
        Bolsa bolsa = bolsas.salvar(Bolsa.cadastrar(codigo, dados.tipoComponente(), dados.tipoSanguineo(),
                new VolumeMl(dados.volumeMl()), dados.dataColeta(), hoje, prazos));
        eventos.publishEvent(new BolsaCadastrada(bolsa.id(), ORIGEM_GESTOR, bolsa.retrato()));
        validade.verificarBolsa(bolsa, hoje);
        return FichaDaBolsa.de(bolsa);
    }

    public List<FichaDaBolsa> listar(StatusBolsa status) {
        validade.verificar(LocalDate.now(relogio));
        return bolsas.listarPorValidade(status).stream().map(FichaDaBolsa::de).toList();
    }

    public FichaDaBolsa buscar(Long id) {
        validade.verificar(LocalDate.now(relogio));
        return bolsas.buscar(id).map(FichaDaBolsa::de).orElseThrow(BolsaService::naoEncontrada);
    }

    @Transactional
    public FichaDaBolsa atualizar(Long id, DadosDaBolsa dados) {
        LocalDate hoje = LocalDate.now(relogio);
        Bolsa bolsa = bolsas.buscarParaAlteracao(id).orElseThrow(BolsaService::naoEncontrada);
        String antes = bolsa.retrato();
        CodigoBolsa codigo = new CodigoBolsa(dados.codigo());
        bolsa.corrigirCadastro(codigo, dados.tipoComponente(), dados.tipoSanguineo(), new VolumeMl(dados.volumeMl()),
                dados.dataColeta(), hoje, prazos);
        if (bolsas.existeCodigo(codigo, id)) {
            throw new RegraDeNegocioViolada("Codigo de bolsa ja cadastrado.");
        }
        bolsas.salvar(bolsa);
        eventos.publishEvent(new BolsaAtualizada(id, ORIGEM_GESTOR, antes, bolsa.retrato()));
        alertas.removerDaBolsa(id);
        validade.verificarBolsa(bolsa, hoje);
        return FichaDaBolsa.de(bolsa);
    }

    static RecursoNaoEncontrado naoEncontrada() {
        return new RecursoNaoEncontrado("Bolsa nao encontrada.");
    }
}
