package com.hemochain.compartilhado.dominio;

public enum TipoSanguineo {
    A_POSITIVO("A", true),
    A_NEGATIVO("A", false),
    B_POSITIVO("B", true),
    B_NEGATIVO("B", false),
    AB_POSITIVO("AB", true),
    AB_NEGATIVO("AB", false),
    O_POSITIVO("O", true),
    O_NEGATIVO("O", false);

    private final String abo;
    private final boolean rhPositivo;

    TipoSanguineo(String abo, boolean rhPositivo) {
        this.abo = abo;
        this.rhPositivo = rhPositivo;
    }

    /** Cria o tipo a partir do nome (ex.: "O_NEGATIVO"). */
    public static TipoSanguineo de(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new DadoInvalido("Informe o tipo sanguineo.");
        }
        try {
            return valueOf(nome.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException desconhecido) {
            throw new DadoInvalido("Tipo sanguineo desconhecido: " + nome.trim());
        }
    }

    public String getAbo() {
        return abo;
    }

    public boolean isRhPositivo() {
        return rhPositivo;
    }
}
