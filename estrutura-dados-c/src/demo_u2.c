#include <assert.h>
#include <stdio.h>
#include <math.h>
#include <limits.h>
#include <string.h>
#include "../include/aed_u2.h"

static void testar_matriz(void) {
    /* Oraculo independente por condicionais, usado somente no teste da matriz. */
    const char *abo[] = {"O","O","A","A","B","B","AB","AB"};
    const int positivo[] = {0,1,0,1,0,1,0,1};
    for (int r = 0; r < 8; r++) {
        for (int d = 0; d < 8; d++) {
            int grupo_compativel = strcmp(abo[d],"O") == 0 || strcmp(abo[r],"AB") == 0 || strcmp(abo[d],abo[r]) == 0;
            int rh_compativel = !positivo[d] || positivo[r];
            assert(aed_compativel((TipoSanguineo)d, (TipoSanguineo)r) == (grupo_compativel && rh_compativel));
        }
    }
    assert(!aed_compativel((TipoSanguineo)-1, A_NEGATIVO));
    assert(!aed_compativel(O_NEGATIVO, (TipoSanguineo)8));
    assert(!aed_compativel(O_NEGATIVO, (TipoSanguineo)-1));
    assert(!aed_compativel((TipoSanguineo)8, A_NEGATIVO));
}

int main(void) {
    testar_matriz();
    FefoAed f;
    assert(aed_fefo_inicializar(&f, 4));
    assert(aed_fefo_inserir(&f, (BolsaAed){9, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-08", 1}));
    assert(aed_fefo_inserir(&f, (BolsaAed){7, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
    assert(aed_fefo_inserir(&f, (BolsaAed){4, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
    assert(aed_fefo_inserir(&f, (BolsaAed){8, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-06", 1}));
    assert(f.itens[0].id == 4 && f.itens[1].id == 7 && f.itens[2].id == 8 && f.itens[3].id == 9);
    long long fefo_ids[] = {f.itens[0].id, f.itens[1].id, f.itens[2].id, f.itens[3].id};
    assert(!aed_fefo_inserir(&f, f.itens[0]));
    aed_fefo_liberar(&f);
    assert(aed_fefo_inicializar(&f, 0));
    assert(!aed_fefo_inserir(&f, (BolsaAed){1, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
    aed_fefo_liberar(&f);
    printf("MATRIZ=");
    for (int d = 0; d < 8; d++) for (int r = 0; r < 8; r++) printf("%d", aed_compativel((TipoSanguineo)d, (TipoSanguineo)r));
    puts("");
    printf("FEFO=%lld,%lld,%lld,%lld\n", fefo_ids[0],fefo_ids[1],fefo_ids[2],fefo_ids[3]);
    HashAed h;
    assert(!aed_hash_inicializar(&h, 0));
    assert(aed_hash_inicializar(&h, 3));
    for (long long id = 1; id <= 7; id += 3) {
        assert(aed_hash_inserir(&h, (BolsaAed){id, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
        assert(aed_hash_posicao(&h, id) == 1);
    }
    assert(!aed_hash_inserir(&h, (BolsaAed){4, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-10", 1}));
    assert(aed_hash_buscar(&h, 1) && aed_hash_buscar(&h, 4) && aed_hash_buscar(&h, 7));
    assert(!aed_hash_buscar(&h, 10) && !aed_hash_buscar(&h, 0));
    assert(aed_hash_remover(&h, 4));
    assert(aed_hash_remover(&h, 7));
    assert(aed_hash_remover(&h, 1));
    assert(!aed_hash_remover(&h, 1));
    assert(aed_hash_inserir(&h, (BolsaAed){LLONG_MAX, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
    assert(aed_hash_buscar(&h, LLONG_MAX)->id == LLONG_MAX);
    aed_hash_liberar(&h);
    assert(aed_hash_inicializar(&h, 1));
    assert(aed_hash_inserir(&h, (BolsaAed){1, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
    assert(aed_hash_inserir(&h, (BolsaAed){2, O_NEGATIVO, CONCENTRADO_HEMACIAS, "2026-12-05", 1}));
    assert(aed_hash_remover(&h, 1) && aed_hash_buscar(&h, 2));
    aed_hash_liberar(&h);
    PontoAed origem = {0, 0, 0}, destinos[] = {{30,0,2}, {20,3,0}, {10,1,0}}, rota[4];
    double total;
    assert(aed_rota(origem, destinos, 3, rota, &total));
    assert(rota[1].hospital_id == 10 && rota[2].hospital_id == 20 && rota[3].hospital_id == 30);
    assert(fabs(total - (3 + sqrt(13))) < 1e-9);
    assert(aed_rota(origem, NULL, 0, rota, &total) && total == 0);
    PontoAed empate[] = {{2,-1,0}, {1,1,0}};
    assert(aed_rota(origem, empate, 2, rota, &total) && rota[1].hospital_id == 1 && total == 3);
    PontoAed unico = {1,3,4};
    assert(aed_rota(origem, &unico, 1, rota, &total) && total == 5);
    assert(!aed_rota((PontoAed){0,NAN,0}, NULL, 0, rota, &total));
    assert(!aed_rota(origem, (PontoAed[]){{1,1,0},{1,2,0}}, 2, rota, &total));
    puts("HASH=OK");
    BolsaAed estoque[] = {
        {1,O_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-08",1},
        {7,O_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-05",1},
        {13,B_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-04",1},
        {4,A_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-05",1},
        {10,O_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-02",1},
        {16,O_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-04",0},
        {19,O_NEGATIVO,PLASMA,"2026-12-04",1},
        {22,O_NEGATIVO,CONCENTRADO_HEMACIAS,"2026-12-03",1}
    };
    assert(aed_hash_inicializar(&h, 17));
    for (size_t i = 0; i < 8; i++) assert(aed_hash_inserir(&h, estoque[i]));
    BolsaAed escolhidas[4];
    assert(aed_alocar(&h, estoque, 8, (TipoSanguineo)-1, 1, "2026-12-03", escolhidas) == -1);
    assert(aed_alocar(&h, estoque, 8, (TipoSanguineo)8, 1, "2026-12-03", escolhidas) == -1);
    assert(aed_alocar(&h, estoque, 8, A_NEGATIVO, 4, "2026-12-03", escolhidas) == 0);
    assert(aed_hash_buscar(&h, 4));
    long long ids[3];
    PedidoAed pedidos[] = {{101,A_NEGATIVO,1,{10,1,0}}, {102,A_NEGATIVO,1,{20,3,0}}, {103,A_NEGATIVO,1,{30,0,2}}};
    PontoAed destinos_alocados[3];
    size_t total_destinos = 0;
    for (int i = 0; i < 3; i++) {
        int atendido = aed_alocar(&h, estoque, 8, pedidos[i].receptor, pedidos[i].quantidade, "2026-12-03", escolhidas);
        assert(atendido == 1);
        if (atendido == 1) destinos_alocados[total_destinos++] = pedidos[i].destino;
        ids[i] = escolhidas[0].id;
        assert(!aed_hash_buscar(&h, ids[i]));
    }
    assert(ids[0] == 4 && ids[1] == 7 && ids[2] == 1);
    assert(aed_alocar(&h, estoque, 8, A_NEGATIVO, 1, "2026-12-03", escolhidas) == 0);
    assert(aed_alocar(&h, estoque, 8, A_NEGATIVO, 0, "2026-12-03", escolhidas) == -1);
    assert(aed_alocar(&h, NULL, 0, A_NEGATIVO, 1, "2026-12-03", escolhidas) == 0);
    aed_hash_liberar(&h);
    // Os tres hospitais abaixo correspondem aos tres pedidos atendidos acima.
    assert(aed_rota(origem, destinos_alocados, total_destinos, rota, &total));
    printf("ALOCACOES=%lld:%lld,%lld:%lld,%lld:%lld\n", pedidos[0].id,ids[0],pedidos[1].id,ids[1],pedidos[2].id,ids[2]);
    printf("ROTA=%lld,%lld,%lld,%lld\n", rota[0].hospital_id, rota[1].hospital_id, rota[2].hospital_id, rota[3].hospital_id);
    printf("DISTANCIA=%.12f\n", total);
    return 0;
}
