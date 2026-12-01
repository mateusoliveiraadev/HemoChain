package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDateTime;

/** Registro do descarte de uma bolsa. */
public record Descarte(LocalDateTime momento, String motivo, String responsavel) {
}
