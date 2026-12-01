package com.hemochain.estoque.negocio.dominio.eventos;

/** Evento de dominio: uma bolsa entrou no estoque. */
public record BolsaCadastrada(Long bolsaId, String origem, String retrato) {
}
