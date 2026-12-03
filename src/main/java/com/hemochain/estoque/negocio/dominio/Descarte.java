package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDateTime;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Registro do descarte de uma bolsa: quando, por que e por quem. */
public record Descarte(LocalDateTime momento, String motivo, String responsavel) {
    public Descarte {
        if (momento == null || motivo == null || motivo.isBlank() || responsavel == null || responsavel.isBlank()) {
            throw new DadoInvalido("Descarte exige momento, motivo e responsavel.");
        }
    }
}
