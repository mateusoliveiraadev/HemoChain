package com.hemochain.expedicao.negocio.aplicacao;

import java.time.Instant;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;
import com.hemochain.expedicao.negocio.dominio.Entrega;
import com.hemochain.requisicao.negocio.aplicacao.FichaDaRequisicao;

/** Leitura da entrega com a requisicao e a bolsa (mesmo contrato JSON anterior). */
public record EntregaDetalhada(Long id, FichaDaRequisicao requisicao, FichaDaBolsa bolsa, Instant entregueEm,
        Instant prazoConfirmacao, String origemEntrega, Instant recebidaEm, String origemRecebimento,
        CondicaoRecebimento condicao, String observacao, Instant utilizadaEm, String origemUtilizacao,
        Instant alertaEm) {

    static EntregaDetalhada de(Entrega e, FichaDaRequisicao requisicao, FichaDaBolsa bolsa) {
        return new EntregaDetalhada(e.id(), requisicao, bolsa, e.entregueEm(), e.prazoConfirmacao(),
                e.origemEntrega(), e.recebidaEm(), e.origemRecebimento(), e.condicao(), e.observacao(),
                e.utilizadaEm(), e.origemUtilizacao(), e.alertaEm());
    }
}
