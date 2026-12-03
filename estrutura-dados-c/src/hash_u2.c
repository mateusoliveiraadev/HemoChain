#include <stdlib.h>
#include <stdint.h>
#include "../include/aed_u2.h"

int aed_hash_inicializar(HashAed *hash, size_t capacidade) {
    hash->capacidade = 0;
    hash->posicoes = NULL;
    if (!capacidade || capacidade > SIZE_MAX / sizeof(NoHashAed *)) return 0;
    hash->posicoes = calloc(capacidade, sizeof(NoHashAed *));
    if (!hash->posicoes) return 0;
    hash->capacidade = capacidade;
    return 1;
}

size_t aed_hash_posicao(const HashAed *hash, long long id) {
    return (size_t)((unsigned long long) id % hash->capacidade);
}

const BolsaAed *aed_hash_buscar(const HashAed *hash, long long id) {
    if (id <= 0 || !hash->capacidade) return NULL;
    NoHashAed *atual = hash->posicoes[aed_hash_posicao(hash, id)];
    while (atual) {
        if (atual->bolsa.id == id) return &atual->bolsa;
        atual = atual->proximo;
    }
    return NULL;
}

int aed_hash_inserir(HashAed *hash, BolsaAed bolsa) {
    if (bolsa.id <= 0 || !hash->capacidade || aed_hash_buscar(hash, bolsa.id)) return 0;
    size_t p = aed_hash_posicao(hash, bolsa.id);
    NoHashAed *novo = malloc(sizeof(NoHashAed));
    if (!novo) return 0;
    novo->bolsa = bolsa;
    novo->proximo = hash->posicoes[p];
    hash->posicoes[p] = novo;
    return 1;
}

int aed_hash_remover(HashAed *hash, long long id) {
    if (id <= 0 || !hash->capacidade) return 0;
    size_t p = aed_hash_posicao(hash, id);
    NoHashAed *atual = hash->posicoes[p], *anterior = NULL;
    while (atual) {
        if (atual->bolsa.id == id) {
            if (!anterior) hash->posicoes[p] = atual->proximo;
            else anterior->proximo = atual->proximo;
            free(atual); /* Java apenas remove a referencia ao no. */
            return 1;
        }
        anterior = atual;
        atual = atual->proximo;
    }
    return 0;
}

void aed_hash_liberar(HashAed *hash) {
    for (size_t i = 0; i < hash->capacidade; i++) {
        NoHashAed *atual = hash->posicoes[i];
        while (atual) {
            NoHashAed *proximo = atual->proximo;
            free(atual);
            atual = proximo;
        }
    }
    free(hash->posicoes);
    hash->posicoes = NULL;
    hash->capacidade = 0;
}
