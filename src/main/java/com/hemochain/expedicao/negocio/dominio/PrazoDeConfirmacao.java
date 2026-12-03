package com.hemochain.expedicao.negocio.dominio;

import java.time.Duration;
import java.time.Instant;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Tempo que o hospital tem para confirmar o recebimento, contado do registro da entrega (padrao PT24H). */
public record PrazoDeConfirmacao(Duration duracao) {
    public PrazoDeConfirmacao {
        if (duracao == null || duracao.isZero() || duracao.isNegative()) {
            throw new DadoInvalido("Prazo deve ser positivo.");
        }
    }

    public Instant apos(Instant entrega) {
        return entrega.plus(duracao);
    }
}
