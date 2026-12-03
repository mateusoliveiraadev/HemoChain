package com.hemochain.estoque.negocio.dominio.eventos;

/** Evento de dominio: o cadastro de uma bolsa disponivel foi corrigido. */
public record BolsaAtualizada(Long bolsaId, String origem, String retratoAntes, String retratoDepois) {
}
