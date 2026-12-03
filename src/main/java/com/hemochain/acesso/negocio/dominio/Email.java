package com.hemochain.acesso.negocio.dominio;

import java.util.Locale;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** E-mail do usuario, normalizado (sem espacos nas pontas e em minusculas). */
public record Email(String valor) {
    public Email {
        if (valor == null || valor.isBlank()) {
            throw new DadoInvalido("Informe o e-mail.");
        }
        valor = valor.trim().toLowerCase(Locale.ROOT);
        int arroba = valor.indexOf('@');
        if (arroba < 1 || arroba != valor.lastIndexOf('@') || arroba == valor.length() - 1) {
            throw new DadoInvalido("E-mail invalido.");
        }
    }
}
