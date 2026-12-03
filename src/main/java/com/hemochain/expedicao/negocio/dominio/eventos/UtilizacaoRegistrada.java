package com.hemochain.expedicao.negocio.dominio.eventos;

/** Evento de dominio: o hospital registrou o uso da bolsa recebida. */
public record UtilizacaoRegistrada(Long bolsaId, Long requisicaoId, String origem) {
}
