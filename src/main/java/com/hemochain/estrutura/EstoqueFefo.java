package com.hemochain.estrutura;

import com.hemochain.estrutura.DadosAed.BolsaAed;

/** Vetor ordenado durante cada insercao, sem sort. Equivalente a fefo_u2.c. */
public final class EstoqueFefo {
    private final BolsaAed[] itens;
    private int tamanho;

    public EstoqueFefo(int capacidade) {
        if (capacidade < 0) throw new IllegalArgumentException("Capacidade negativa.");
        itens = new BolsaAed[capacidade];
    }

    public void inserir(BolsaAed bolsa) {
        if (bolsa == null) throw new IllegalArgumentException("Informe a bolsa.");
        if (tamanho == itens.length) throw new IllegalStateException("Vetor FEFO cheio.");
        int i = tamanho;
        // Em C copiamos structs; aqui deslocamos referencias ao mesmo dado imutavel.
        while (i > 0 && vemAntes(bolsa, itens[i - 1])) {
            itens[i] = itens[i - 1];
            i--;
        }
        itens[i] = bolsa;
        tamanho++;
    }

    private boolean vemAntes(BolsaAed a, BolsaAed b) {
        int comparacao = a.validade().compareTo(b.validade());
        return comparacao < 0 || (comparacao == 0 && a.id() < b.id());
    }

    public BolsaAed obter(int posicao) {
        if (posicao < 0 || posicao >= tamanho) throw new IndexOutOfBoundsException("Posicao FEFO invalida.");
        return itens[posicao];
    }

    public int tamanho() { return tamanho; }
}
