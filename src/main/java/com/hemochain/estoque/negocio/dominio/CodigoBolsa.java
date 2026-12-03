package com.hemochain.estoque.negocio.dominio;

import java.util.Locale;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Identificador unico da bolsa no estoque: sem espacos nas pontas, em maiusculas, ate 60 caracteres. */
public record CodigoBolsa(String valor) {
    public static final int TAMANHO_MAXIMO = 60;

    public CodigoBolsa {
        if (valor == null || valor.isBlank()) {
            throw new DadoInvalido("Informe o codigo da bolsa.");
        }
        valor = valor.trim().toUpperCase(Locale.ROOT);
        if (valor.length() > TAMANHO_MAXIMO) {
            throw new DadoInvalido("Codigo da bolsa deve ter ate " + TAMANHO_MAXIMO + " caracteres.");
        }
    }
}
