package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Periodo entre a coleta e o vencimento. A bolsa esta vencida no dia do vencimento e depois dele. */
public record Validade(LocalDate dataColeta, LocalDate vencimento) {
    public Validade {
        if (dataColeta == null || vencimento == null) {
            throw new DadoInvalido("Validade exige data de coleta e vencimento.");
        }
        if (!vencimento.isAfter(dataColeta)) {
            throw new DadoInvalido("Vencimento deve ser posterior a coleta.");
        }
    }

    public boolean vencidaEm(LocalDate hoje) {
        return !vencimento.isAfter(hoje);
    }

    public long diasRestantes(LocalDate hoje) {
        return ChronoUnit.DAYS.between(hoje, vencimento);
    }
}
