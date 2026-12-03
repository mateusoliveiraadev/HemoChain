# Bounded contexts e camadas

Monolito modular: um processo Spring Boot e um banco compartilhado. A separação é por pacote, e o ArchUnit (`ArquiteturaTest`) verifica as regras abaixo a cada `mvn verify`.

## Contextos

| Contexto | Pacote | Responsabilidade | Agregado / tabelas próprias |
|---|---|---|---|
| Estoque | `com.hemochain.estoque` | Bolsa, validade, alertas e descarte | **Bolsa** · `bolsa_hemocomponente`, `alerta_validade` |
| Alocação | `com.hemochain.alocacao` | Compatibilidade ABO/Rh, sugestão FEFO e demonstração integrada AED U2 | Política pura e demonstração temporária · sem tabelas (usa interfaces públicas) |
| Requisição | `com.hemochain.requisicao` | Hospitais, requisições, situação derivada e indicadores de demanda | **Requisição** · `requisicao_hospitalar`, `hospital` |
| Expedição | `com.hemochain.expedicao` | Atestação de entrega, recebimento, utilização e prazo de confirmação | **Entrega** · `entrega_hospitalar` |
| Rastreabilidade | `com.hemochain.rastreabilidade` | Histórico imutável de eventos da bolsa | **EventoBolsa** · `evento_bolsa` |
| Acesso | `com.hemochain.acesso` | Usuário, perfil e senha (BCrypt) | **Usuário** · `usuario` |
| Compartilhado | `com.hemochain.compartilhado` | Vocabulário estável (`TipoSanguineo`, `TipoComponente`) e erros de negócio | — |
| Configuração | `com.hemochain.configuracao` | Relógio, tradução de erros para HTTP, observabilidade | — |

O pacote `com.hemochain.estrutura` preserva listas, filas e pilhas da U1 como exercícios acadêmicos anteriores. Também contém os dados simples, FEFO, hash e vizinho mais próximo da U2, usados por `alocacao.negocio.aplicacao.DemonstracaoAedService`. Esses algoritmos não dependem de Spring nem de persistência. A matriz ABO/Rh permanece na política pura `CompatibilidadeHemacias`.

A demonstração lê pedidos por `AtendimentoDaRequisicao.ficha` e estoque por `ConsultaDeEstoque.listarSemVerificarValidade`, sem descartar bolsas nem gravar alertas. A alocação existe somente na memória da chamada. O atendimento anterior mantém seus contratos e transições. Consulte a [entrega AED U2](../aed/README.md).

## Camadas de cada contexto

```text
<contexto>
  apresentacao      controllers REST, DTOs de entrada/saída, agendadores (adaptadores de entrada)
  negocio
    aplicacao       casos de uso (@Service, @Transactional), portas (interfaces) e interface pública do contexto
    dominio         agregados, objetos de valor, políticas e eventos de domínio — Java puro
  dados             entidades JPA, repositórios Spring Data e adaptadores que implementam as portas
```

Regra de dependência: `apresentacao → negocio.aplicacao → negocio.dominio ← dados`. O domínio não importa Spring, JPA, Jackson nem Servlet.

## Comunicação entre contextos

Nenhum contexto lê ou escreve tabelas de outro. A comunicação usa só:

1. **Interface pública** (`negocio.aplicacao`) do contexto chamado: `ConsultaDeEstoque` e `MovimentacaoDeEstoque` (estoque), `RequisicoesParaAtendimento` (requisição), `CompatibilidadeHemacias` (alocação, política pura).
2. **Eventos de domínio** publicados com `ApplicationEventPublisher` e tratados com `@EventListener` pela rastreabilidade: `BolsaCadastrada`, `BolsaAtualizada`, `BolsaDescartada`, `EntregaRegistrada`, `RecebimentoConfirmado`, `UtilizacaoRegistrada`, `ConfirmacaoAtrasada`. O listener é síncrono e roda na mesma transação: se o evento não for gravado, a operação inteira é desfeita (regra preexistente da US09).

```mermaid
flowchart LR
  EXP[Expedição] -->|MovimentacaoDeEstoque| EST[Estoque]
  EXP -->|RequisicoesParaAtendimento| REQ[Requisição]
  EXP -->|CompatibilidadeHemacias| ALO[Alocação]
  ALO -->|ConsultaDeEstoque| EST
  ALO -->|AtendimentoDaRequisicao.ficha| REQ
  EST -. eventos .-> RAS[Rastreabilidade]
  EXP -. eventos .-> RAS
  RAS -->|ConsultaDeEstoque.existe| EST
```

As associações JPA que atravessavam contextos (`EntregaHospitalar → BolsaHemocomponente/RequisicaoHospitalar`, `EventoBolsa → BolsaHemocomponente`) viraram referências por ID **nas mesmas colunas** (`bolsa_id`, `requisicao_id`). As tabelas e os dados de produção não mudam. No PostgreSQL, a chave estrangeira do histórico continua garantida no banco (`ProtecaoHistoricoPostgres`), como integridade do banco compartilhado, e não como acesso de código.
