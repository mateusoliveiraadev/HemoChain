package com.hemochain.rastreabilidade.negocio.dominio;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Fato imutavel do ciclo de uma bolsa. Referencia a bolsa apenas pelo id (outro contexto). */
public record EventoBolsa(Long id, Long bolsaId, TipoEventoBolsa tipo, Instant momento, String origem, String detalhes) {
    public static final int TAMANHO_ORIGEM = 160;
    public static final int TAMANHO_DETALHES = 4000;

    public EventoBolsa {
        if (bolsaId == null || tipo == null || momento == null) {
            throw new DadoInvalido("Evento exige bolsa, tipo e instante.");
        }
        if (origem == null || origem.isBlank() || origem.length() > TAMANHO_ORIGEM) {
            throw new DadoInvalido("Evento exige origem com ate " + TAMANHO_ORIGEM + " caracteres.");
        }
        if (detalhes == null || detalhes.length() > TAMANHO_DETALHES) {
            throw new DadoInvalido("Detalhes do evento devem ter ate " + TAMANHO_DETALHES + " caracteres.");
        }
    }

    /** Novo fato, ainda sem id, com instante na precisao do banco (microssegundos). */
    public static EventoBolsa ocorrido(Long bolsaId, TipoEventoBolsa tipo, String origem, String detalhes, Instant momento) {
        return new EventoBolsa(null, bolsaId, tipo, momento.truncatedTo(ChronoUnit.MICROS), origem, detalhes);
    }
}
