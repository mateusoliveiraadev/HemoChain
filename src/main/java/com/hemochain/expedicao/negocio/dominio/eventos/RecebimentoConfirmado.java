package com.hemochain.expedicao.negocio.dominio.eventos;

import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;

/** Evento de dominio: o hospital confirmou o recebimento (integro ou nao conforme). */
public record RecebimentoConfirmado(Long bolsaId, Long requisicaoId, CondicaoRecebimento condicao,
        String observacao, String origem) {
}
