package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDate;

/** Periodo entre a coleta e o vencimento da bolsa. */
public record Validade(LocalDate dataColeta, LocalDate vencimento) {
    public boolean vencidaEm(LocalDate hoje) {
        return false;
    }

    public long diasRestantes(LocalDate hoje) {
        return -1;
    }
}
