#ifndef AED_U2_H
#define AED_U2_H

#include <stddef.h>
#include "bolsa.h"

/* Dados da demonstracao U2; os modelos e algoritmos da U1 ficam intactos.
 * Java usa long, LocalDate e boolean; C usa long long, ISO AAAA-MM-DD e int.
 * As datas de entrada devem ser validas. IDs positivos, sem truncar o Long do banco. */
typedef struct {
    long long id;
    TipoSanguineo tipo;
    TipoComponente componente;
    char validade[11];
    int disponivel;
} BolsaAed;

int aed_compativel(TipoSanguineo doador, TipoSanguineo receptor);

typedef struct {
    BolsaAed *itens;
    size_t tamanho;
    size_t capacidade;
} FefoAed;

int aed_fefo_inicializar(FefoAed *fefo, size_t capacidade);
int aed_fefo_inserir(FefoAed *fefo, BolsaAed bolsa);
void aed_fefo_liberar(FefoAed *fefo);

typedef struct NoHashAed {
    BolsaAed bolsa;
    struct NoHashAed *proximo;
} NoHashAed;
typedef struct {
    NoHashAed **posicoes;
    size_t capacidade;
} HashAed;

int aed_hash_inicializar(HashAed *hash, size_t capacidade);
size_t aed_hash_posicao(const HashAed *hash, long long id);
const BolsaAed *aed_hash_buscar(const HashAed *hash, long long id);
int aed_hash_inserir(HashAed *hash, BolsaAed bolsa);
int aed_hash_remover(HashAed *hash, long long id);
void aed_hash_liberar(HashAed *hash);

typedef struct { long long hospital_id; double x, y; } PontoAed;
typedef struct { long long id; TipoSanguineo receptor; size_t quantidade; PontoAed destino; } PedidoAed;
/* saida deve comportar n+1 pontos. Rota aberta, sem retorno. 1=sucesso, 0=entrada/memoria invalida. */
int aed_rota(PontoAed origem, const PontoAed *destinos, size_t n, PontoAed *saida, double *total);

/* Consulta hash -> matriz -> insercao FEFO -> alocacao. saida comporta quantidade bolsas.
 * Retorna 1=atendido, 0=insuficiente sem consumo, -1=erro. Estoque original nao e alterado. */
int aed_alocar(HashAed *hash, const BolsaAed *estoque, size_t n, TipoSanguineo receptor,
               size_t quantidade, const char *hoje, BolsaAed *saida);

#endif
