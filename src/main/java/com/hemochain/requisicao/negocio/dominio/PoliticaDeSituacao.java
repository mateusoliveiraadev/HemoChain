package com.hemochain.requisicao.negocio.dominio;

/**
 * Politica pura que deriva a situacao da requisicao a partir do resumo do atendimento.
 * Precedencia: pendencia de recebimento > nao conformidade > utilizacao > recebimento > entrega.
 */
public final class PoliticaDeSituacao {
    private PoliticaDeSituacao() {
    }

    public static StatusRequisicao situacao(int quantidade, ResumoDoAtendimento resumo) {
        if (resumo.pendenciaDeRecebimento()) return StatusRequisicao.RECEBIMENTO_PENDENTE;
        if (resumo.naoConformidade()) return StatusRequisicao.NAO_CONFORME;
        if (resumo.utilizadas() == quantidade) return StatusRequisicao.UTILIZADA;
        if (resumo.utilizadas() > 0) return StatusRequisicao.PARCIALMENTE_UTILIZADA;
        if (resumo.recebidas() == quantidade) return StatusRequisicao.RECEBIDA;
        if (resumo.recebidas() > 0) return StatusRequisicao.PARCIALMENTE_RECEBIDA;
        if (resumo.entregues() == quantidade) return StatusRequisicao.ENTREGUE;
        if (resumo.entregues() > 0) return StatusRequisicao.PARCIALMENTE_ENTREGUE;
        return StatusRequisicao.SOLICITADA;
    }
}
