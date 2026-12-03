package com.hemochain.estoque.negocio.aplicacao;

import java.time.LocalDateTime;

/** Alerta ativo de validade, com a bolsa que o originou. */
public record AlertaDeValidade(Long id, FichaDaBolsa bolsa, int limiarDias, LocalDateTime dataCriacao) {
}
