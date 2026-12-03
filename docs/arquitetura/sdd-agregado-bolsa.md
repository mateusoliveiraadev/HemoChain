# SDD — Agregado Bolsa e objetos de valor do estoque

**Situação:** especificação escrita antes do código (commit anterior aos testes). Ela retoma a SDD-03 da auditoria de 24/11 (*Estoque, validade e descarte*) e as tarefas R02/R03 do plano.

## Problema

`BolsaHemocomponente` era ao mesmo tempo entidade JPA, corpo JSON e "domínio". Com `setStatus`/`setValidade`, qualquer chamador podia pôr a bolsa em qualquer situação. As regras ficavam espalhadas em `BolsaService`, `ValidadeService` e `AtendimentoHospitalarService`, e `descartar` aceitava até bolsa entregue ou utilizada.

## Decisão

- `Bolsa` vira a **raiz do agregado**, em Java puro (`estoque.negocio.dominio`), sem setters. A situação só muda pelos métodos abaixo.
- A persistência fica em `estoque.dados.BolsaJpa` (mesma tabela `bolsa_hemocomponente`), com mapeamento explícito. O JSON fica em DTOs da apresentação.
- "Hoje" vem do `Clock` da aplicação (UTC, como em produção). Ninguém usa `LocalDate.now()` sem relógio.

## Objetos de valor (imutáveis, validados no construtor)

| VO | Regra | Erro |
|---|---|---|
| `CodigoBolsa` | Obrigatório; remove espaços das pontas; maiúsculas (`Locale.ROOT`); até 60 caracteres | `DadoInvalido` |
| `VolumeMl` | De 1 a 10000 | `DadoInvalido` |
| `Validade` | Coleta e vencimento obrigatórios; vencimento depois da coleta. `vencidaEm(hoje)` ⇔ vencimento ≤ hoje; `diasRestantes(hoje)` | `DadoInvalido` |
| `PrazosDeValidade` | Dias positivos para os quatro componentes; `validadePara(componente, coleta)` | `DadoInvalido` |
| `LimiaresDeAlerta` | Pelo menos um limiar; todos positivos; `atingidos(diasRestantes)` | `DadoInvalido` |
| `TipoSanguineo` | Enum imutável; `TipoSanguineo.de("O_NEGATIVO")` recusa valor desconhecido | `DadoInvalido` |

`DadoInvalido` estende `IllegalArgumentException` e vira HTTP 400. `RegraDeNegocioViolada` estende `IllegalStateException` e vira HTTP 409.

## Invariantes da raiz `Bolsa`

1. **Cadastrar:** coleta não pode ser futura; a validade é calculada pelos prazos; a bolsa nasce `DISPONIVEL`, sem descarte.
2. **Corrigir cadastro:** só bolsa `DISPONIVEL` e não vencida; recalcula a validade. Caso contrário: "Somente bolsa disponivel e valida pode ser alterada."
3. **Descartar por validade:** só bolsa `DISPONIVEL` e vencida. Registra instante (precisão de microssegundos), motivo "Validade atingida ou ultrapassada" e responsável `SISTEMA`. Repetir em bolsa já `DESCARTADO` não altera nada, e o primeiro descarte é preservado. Bolsa válida, entregue, recebida, bloqueada ou utilizada é recusada.
4. **Registrar entrega:** `DISPONIVEL` e não vencida → `ENTREGUE`.
5. **Confirmar recebimento íntegro:** `ENTREGUE` e não vencida → `RECEBIDA`. Vencida: "registre recebimento nao conforme".
6. **Bloquear por não conformidade:** `ENTREGUE` → `BLOQUEADA` (aceita bolsa vencida).
7. **Registrar utilização:** `RECEBIDA` e não vencida → `UTILIZADA`.
8. Uma operação recusada não modifica nenhum campo.

## Critérios de aceite → testes

| Critério | Teste (sem Spring nem banco) |
|---|---|
| VOs recusam valores inválidos e normalizam o código | `CodigoBolsaTest`, `VolumeMlTest`, `ValidadeTest`, `PrazosDeValidadeTest`, `LimiaresDeAlertaTest`, `TipoSanguineoTest` |
| Invariantes 1–8, fronteiras −1/0/+1 dia | `BolsaTest` |
| Fluxo com Spring, banco e histórico | `ciclo-da-bolsa.feature` (Cucumber) e testes de aceitação já existentes |

Cenários executáveis: [`src/test/resources/features/ciclo-da-bolsa.feature`](../../src/test/resources/features/ciclo-da-bolsa.feature), rodados pelo Cucumber em `ExecutarCenariosBddTest`. Durante a implementação, o primeiro cenário foi refinado: a bolsa é coletada há 34 dias e vence no dia seguinte. Assim, o descarte vem da verificação de validade, e não do próprio cadastro. O segundo cenário passou a conferir também o histórico.

```gherkin
# language: pt
Funcionalidade: Ciclo de vida da bolsa no estoque
  Cenário: Bolsa vencida é descartada pela verificação de validade
    Dado uma bolsa de "CONCENTRADO_HEMACIAS" "O_NEGATIVO" coletada há 34 dias
    Quando a verificação de validade é executada no dia seguinte
    Então a bolsa fica na situação "DESCARTADO"
    E o histórico da bolsa registra "CADASTRADA, DESCARTADA"

  Cenário: Bolsa entregue não pode ter o cadastro corrigido
    Dado uma bolsa de "CONCENTRADO_HEMACIAS" "O_NEGATIVO" coletada há 1 dias
    E a bolsa foi entregue para uma requisição "A_NEGATIVO"
    Quando o gestor tenta corrigir o volume da bolsa para 300 mL
    Então a correção é recusada por violar a regra do agregado
    E a bolsa continua na situação "ENTREGUE"
    E o histórico da bolsa registra "CADASTRADA, ENTREGA_REGISTRADA"

  Cenário: Sugestão FEFO de hemácias compatíveis
    Dado bolsas de hemácias "A_NEGATIVO" coletada há 1 dias, "O_NEGATIVO" coletada há 30 dias e "A_POSITIVO" coletada há 30 dias
    Quando o gestor pede a sugestão para um receptor "A_NEGATIVO"
    Então a sugestão traz, nesta ordem, "O_NEGATIVO, A_NEGATIVO"
```
