package com.hemochain.requisicao.negocio.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;
import com.hemochain.requisicao.negocio.dominio.Requisicao;
import com.hemochain.requisicao.negocio.dominio.ResumoDoAtendimento;

/**
 * Interface publica da requisicao para a expedicao. As regras de hospital, quantidade e situacao
 * continuam na raiz Requisicao; a expedicao so informa o resumo do atendimento.
 */
@Service
public class AtendimentoDaRequisicao {
    private final RepositorioDeRequisicoes requisicoes;
    private final RequisicaoService requisicaoService;

    public AtendimentoDaRequisicao(RepositorioDeRequisicoes requisicoes, RequisicaoService requisicaoService) {
        this.requisicoes = requisicoes;
        this.requisicaoService = requisicaoService;
    }

    /** Bloqueia a requisicao (serializa entregas e confirmacoes) e confere o hospital, se informado. */
    @Transactional(propagation = Propagation.MANDATORY)
    public RequisicaoParaAtendimento bloquear(Long requisicaoId) {
        return paraAtendimento(carregarParaAlteracao(requisicaoId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public RequisicaoParaAtendimento bloquearDoHospital(Long requisicaoId, Long hospitalId) {
        Requisicao requisicao = carregarParaAlteracao(requisicaoId);
        requisicao.exigirHospital(hospitalId);
        return paraAtendimento(requisicao);
    }

    @Transactional(readOnly = true)
    public RequisicaoParaAtendimento consultar(Long requisicaoId, boolean gestor, Long hospitalId) {
        Requisicao requisicao = requisicoes.buscar(requisicaoId).orElseThrow(AtendimentoDaRequisicao::naoEncontrada);
        if (!gestor) {
            requisicao.exigirHospital(hospitalId);
        }
        return paraAtendimento(requisicao);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void exigirQuantidadePendente(Long requisicaoId, int entregasRegistradas) {
        carregarParaAlteracao(requisicaoId).exigirQuantidadePendente(entregasRegistradas);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void atualizarSituacao(Long requisicaoId, ResumoDoAtendimento resumo) {
        Requisicao requisicao = carregarParaAlteracao(requisicaoId);
        requisicao.atualizarSituacao(resumo);
        requisicoes.salvar(requisicao);
    }

    @Transactional(readOnly = true)
    public FichaDaRequisicao ficha(Long requisicaoId) {
        return requisicaoService.ficha(requisicoes.buscar(requisicaoId)
                .orElseThrow(AtendimentoDaRequisicao::naoEncontrada));
    }

    private Requisicao carregarParaAlteracao(Long id) {
        return requisicoes.buscarParaAlteracao(id).orElseThrow(AtendimentoDaRequisicao::naoEncontrada);
    }

    private static RequisicaoParaAtendimento paraAtendimento(Requisicao r) {
        return new RequisicaoParaAtendimento(r.id(), r.hospitalId(), r.tipoComponente(), r.tipoSanguineo(),
                r.quantidade());
    }

    private static RecursoNaoEncontrado naoEncontrada() {
        return new RecursoNaoEncontrado("Requisicao nao encontrada.");
    }
}
