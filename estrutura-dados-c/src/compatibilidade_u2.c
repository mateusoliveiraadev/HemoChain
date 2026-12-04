#include "../include/aed_u2.h"

/* Mesma matriz de CompatibilidadeService.java; linhas doadoras, colunas receptoras.
 * A ordem explicita e O-, O+, A-, A+, B-, B+, AB-, AB+. Somente hemacias. */
int aed_compativel(TipoSanguineo doador, TipoSanguineo receptor) {
    static const int matriz[8][8] = {
        {1,1,1,1,1,1,1,1}, {0,1,0,1,0,1,0,1},
        {0,0,1,1,0,0,1,1}, {0,0,0,1,0,0,0,1},
        {0,0,0,0,1,1,1,1}, {0,0,0,0,0,1,0,1},
        {0,0,0,0,0,0,1,1}, {0,0,0,0,0,0,0,1}
    };
    /* A conversao para unsigned tambem rejeita negativos, inclusive com enums curtos. */
    if ((unsigned)doador > (unsigned)AB_POSITIVO ||
        (unsigned)receptor > (unsigned)AB_POSITIVO) return 0;
    return matriz[doador][receptor];
}
