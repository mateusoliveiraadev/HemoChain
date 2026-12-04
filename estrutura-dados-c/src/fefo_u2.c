#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#include "../include/aed_u2.h"

int aed_fefo_inicializar(FefoAed *fefo, size_t capacidade) {
    fefo->tamanho = 0;
    fefo->capacidade = capacidade;
    fefo->itens = NULL;
    if (capacidade > SIZE_MAX / sizeof(BolsaAed)) return 0;
    if (capacidade) fefo->itens = malloc(capacidade * sizeof(BolsaAed));
    return capacidade == 0 || fefo->itens != NULL;
}

int aed_fefo_inserir(FefoAed *fefo, BolsaAed bolsa) {
    if (bolsa.id <= 0 || fefo->tamanho == fefo->capacidade) return 0;
    size_t i = fefo->tamanho;
    while (i > 0) {
        int c = strcmp(bolsa.validade, fefo->itens[i - 1].validade);
        if (!(c < 0 || (c == 0 && bolsa.id < fefo->itens[i - 1].id))) break;
        fefo->itens[i] = fefo->itens[i - 1];
        i--;
    }
    fefo->itens[i] = bolsa;
    fefo->tamanho++;
    return 1;
}

void aed_fefo_liberar(FefoAed *fefo) {
    free(fefo->itens); /* Java libera o vetor pelo garbage collector. */
    fefo->itens = NULL;
    fefo->tamanho = fefo->capacidade = 0;
}
