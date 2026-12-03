#include <math.h>
#include <stdlib.h>
#include "../include/aed_u2.h"

static int ponto_valido(PontoAed p) {
    return p.hospital_id >= 0 && isfinite(p.x) && isfinite(p.y)
        && fabs(p.x) <= 1000000 && fabs(p.y) <= 1000000;
}

int aed_rota(PontoAed origem, const PontoAed *destinos, size_t n, PontoAed *saida, double *total) {
    if (!ponto_valido(origem) || origem.hospital_id != 0 || !saida || !total || (n && !destinos)) return 0;
    for (size_t i = 0; i < n; i++) {
        if (!ponto_valido(destinos[i]) || destinos[i].hospital_id <= 0) return 0;
        for (size_t j = 0; j < i; j++) {
            if (destinos[i].hospital_id == destinos[j].hospital_id) return 0;
        }
    }
    int *visitados = n ? calloc(n, sizeof(int)) : NULL;
    if (n && !visitados) return 0;
    PontoAed atual = origem;
    saida[0] = origem;
    *total = 0;
    for (size_t etapa = 0; etapa < n; etapa++) {
        size_t melhor = n;
        double menor = INFINITY;
        for (size_t i = 0; i < n; i++) {
            if (visitados[i]) continue;
            double dx = atual.x - destinos[i].x, dy = atual.y - destinos[i].y;
            double distancia = sqrt(dx * dx + dy * dy);
            if (melhor == n || distancia < menor || (distancia == menor &&
                    destinos[i].hospital_id < destinos[melhor].hospital_id)) {
                melhor = i;
                menor = distancia;
            }
        }
        atual = destinos[melhor];
        visitados[melhor] = 1;
        saida[etapa + 1] = atual;
        *total += menor;
    }
    free(visitados);
    return 1;
}
