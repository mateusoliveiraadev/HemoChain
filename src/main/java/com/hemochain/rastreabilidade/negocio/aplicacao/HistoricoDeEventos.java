package com.hemochain.rastreabilidade.negocio.aplicacao;

import java.util.List;
import com.hemochain.rastreabilidade.negocio.dominio.EventoBolsa;

/** Porta append-only do historico: so anexa e consulta. Nao existe alteracao nem exclusao. */
public interface HistoricoDeEventos {
    void anexar(EventoBolsa evento);

    /** Ordem cronologica (instante e, no empate, id). */
    List<EventoBolsa> daBolsa(Long bolsaId);
}
