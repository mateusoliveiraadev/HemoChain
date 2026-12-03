package com.hemochain.estrutura;

import java.util.ArrayList;
import java.util.List;
import com.hemochain.estrutura.DadosAed.Ponto;

/** Heuristica gulosa; nao garante a rota globalmente minima. Equivalente a rota_u2.c. */
public final class VizinhoMaisProximo {
    public record Rota(List<Ponto> pontos, double distanciaTotal) { }

    public Rota calcular(Ponto origem, List<Ponto> destinos) {
        if (origem == null || origem.hospitalId() != 0 || destinos == null)
            throw new IllegalArgumentException("Informe a origem (ID zero) e os destinos.");
        for (int i = 0; i < destinos.size(); i++) {
            Ponto ponto = destinos.get(i);
            if (ponto == null || ponto.hospitalId() <= 0)
                throw new IllegalArgumentException("Destino deve identificar um hospital.");
            for (int j = 0; j < i; j++) {
                if (ponto.hospitalId() == destinos.get(j).hospitalId())
                    throw new IllegalArgumentException("Hospital repetido na rota.");
            }
        }
        boolean[] visitados = new boolean[destinos.size()]; // C: calloc e free.
        List<Ponto> percurso = new ArrayList<>();
        percurso.add(origem);
        Ponto atual = origem;
        double total = 0;
        for (int etapa = 0; etapa < destinos.size(); etapa++) {
            int melhor = -1;
            double menor = Double.POSITIVE_INFINITY;
            for (int i = 0; i < destinos.size(); i++) {
                if (visitados[i]) continue;
                Ponto candidato = destinos.get(i);
                double dx = atual.x() - candidato.x(), dy = atual.y() - candidato.y();
                double distancia = Math.sqrt(dx * dx + dy * dy);
                if (melhor == -1 || distancia < menor || (distancia == menor
                        && candidato.hospitalId() < destinos.get(melhor).hospitalId())) {
                    melhor = i;
                    menor = distancia;
                }
            }
            atual = destinos.get(melhor);
            visitados[melhor] = true;
            percurso.add(atual);
            total += menor;
        }
        return new Rota(List.copyOf(percurso), total);
    }
}
