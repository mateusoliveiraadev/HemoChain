package com.hemochain.expedicao.negocio.aplicacao;

import com.hemochain.expedicao.negocio.dominio.ContagemDoAtendimento;
import com.hemochain.requisicao.negocio.aplicacao.FichaDaRequisicao;

/** Porta para o contexto de requisicao. Implementada em expedicao.dados sobre a interface publica dele. */
public interface RequisicoesParaAtendimento {
    /** Bloqueia a requisicao; RecursoNaoEncontrado se nao existir. */
    RequisicaoAtendida bloquear(Long requisicaoId);

    /** Bloqueia e exige que a operacao venha do hospital da requisicao (AcessoNegado). */
    RequisicaoAtendida bloquearDoHospital(Long requisicaoId, Long hospitalId);

    /** Leitura: gestor ve qualquer requisicao; hospital so as proprias. */
    RequisicaoAtendida consultar(Long requisicaoId, boolean gestor, Long hospitalId);

    void exigirQuantidadePendente(Long requisicaoId, int entregasRegistradas);

    void atualizarSituacao(Long requisicaoId, ContagemDoAtendimento contagem);

    FichaDaRequisicao ficha(Long requisicaoId);
}
