package com.hemochain.estrutura;

import com.hemochain.estrutura.DadosAed.BolsaAed;

/** Tabela hash manual com encadeamento separado, equivalente a hash_u2.c. */
public final class IndiceEstoqueHash {
    private static final class No {
        private final BolsaAed bolsa;
        private No proximo;
        private No(BolsaAed bolsa, No proximo) { this.bolsa = bolsa; this.proximo = proximo; }
    }
    private final No[] posicoes;

    public IndiceEstoqueHash(int capacidade) {
        if (capacidade <= 0) throw new IllegalArgumentException("Hash exige capacidade positiva.");
        posicoes = new No[capacidade];
    }

    public int posicao(long id) {
        if (id <= 0) throw new IllegalArgumentException("ID deve ser positivo.");
        return (int) (id % posicoes.length);
    }

    public BolsaAed buscar(long id) {
        No atual = posicoes[posicao(id)];
        while (atual != null) {
            if (atual.bolsa.id() == id) return atual.bolsa;
            atual = atual.proximo;
        }
        return null;
    }

    public boolean inserir(BolsaAed bolsa) {
        if (bolsa == null) throw new IllegalArgumentException("Informe a bolsa.");
        if (buscar(bolsa.id()) != null) return false;
        int p = posicao(bolsa.id());
        posicoes[p] = new No(bolsa, posicoes[p]); // C: malloc; Java: new.
        return true;
    }

    public boolean remover(long id) {
        int p = posicao(id);
        No atual = posicoes[p], anterior = null;
        while (atual != null) {
            if (atual.bolsa.id() == id) {
                if (anterior == null) posicoes[p] = atual.proximo;
                else anterior.proximo = atual.proximo;
                return true; // Em C libera-se o no; aqui o GC o recolhe.
            }
            anterior = atual;
            atual = atual.proximo;
        }
        return false;
    }
}
