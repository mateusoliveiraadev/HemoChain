package com.hemochain.estoque.negocio.dominio;

import java.util.List;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Dias antes do vencimento em que a bolsa gera alerta de validade (padrao 5 e 2). */
public record LimiaresDeAlerta(List<Integer> dias) {
    public LimiaresDeAlerta {
        if (dias == null || dias.isEmpty()) {
            throw new DadoInvalido("Informe pelo menos um limiar de alerta.");
        }
        if (dias.stream().anyMatch(d -> d == null || d < 1)) {
            throw new DadoInvalido("Limiares de alerta devem ser positivos.");
        }
        dias = List.copyOf(dias);
    }

    public List<Integer> atingidos(long diasRestantes) {
        return dias.stream().filter(limiar -> diasRestantes <= limiar).toList();
    }
}
