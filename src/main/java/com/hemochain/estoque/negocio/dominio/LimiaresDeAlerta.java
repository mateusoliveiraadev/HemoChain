package com.hemochain.estoque.negocio.dominio;

import java.util.List;

/** Dias antes do vencimento em que a bolsa gera alerta de validade. */
public record LimiaresDeAlerta(List<Integer> dias) {
    public List<Integer> atingidos(long diasRestantes) {
        return List.of();
    }
}
