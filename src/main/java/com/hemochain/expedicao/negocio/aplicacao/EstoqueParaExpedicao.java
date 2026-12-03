package com.hemochain.expedicao.negocio.aplicacao;

import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;

/**
 * Porta para o contexto de estoque. As transicoes (entregue, recebida, bloqueada, utilizada) sao
 * decididas pela raiz Bolsa do estoque; a expedicao so as solicita.
 */
public interface EstoqueParaExpedicao {
    /** Bloqueia a bolsa ate o fim da transacao; RecursoNaoEncontrado se nao existir. */
    BolsaParaEntrega bloquear(Long bolsaId);

    void registrarEntrega(Long bolsaId);

    void confirmarRecebimentoIntegro(Long bolsaId);

    void bloquearPorNaoConformidade(Long bolsaId);

    void registrarUtilizacao(Long bolsaId);

    FichaDaBolsa ficha(Long bolsaId);
}
