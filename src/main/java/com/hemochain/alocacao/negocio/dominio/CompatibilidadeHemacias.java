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

    public boolean podeDoarHemacias(TipoSanguineo doador, TipoSanguineo receptor) {
        exigir(doador, "doador");
        exigir(receptor, "receptor");
        return aboCompativel(doador, receptor) && rhCompativel(doador, receptor);
    }

    public List<TipoSanguineo> doadoresCompativeis(TipoSanguineo receptor) {
        exigir(receptor, "receptor");
        return Arrays.stream(TipoSanguineo.values())
                .filter(doador -> podeDoarHemacias(doador, receptor))
                .toList();
    }

    // O doa para qualquer grupo; AB recebe de qualquer grupo; demais so para o mesmo grupo.
    private boolean aboCompativel(TipoSanguineo doador, TipoSanguineo receptor) {
        return "O".equals(doador.getAbo())
                || "AB".equals(receptor.getAbo())
                || doador.getAbo().equals(receptor.getAbo());
    }

    // Doador Rh+ so doa para receptor Rh+.
    private boolean rhCompativel(TipoSanguineo doador, TipoSanguineo receptor) {
        return !doador.isRhPositivo() || receptor.isRhPositivo();
    }

    private void exigir(TipoSanguineo tipo, String papel) {
        if (tipo == null) {
            throw new DadoInvalido("Tipo sanguineo do " + papel + " e obrigatorio.");
        }
    }
}
