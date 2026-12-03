# Testes e resultados ? AED U2

## Requisitos verificados

| Requisito | C | Java | Verificacao |
|---|---|---|---|
| Vizinho mais proximo | `rota_u2.c` | `VizinhoMaisProximo` | Sequencia a partir do ponto atual, distancia total, vazio, unico e empate |
| FEFO por insercao ordenada | `fefo_u2.c` | `EstoqueFefo` | Insercao manual e desempate por ID |
| Hash manual | `hash_u2.c` | `IndiceEstoqueHash` | Colisoes, duplicatas, ausencia, remocoes e ID de 64 bits |
| Matriz ABO/Rh | `compatibilidade_u2.c` | `CompatibilidadeService` | Todos os 64 pares, incluindo incompatibilidades |
| Integracao | `aed_alocar` e demonstrador C | `DemonstracaoAedService` e endpoint HTTP | Pedido, hash, matriz, FEFO, alocacao e rota na mesma execucao |

## Compilacao com GCC

U1 e U2 foram compiladas e executadas com GCC 14.4.0, usando:

```text
-std=c11 -Wall -Wextra -Wpedantic -Wtype-limits -Werror
```

A validacao foi repetida com `-fshort-enums`, para verificar a representacao dos enums.
Nessa configuracao, as comparacoes de enum com zero produziam `-Wtype-limits`.
A correcao ficou restrita a validacao de faixa em `aed_compativel` e `aed_alocar`:
converter o valor para `unsigned` e comparar com o ultimo tipo valido. Um valor
negativo convertido para unsigned tambem fica fora da faixa. A matriz e a logica
valida dos algoritmos permanecem iguais.

As duas configuracoes passaram sem avisos. Os testes incluem enums invalidos -1 e 8,
os 64 pares ABO/Rh, FEFO, hash, alocacao, insuficiencia de estoque e roteirizacao.
As seis linhas calculadas pelo C/GCC coincidem com a saida Java do mesmo exemplo,
incluindo a distancia `6.605551275464`.

## Testes Java e verificacoes anteriores

| Verificacao | Resultado |
|---|---|
| Testes direcionados no encerramento | 16 testes, zero falhas, erros ou ignorados |
| Regressao completa anterior | 113 testes, zero falhas, erros ou ignorados |
| Aceitacao HTTP em PostgreSQL 16 | 3 testes aprovados, incluindo comparacao das tabelas antes/depois |
| Regressao PostgreSQL anterior | 17 testes Surefire e 4 Failsafe aprovados |
| Painel em desktop e celular | Sem erros JavaScript; pagina ajustada ao viewport |
| Fluxo anterior pela interface | Entrega, recebimento, utilizacao, historico e alerta aprovados |
| Runtime anterior | Java 17 e PostgreSQL 16, com health UP |

A suite completa nao foi repetida no encerramento: as mudancas funcionais ficaram
restritas aos dois testes de faixa em C, acompanhados de verificacoes direcionadas.
Os testes HTTP demonstram que a alocacao nao altera bolsas, pedidos, entregas,
eventos ou alertas. Uma bolsa vencida pode ser excluida da selecao sem ser descartada
no banco pelo endpoint da demonstracao.

## Cobertura da regressao completa anterior

| Contador JaCoCo | Coberto | Total | Percentual |
|---|---:|---:|---:|
| Linhas | 904 | 1039 | 87,01% |
| Branches | 367 | 453 | 81,02% |
| Metodos | 282 | 316 | 89,24% |
| Classes | 71 | 74 | 95,95% |

Os relatorios completos gerados pelo Maven ficam em `target/`, fora do versionamento.
Cobertura nao substitui a justificativa de complexidade nem prova ausencia de todos os defeitos.

## Evidencias academicas

- [Resultados anteriores de testes e cobertura](evidencias/validacao.json)
- [Validacao GCC e equivalencia](evidencias/gcc.json)
- [Saida C calculada](evidencias/c.txt) e [saida Java calculada](evidencias/java.txt)
- [Resultado integrado do painel](evidencias/painel.json)
- [Regressao da interface anterior](evidencias/regressao-ui.json)
- [Captura desktop](evidencias/painel-desktop.png) e [captura celular](evidencias/painel-mobile.png)

## Limites

A alocacao vale somente na memoria de uma chamada, sem reserva entre execucoes.
A rota usa coordenadas sinteticas e uma heuristica sem garantia de otimo global.
A matriz vale somente para hemacias. A equivalencia automatica cobre os casos
executados, nao todas as entradas matematicamente possiveis.

As estruturas e testes U1, o atendimento existente, o banco e a observabilidade
foram preservados. Consulte o [roteiro](demonstracao.md), a [traducao comentada](traducao-comentada.md)
e a [analise de complexidade](complexidade.md) para apresentar o trabalho.
