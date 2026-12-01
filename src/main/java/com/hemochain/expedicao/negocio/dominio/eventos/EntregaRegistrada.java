package com.hemochain.expedicao.negocio.dominio.eventos;

/** Evento de dominio: o gestor atestou a entrega de uma bolsa ao hospital da requisicao. */
public record EntregaRegistrada(Long bolsaId, Long requisicaoId, Long hospitalId, String origem) {
}
