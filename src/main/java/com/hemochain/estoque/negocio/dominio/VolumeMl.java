package com.hemochain.estoque.negocio.dominio;

import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Volume da bolsa em mililitros, de 1 a 10000. */
public record VolumeMl(int valor) {
    public static final int MINIMO = 1;
    public static final int MAXIMO = 10_000;

    public VolumeMl {
        if (valor < MINIMO || valor > MAXIMO) {
            throw new DadoInvalido("Volume deve estar entre " + MINIMO + " e " + MAXIMO + " mL.");
        }
    }
}
