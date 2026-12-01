# Arquitetura DDD do HemoChain (U2 · Parte 3)

Este diretório registra o planejamento DDD transformado em código na branch `feature/u2-parte3-ddd`.

**Origem do planejamento.** O material da Parte 2 (árvore de pacotes, glossário, agregado, cenário Gherkin e devolutiva de 24/11) não estava versionado no repositório e não foi fornecido. Por decisão do grupo, a referência adotada foi a auditoria de 24/11/2026: seção *Contextos e propriedade das regras* de [`docs/auditoria/2026-11-24/relatorio.md`](../auditoria/2026-11-24/relatorio.md), o [plano R00–R11](../auditoria/2026-11-24/plano-refatoracao.md) e as [especificações SDD](../auditoria/2026-11-24/especificacoes.md). As diferenças em relação a essa referência estão em [Diferenças em relação à auditoria](#diferenças-em-relação-à-auditoria).

| Documento | Conteúdo |
|---|---|
| [glossario.md](glossario.md) | Linguagem ubíqua: termos usados em classes, métodos e testes |
| [contextos.md](contextos.md) | Bounded contexts, camadas, comunicação e regra de dependência |
| [sdd-agregado-bolsa.md](sdd-agregado-bolsa.md) | Especificação (escrita antes do código) do agregado Bolsa e dos objetos de valor |

## Diferenças em relação à auditoria

Registradas no README principal, seção [*Diferenças em relação ao planejamento adotado*](../../README.md#diferenças-em-relação-ao-planejamento-adotado).

## Evidências

- [`evidencias/`](evidencias/): saídas do ciclo vermelho → verde → refatoração do agregado Bolsa.
- `ArquiteturaTest` (ArchUnit): camadas e fronteiras verificadas a cada build.
- `src/test/resources/features/ciclo-da-bolsa.feature`: cenários Gherkin executados pelo Cucumber (`ExecutarCenariosBddTest`).
