package com.hemochain.estrutura;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.hemochain.estrutura.DadosAed.Ponto;

class VizinhoMaisProximoTest {
    final VizinhoMaisProximo algoritmo = new VizinhoMaisProximo();
    final Ponto origem = new Ponto(0, 0, 0);

    @Test void escolheAPartirDoPontoAtualESomaDistancia() {
        var rota = algoritmo.calcular(origem, List.of(new Ponto(30, 0, 2), new Ponto(20, 3, 0), new Ponto(10, 1, 0)));
        assertEquals(List.of(0L, 10L, 20L, 30L), rota.pontos().stream().map(Ponto::hospitalId).toList());
        assertEquals(3 + Math.sqrt(13), rota.distanciaTotal(), 1e-9);
    }
    @Test void desempataPorIdEVazioTemSomenteOrigem() {
        var r = algoritmo.calcular(origem, List.of(new Ponto(2, -1, 0), new Ponto(1, 1, 0)));
        assertEquals(1, r.pontos().get(1).hospitalId());
        assertEquals(3, r.distanciaTotal(), 1e-9);
        assertEquals(List.of(origem), algoritmo.calcular(origem, List.of()).pontos());
        assertEquals(0, algoritmo.calcular(origem, List.of()).distanciaTotal());
        assertEquals(5, algoritmo.calcular(origem, List.of(new Ponto(1, 3, 4))).distanciaTotal());
    }
    @Test void rejeitaEntradasInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> new Ponto(1, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> new Ponto(1, Double.POSITIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> new Ponto(1, 1000001, 0));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.calcular(null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.calcular(origem, null));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.calcular(new Ponto(1, 0, 0), List.of()));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.calcular(origem, List.of(origem)));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.calcular(origem,
                List.of(new Ponto(1, 1, 0), new Ponto(1, 2, 0))));
    }
}
