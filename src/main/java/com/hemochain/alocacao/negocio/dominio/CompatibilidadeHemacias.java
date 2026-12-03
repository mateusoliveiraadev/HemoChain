package com.hemochain.alocacao.negocio.dominio;

import java.util.Arrays;
import java.util.List;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/**
 * Politica de dominio: compatibilidade ABO/Rh para concentrado de hemacias.
 * Regra DIDATICA, nao e protocolo clinico oficial. Java puro, sem estado.
 */
public final class CompatibilidadeHemacias {

    // Mesma ordem de bolsa.h em C. Nao usamos ordinal(): os enums das linguagens diferem.
    // Linhas = doadores; colunas = receptores. Regra exclusiva de hemacias.
    private static final boolean[][] MATRIZ = {
        {true, true, true, true, true, true, true, true},       // O-
        {false, true, false, true, false, true, false, true},   // O+
        {false, false, true, true, false, false, true, true},   // A-
        {false, false, false, true, false, false, false, true}, // A+
        {false, false, false, false, true, true, true, true},   // B-
        {false, false, false, false, false, true, false, true}, // B+
        {false, false, false, false, false, false, true, true}, // AB-
        {false, false, false, false, false, false, false, true} // AB+
    };

    public boolean podeDoarHemacias(TipoSanguineo doador, TipoSanguineo receptor) {
        exigir(doador, "doador");
        exigir(receptor, "receptor");
        return MATRIZ[indice(doador)][indice(receptor)];
    }

    public List<TipoSanguineo> doadoresCompativeis(TipoSanguineo receptor) {
        exigir(receptor, "receptor");
        return Arrays.stream(TipoSanguineo.values())
                .filter(doador -> podeDoarHemacias(doador, receptor))
                .toList();
    }

    private int indice(TipoSanguineo tipo) {
        return switch (tipo) {
            case O_NEGATIVO -> 0;
            case O_POSITIVO -> 1;
            case A_NEGATIVO -> 2;
            case A_POSITIVO -> 3;
            case B_NEGATIVO -> 4;
            case B_POSITIVO -> 5;
            case AB_NEGATIVO -> 6;
            case AB_POSITIVO -> 7;
        };
    }

    private void exigir(TipoSanguineo tipo, String papel) {
        if (tipo == null) {
            throw new DadoInvalido("Tipo sanguineo do " + papel + " e obrigatorio.");
        }
    }
}
