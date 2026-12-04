# AED — Unidade 2: HemoChain / Rota Vital

Esta entrega demonstra quatro algoritmos manuais integrados em C e Java. A aplicacao
Spring Boot le pedidos e estoque reais do ambiente sintetico e executa os algoritmos
no servidor. A alocacao vale **somente dentro de uma execucao, sem gravacao no banco**.
Uma nova chamada pode escolher as mesmas bolsas; isto nao implementa reserva operacional.

## Escopo da entrega

| Requisito | Java | C | Verificacao |
|---|---|---|---|
| A01: vizinho mais proximo | `estrutura/VizinhoMaisProximo.java` | `src/rota_u2.c` | Sequencia a partir da posicao atual, empates e distancia total |
| A02: FEFO por insercao ordenada | `estrutura/EstoqueFefo.java` | `src/fefo_u2.c` | Insercao com deslocamento manual; validade e ID |
| A03: indice hash | `estrutura/IndiceEstoqueHash.java` | `src/hash_u2.c` | Resto da divisao, encadeamento, duplicatas, busca e remocao |
| A04: matriz ABO/Rh | `alocacao/negocio/dominio/CompatibilidadeHemacias.java` | `src/compatibilidade_u2.c` | Todos os 64 pares, somente para hemacias |
| Integracao | `DemonstracaoAedService.calcular` | `aed_alocar` e `demo_u2.c` | Consulta hash → matriz → insercao FEFO → alocacao → rota |

Os caminhos Java partem de `src/main/java/com/hemochain/`; os caminhos C partem de
`estrutura-dados-c/`. `DadosAed.java` e `include/aed_u2.h` contem dados simples, sem
persistencia. Nao ha biblioteca de ordenacao, HashMap ou API de mapas nestes algoritmos.

## Integracao com DDD

Controller, servico e resultado da demonstracao ficam no contexto `alocacao`, em
`apresentacao` e `negocio/aplicacao`. A matriz e a politica de dominio
`CompatibilidadeHemacias`, tambem usada pelas funcionalidades anteriores.
Os tres algoritmos puros e os dados equivalentes ao C continuam em `estrutura`.

O servico usa os contratos publicos `AtendimentoDaRequisicao.ficha` e
`ConsultaDeEstoque.listarSemVerificarValidade`. Nao acessa entidades JPA nem tabelas
de outros contextos. A leitura de estoque nao dispara verificacao de validade,
descarte ou alertas. Ela reaproveita a consulta existente; ainda que a fonte venha
ordenada, cada candidata passa pela insercao FEFO manual. Os testes tambem fornecem
entradas fora de ordem. As regras ArchUnit de Bruno permanecem sem alteracoes.

## Como o fluxo funciona

1. O hospital cadastra a requisicao pela tela existente. O gestor seleciona pedidos
   de hemacias com status `SOLICITADA` no painel da demonstracao.
2. `POST /aed/demonstrar` le o estoque e copia os dados necessarios para registros imutaveis.
   A consulta nao depende da ordenacao SQL e nao dispara descarte por validade.
3. Um indice hash local recebe as bolsas. Para cada pedido, os IDs sao consultados
   nesse indice. Ausentes, indisponiveis, vencidas e outros componentes sao excluidos.
4. A matriz verifica cada par doador/receptor. As candidatas sao inseridas no vetor
   FEFO por `(validade, ID)`, deslocando os elementos manualmente.
5. Havendo quantidade suficiente, as primeiras bolsas sao associadas ao pedido no
   resultado e removidas do hash local. Nao podem atender outro pedido do mesmo lote.
6. Sem quantidade suficiente, esse pedido nao consome nenhuma bolsa; os seguintes
   continuam. Nao existe atendimento parcial de um pedido nesta demonstracao.
7. Os hospitais atendidos, sem repeticoes, formam os destinos da rota. A origem do
   painel e `(0,0)`. A cada etapa escolhe-se o destino ainda nao visitado mais proximo
   do ponto atual. A rota e aberta, sem retorno e sem garantia de otimo global.

A validade deve ser **posterior** a data de referencia. Bolsas vencendo hoje sao
excluidas, preservando a regra ja existente. A ordem dos pedidos e a ordem enviada
na entrada; nao ha uma nova fila de urgencia. O mesmo hospital deve manter as mesmas
coordenadas no lote. Coordenadas aceitas sao finitas entre -1000000 e 1000000.

O painel exibe os IDs reais, consultas ao hash, posicao de cada bolsa selecionada,
receptor/doador, validade, alocacoes e percurso com distancia sintetica.

## Preservacao e limites

- Nenhuma nova coluna, tabela, estado ou migracao. Estoque, pedidos e historico nao
  sao alterados pelo endpoint da demonstracao.
- A entrega atestada, recebimento e utilizacao permanecem no fluxo anterior. Selecionar
  uma bolsa nesta demonstracao nao declara que ela foi entregue.
- A lista, fila, pilha, fontes e testes da U1 foram preservados. O Makefile ganhou
  somente um alvo U2 independente; as estruturas antigas nao foram substituidas.
- RSD, instrumentacao, JaCoCo, dependencias, Dockerfile, Compose, CI/CD e Render
  permanecem com suas configuracoes existentes.
- Leitura nao bloqueia o estoque para outras operacoes. Nao ha exclusividade entre
  chamadas concorrentes nem reserva apos o encerramento. Isto e parte do escopo aprovado.
- A matriz vale para concentrado de hemacias. Nao foi generalizada para plasma,
  plaquetas ou crioprecipitado.

AV2 inclui outros algoritmos de busca e ordenacao; eles nao foram acrescentados ao
PI porque os requisitos fornecidos desta entrega pedem especificamente estes quatro.

## Materiais

- [Roteiro e comandos de demonstracao](demonstracao.md)
- [Traducao comentada entre C e Java](traducao-comentada.md)
- [Complexidade baseada nos lacos implementados](complexidade.md)
- [Relatorio de validacao e evidencias](validacao.md)
