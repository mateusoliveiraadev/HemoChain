package com.hemochain.estoque.negocio.dominio.eventos;

/** Evento de dominio: uma bolsa disponivel vencida foi descartada. */
public record BolsaDescartada(Long bolsaId, String origem, String motivo, String retrato) {
}
