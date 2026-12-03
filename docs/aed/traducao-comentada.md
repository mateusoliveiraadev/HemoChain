# Traducao comentada: C e Java

Os algoritmos realizam as mesmas comparacoes e escolhas. Spring, JSON e banco sao
apenas a entrada/saida da aplicacao Java; nao sao necessarios para explicar o algoritmo.

| Conceito | C | Java | Diferenca importante |
|---|---|---|---|
| Bolsa para U2 | `struct BolsaAed` | `DadosAed.BolsaAed` | Struct copiado por valor; record Java imutavel, manipulado por referencia |
| ID | `long long` | `long` | 64 bits nos ambientes validados; sem reduzir o `Long` do banco para int |
| Validade | `char[11]`, ISO `AAAA-MM-DD` | `LocalDate` | `strcmp` preserva a ordem de datas ISO validas; Java usa `compareTo` |
| Disponibilidade | `int` 0/1 | `boolean` | Dado copiado; nao muda o estado da entidade persistida |
| Pedido/ponto | `PedidoAed`, `PontoAed` | `DadosAed.PedidoAed`, `Ponto` | Campos equivalentes; ponto inclui ID do hospital e coordenadas double |
| Vetores | `malloc` e tamanho/capacidade | `new BolsaAed[capacidade]` | C libera explicitamente; Java usa coleta de lixo |
| Erro | Retorno 0/-1/NULL | Excecao ou false/null conforme a operacao | Mesmo dominio de entradas validas, canais de erro proprios da linguagem |

## A04 — matriz

`CompatibilidadeHemacias.podeDoarHemacias` corresponde a `aed_compativel`.
Ambos consultam `matriz[doador][receptor]`. A ordem e **O-, O+, A-, A+, B-, B+, AB-, AB+**.
O enum da U1 em C ja tem essa ordem; o enum Java tem outra ordem. Por isso Java usa
um `switch` explicito e **nao usa ordinal()**. Nenhum enum persistido foi reordenado.
Em C, a verificacao de faixa converte o enum para `unsigned`: valores negativos
convertidos tambem excedem o ultimo indice valido. Isso evita comparacoes redundantes
com zero quando o GCC representa o enum com um tipo curto sem sinal.

Exemplos: O- → A- resulta verdadeiro; A+ → A- e B- → A- resultam falso.
O teste Java existente compara os conjuntos completos de doadores dos oito receptores;
o programa C usa as regras ABO/Rh por condicionais independentes, somente como oraculo de teste dos 64 pares.
O script de equivalencia tambem compara os 64 resultados calculados nas duas linguagens.

## A02 — insercao FEFO

`EstoqueFefo.inserir` corresponde a `aed_fefo_inserir`:

1. Comecar na primeira posicao livre, `tamanho`.
2. Enquanto a bolsa nova deve vir antes da anterior, deslocar a anterior uma posicao.
3. Colocar a nova bolsa na abertura e incrementar o tamanho.

A comparacao usa validade crescente e, em igualdade, ID crescente. Java desloca
referencias para records imutaveis; C copia structs com campos de tamanho fixo.
Em C `aed_fefo_liberar` libera o vetor. Java deixa o vetor sem referencias para o GC.

Entrada `(ID, dias para vencer)`: `(9,5), (7,2), (4,2), (8,3)`.
Saida em ambas: `4,7,8,9`. A estrutura ordena; a exclusao de vencidas e indisponiveis
ocorre antes da insercao, no fluxo de alocacao. Sao responsabilidades distintas.

## A03 — hash com encadeamento

`posicao(id)` corresponde a `aed_hash_posicao`: `id % capacidade`, para IDs positivos.
Cada posicao aponta para uma lista de nos. `No.proximo` e referencia Java;
`NoHashAed *proximo` e ponteiro C. As duas versoes procuram duplicata antes de inserir
um novo no na cabeca. Chave inexistente retorna null/NULL. Insercao duplicada retorna
false/0 e conserva o dado anterior.

Para remover, guardar o no atual e seu anterior. Quando o ID coincide, atualizar a
cabeca ou o elo do anterior. C executa `free(atual)`; Java apenas desfaz o elo.
`aed_hash_liberar` libera todos os nos e o vetor em C. Um ponteiro retornado pela busca
nao deve ser usado depois da remocao do respectivo no. A FEFO em C ja guarda copias,
evitando ponteiros pendentes no fluxo implementado.

Com capacidade 3, IDs 1, 4 e 7 colidem na posicao 1. Todos continuam consultaveis.
Testam-se duplicata, ausencia e remocoes de cabeca, meio e cauda, inclusive ID de 64 bits.
No fluxo real a capacidade e `2*n+1`; o tamanho 3 e usado para forcar colisao nos testes.

## A01 — vizinho mais proximo

`VizinhoMaisProximo.calcular` corresponde a `aed_rota`:

1. Guardar a origem na saida e iniciar os visitados como falsos/zero.
2. Para cada etapa, percorrer os destinos ainda nao visitados.
3. Calcular `sqrt(dx*dx + dy*dy)` a partir do **ponto atual**.
4. Escolher a menor distancia; no empate exato, escolher menor ID de hospital.
5. Marcar o destino, soma-lo ao percurso e acumular a distancia.

Java utiliza `boolean[]`; C utiliza `calloc` para zerar os visitados e depois `free`.
O chamador C fornece um vetor de saida com `d+1` posicoes. Java retorna uma lista.
As duas versoes validam pontos e IDs duplicados. Pequenas diferencas de ponto flutuante
sao comparadas com tolerancia de `1e-9` nos testes; o exemplo produz a mesma impressao
com 12 casas decimais.

## Integracao e exemplo comum

`alocacao.negocio.aplicacao.DemonstracaoAedService.calcular` corresponde ao encadeamento `aed_alocar` + `aed_rota`
em `demo_u2.c`. O Java acrescenta validacoes de lote e remove hospitais repetidos da
lista de destinos. O programa C executa um lote fixo de tres hospitais distintos.

A entrada comum usa a data **2026-12-03**:

| ID da bolsa | Tipo | Validade | Disponivel | Componente |
|---:|---|---|---|---|
| 1 | O- | 2026-12-08 | sim | hemacias |
| 7 | O- | 2026-12-05 | sim | hemacias |
| 13 | B- | 2026-12-04 | sim | hemacias |
| 4 | A- | 2026-12-05 | sim | hemacias |
| 10 | O- | 2026-12-02 | sim | hemacias |
| 16 | O- | 2026-12-04 | nao | hemacias |
| 19 | O- | 2026-12-04 | sim | plasma |
| 22 | O- | 2026-12-03 | sim | hemacias |

Pedidos A-, uma bolsa cada: 101/hospital 10 `(1,0)`, 102/hospital 20 `(3,0)` e
103/hospital 30 `(0,2)`. As alocacoes sao **101→4, 102→7, 103→1**. As demais bolsas
falham por incompatibilidade, vencimento, indisponibilidade ou componente.
A rota e **0→10→20→30**, total `3 + sqrt(13) = 6.605551275464`.

A bolsa alocada sai do hash temporario, impedindo duplicacao no mesmo lote. O estoque
original nao muda. Um pedido sem quantidade suficiente nao consome nenhuma candidata.
`scripts/verificar-aed.py` compila e executa o C e compara a saida com a gerada pelo teste
Java a partir desses mesmos dados. E uma comprovacao para a entrada e os casos testados,
nao uma prova formal de equivalencia para todas as entradas possiveis.
