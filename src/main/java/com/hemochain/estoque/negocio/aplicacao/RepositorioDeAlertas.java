package com.hemochain.estoque.negocio.aplicacao;

import java.time.LocalDateTime;
import java.util.List;

/** Porta de persistencia dos alertas de validade. */
public interface RepositorioDeAlertas {
    boolean existe(Long bolsaId, int limiarDias);

    void registrar(Long bolsaId, int limiarDias, LocalDateTime momento);

    void removerDaBolsa(Long bolsaId);

    /** Alertas de bolsas ainda disponiveis, mais recentes primeiro. */
    List<AlertaDeValidade> ativos();
}
