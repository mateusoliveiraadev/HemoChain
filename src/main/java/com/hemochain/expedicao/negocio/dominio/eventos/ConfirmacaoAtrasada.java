package com.hemochain.expedicao.negocio.dominio.eventos;

import java.time.Instant;

/** Evento de dominio: a entrega passou do prazo sem confirmacao de recebimento. */
public record ConfirmacaoAtrasada(Long bolsaId, Long requisicaoId, Instant prazoConfirmacao, String origem) {
}
