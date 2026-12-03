#include <string.h>
#include "../include/aed_u2.h"

int aed_alocar(HashAed *hash, const BolsaAed *estoque, size_t n, TipoSanguineo receptor,
               size_t quantidade, const char *hoje, BolsaAed *saida) {
    if (!hash || !hoje || !saida || (n && !estoque) || !quantidade
            || (unsigned)receptor > (unsigned)AB_POSITIVO) return -1;
    FefoAed fefo;
    if (!aed_fefo_inicializar(&fefo, n)) return -1;
    for (size_t i = 0; i < n; i++) {
        const BolsaAed *b = aed_hash_buscar(hash, estoque[i].id);
        if (!b || !b->disponivel || strcmp(b->validade, hoje) <= 0
                || b->componente != CONCENTRADO_HEMACIAS) continue;
        if (aed_compativel(b->tipo, receptor) && !aed_fefo_inserir(&fefo, *b)) {
            aed_fefo_liberar(&fefo);
            return -1;
        }
    }
    if (fefo.tamanho < quantidade) {
        aed_fefo_liberar(&fefo);
        return 0; // Sem consumo parcial: o hash permanece igual para o proximo pedido.
    }
    for (size_t i = 0; i < quantidade; i++) {
        saida[i] = fefo.itens[i];
        aed_hash_remover(hash, saida[i].id);
    }
    aed_fefo_liberar(&fefo);
    return 1;
}
