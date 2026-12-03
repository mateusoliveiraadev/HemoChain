# HemoChain

Auditoria técnica de **24/11/2026**: [diagnóstico e veredito](docs/auditoria/2026-11-24/relatorio.md), [plano até 01/12](docs/auditoria/2026-11-24/plano-refatoracao.md), [especificações SDD](docs/auditoria/2026-11-24/especificacoes.md) e [cobertura medida](docs/auditoria/2026-11-24/cobertura.md).

Nessa auditoria, a suíte padrão passou de **84 para 98 testes**, sem falhas/erros/ignorados; JaCoCo: **84,63% → 84,89% de linhas**, **75,82% → 77,47% de branches**, **89,17% de métodos**. `./mvnw verify` gera `target/site/jacoco/index.html`; o perfil PostgreSQL gera também `target/site/jacoco-it/index.html`. A reserva exclusiva continua pendente de aprovação e implementação.

URL pública: **https://hemochain.onrender.com** (health: https://hemochain.onrender.com/actuator/health). A versão refatorada com DDD entra no ar pela esteira quando a branch `feature/u2-parte3-ddd` for integrada à `main` (ver [Esteira](#esteira-commit--produção)).

# U2 · Parte 3: HemoChain refatorado com DDD

## Arquitetura

Monolito modular: um processo Spring Boot e um banco PostgreSQL compartilhado, divididos em **bounded contexts**. Cada contexto tem as mesmas três camadas. Documentação completa em [`docs/arquitetura/`](docs/arquitetura/README.md): [contextos e regra de dependência](docs/arquitetura/contextos.md), [glossário (linguagem ubíqua)](docs/arquitetura/glossario.md) e [SDD do agregado Bolsa](docs/arquitetura/sdd-agregado-bolsa.md), escrita antes do código.

### Contextos

| Contexto (pacote `com.hemochain.*`) | Responsabilidade | Agregado / raiz | Tabelas próprias |
|---|---|---|---|
| `estoque` | Bolsa, validade, alertas e descarte | **`Bolsa`** em `estoque/negocio/dominio/Bolsa.java` | `bolsa_hemocomponente`, `alerta_validade` |
| `alocacao` | Compatibilidade ABO/Rh e sugestão FEFO | Política `CompatibilidadeHemacias` | nenhuma (lê o estoque pela interface pública) |
| `requisicao` | Hospitais, requisições, situação derivada, indicadores de demanda | **`Requisicao`** em `requisicao/negocio/dominio/Requisicao.java` | `requisicao_hospitalar`, `hospital` |
| `expedicao` | Atestação de entrega, recebimento, utilização, prazo de confirmação | **`Entrega`** em `expedicao/negocio/dominio/Entrega.java` | `entrega_hospitalar` |
| `rastreabilidade` | Histórico imutável de eventos da bolsa (US09) | `EventoBolsa` em `rastreabilidade/negocio/dominio/EventoBolsa.java` | `evento_bolsa` |
| `acesso` | Usuário, perfil e senha BCrypt | `Usuario` em `acesso/negocio/dominio/Usuario.java` | `usuario` |
| `compartilhado` | Vocabulário estável (`TipoSanguineo`, `TipoComponente`) e erros de negócio | — | — |
| `configuracao` | Relógio único (UTC), tradução de erros para HTTP, observabilidade | — | — |

O pacote `estrutura` (listas, filas e pilhas da U1) é um exercício acadêmico anterior, fora dos contextos.

### Camadas (iguais em todos os contextos)

```text
<contexto>/
  apresentacao/       controllers REST, DTOs de entrada/saída, agendadores
  negocio/
    aplicacao/        casos de uso (@Service, @Transactional), portas e interface pública do contexto
    dominio/          agregados, objetos de valor, políticas e eventos de domínio (Java puro)
  dados/              entidades JPA, Spring Data e adaptadores das portas (inclusive para outros contextos)
```

- **Domínio sem framework:** `negocio.dominio` não importa Spring, JPA, Hibernate, Jackson nem Servlet, e não depende de `apresentacao`, `aplicacao` ou `dados`. Os controllers não usam repositórios.
- **Fronteiras:** nenhum contexto acessa as tabelas, entidades JPA ou controllers de outro. A comunicação usa a interface pública (`ConsultaDeEstoque`, `MovimentacaoDeEstoque`, `AtendimentoDaRequisicao`, `CompatibilidadeHemacias`) ou **eventos de domínio** (`BolsaCadastrada`, `BolsaDescartada`, `EntregaRegistrada`, `RecebimentoConfirmado`...). Estes são publicados com `ApplicationEventPublisher` e gravados no histórico por `@EventListener` (`RegistroDosFatosDaBolsa`), na mesma transação.
- **Evidência automática:** `ArquiteturaTest` (ArchUnit) verifica as três camadas em cada contexto, a pureza do domínio, a aplicação sem HTTP/JPA, o isolamento de `dados`/`apresentacao` entre contextos e a ausência de ciclos. Uma violação deixa o build vermelho. Isso foi comprovado com violações injetadas: as 3 regras afetadas falharam.
- **Banco preservado:** mesmas tabelas e colunas. As associações JPA entre contextos viraram IDs nas mesmas colunas (`bolsa_id`, `requisicao_id`), e as chaves estrangeiras continuam garantidas no PostgreSQL (`ProtecaoHistoricoPostgres`, `IntegridadeDaExpedicaoPostgres`). A atualização foi testada sobre um schema com dados criado pela versão da `main`.

### Agregados e objetos de valor

- **`Bolsa`** é o único ponto de alteração da bolsa (não há setters). Ela recusa, com `RegraDeNegocioViolada` (HTTP 409), corrigir bolsa entregue ou vencida, descartar bolsa válida ou fora do estoque, entregar bolsa vencida, receber íntegra uma bolsa vencida e utilizar sem recebimento íntegro. Objetos de valor imutáveis, validados no construtor (`DadoInvalido`, HTTP 400): `CodigoBolsa`, `VolumeMl`, `Validade`, `PrazosDeValidade`, `LimiaresDeAlerta`, `Descarte`. `TipoSanguineo` é um enum imutável com criação validada por `TipoSanguineo.de(...)`.
- **`Requisicao`** controla hospital, quantidade e situação. A situação é derivada pela `PoliticaDeSituacao` a partir do `ResumoDoAtendimento`, e nunca escrita livremente.
- **`Entrega`** protege recebimento, utilização e alerta de atraso como fatos únicos. `PrazoDeConfirmacao` e `RegraDeAssociacao` completam o domínio da expedição.

### Testes e como rodar

| Nível | Onde | Sem Spring/banco? |
|---|---|---|
| Unitário de domínio (agregados e VOs) | `estoque/negocio/dominio/BolsaTest`, `ObjetosDeValorDoEstoqueTest`, `compartilhado/dominio/TipoSanguineoTest`, `requisicao/negocio/dominio/RequisicaoTest`, `expedicao/negocio/dominio/EntregaTest`, `alocacao/negocio/dominio/CompatibilidadeHemaciasTest` | sim |
| Unitário de aplicação com portas simuladas | `ValidadeServiceTest`, `AtendimentoHospitalarServiceTest`, `RequisicaoIndicadoresServiceTest` | sim |
| Arquitetura | `ArquiteturaTest` (ArchUnit) | sim |
| BDD executável (Gherkin + Cucumber + Spring) | `src/test/resources/features/ciclo-da-bolsa.feature`, executado por `bdd/ExecutarCenariosBddTest` | não (H2) |
| Integração / aceitação HTTP | `EstoqueControllerTest`, `CompatibilidadeAceitacaoTest`, `AtendimentoHospitalarAceitacaoTest`, `RastreabilidadeTransacaoTest`... | não (H2/MockMvc) |
| PostgreSQL real | `HistoricoPostgresIT` + aceitação/rollback no perfil `postgres-it` | não |

```bash
./mvnw verify                      # tudo: unitários, ArchUnit, Cucumber, integração H2, JaCoCo e JAR
./mvnw test -Dtest='BolsaTest,ObjetosDeValorDoEstoqueTest,RequisicaoTest,EntregaTest'   # só domínio
./mvnw test -Dtest=ArquiteturaTest # só as regras de arquitetura
./mvnw test -Dtest=ExecutarCenariosBddTest   # só os cenários Gherkin (relatório em target/cucumber/relatorio.html)
```

Se `./mvnw` der "Permissão negada", use `sh mvnw verify` ou `chmod +x mvnw`.

**Ciclo vermelho → verde → refatoração** (visível no histórico da branch):

```text
5663abb docs: especifica contextos, glossario e agregado Bolsa (SDD antes do codigo)
9e477ad test: especifica invariantes do agregado Bolsa e dos objetos de valor (vermelho)   <- 27 testes, 25 falhas, 1 erro
90b3009 feat: implementa invariantes do agregado Bolsa e objetos de valor (verde)          <- 27/27; suíte 127/127
36a3fff refactor: nomeia as guardas de situacao e validade do agregado Bolsa               <- 27/27
```

O vermelho é de asserção (as classes existiam como esqueleto), não de compilação. Saídas em [`docs/arquitetura/evidencias/`](docs/arquitetura/evidencias/).

### Esteira (commit → produção)

`push/PR → test (mvn verify: unitários, ArchUnit, Cucumber, integração) → postgres (aceitação + IT em PostgreSQL 16) → container (Compose do zero + smoke test) → [só na main] publish (GHCR) → deploy (Render) → health → smoke test pós-deploy na URL pública`.

Teste vermelho em qualquer job interrompe a cadeia: sem imagem e sem deploy. O smoke test ([`scripts/smoke-pos-deploy.sh`](scripts/smoke-pos-deploy.sh)) faz só GETs e um login inválido. Ele confere health, página inicial, estoque, alertas, sugestão FEFO, requisições, pendências e os códigos 400/401/403/404.

### Diferenças em relação ao planejamento adotado

O material da Parte 2 (árvore, glossário, agregado, cenário e devolutiva de 24/11) não estava no repositório nem foi fornecido. A referência foi a auditoria de 24/11 (seção *Contextos e propriedade das regras* e plano R00–R11). Diferenças:

1. **Árvore adotada sem mudanças** (`apresentacao` / `negocio/{aplicacao,dominio}` / `dados`). A Alocação não tem tabelas: sua camada `dados` é uma camada anticorrupção sobre a interface pública do estoque.
2. **Rastreabilidade por eventos de domínio síncronos** (`@EventListener`) em vez de uma porta chamada diretamente. A garantia é a mesma pedida pela auditoria (mesma transação, sem fila assíncrona).
3. **Hospital, indicadores de demanda e gerador de dados sintéticos** ficaram em Requisição, como a auditoria sugeria.
4. **`TipoSanguineo` continua enum** (já imutável, como apontou a auditoria), agora com criação validada.
5. **Relógio unificado em UTC** (decisão que a auditoria deixou pendente). Corrige um defeito do baseline: na `main`, `AtendimentoHospitalarAceitacaoTest` falhava quando a data local e a UTC eram diferentes (21h–24h em Recife).
6. **Fora do escopo desta entrega:** reserva exclusiva FEFO (R04/SDD-02), autenticação real (R07, segue o cabeçalho `X-Perfil`) e migrações versionadas (R09, segue `ddl-auto=update`).
7. Os arquivos `docs/bdd/*.feature` continuam como documentação das entregas anteriores; o Gherkin executável está em `src/test/resources/features/`.

## Uso de IA

Declaração conforme a **PO-CESAR-021**, categoria **Condicionado**: uso permitido com declaração, revisão e validação humana.

- **Ferramenta:** Claude Code (Anthropic), modelo Claude Opus 5.5, executado no repositório local.
- **Finalidade:** apoiar a refatoração para DDD (contextos, camadas, agregados, objetos de valor, portas e eventos), escrever testes (domínio, ArchUnit, Cucumber), o smoke test da esteira e esta documentação, a partir da auditoria de 24/11 e das instruções do grupo.
- **Como foi validado:**
  - `./mvnw verify` completo (resultado abaixo), inclusive no fuso local, onde o baseline da `main` falhava;
  - job PostgreSQL reproduzido localmente com `postgres:16`: 17 testes de aceitação/rollback e 4 IT verdes;
  - atualização simulada: schema e dados criados pela versão da `main`, versão refatorada subindo por cima, smoke aprovado e o fluxo de uma entrega antiga concluído;
  - smoke test e contrato JSON do front conferidos com a aplicação rodando;
  - regras ArchUnit testadas com violações injetadas;
  - histórico do ciclo vermelho → verde → refatoração conferido commit a commit.
- **Pendente de validação humana:** revisão do código pelo grupo, execução da esteira no GitHub e deploy no Render após o merge. O push da branch foi feito pela IA a pedido do grupo em 30/11/2026; a IA não fez merge nem deploy.
- **Revisão do grupo:** _(preencher: nome de quem revisou e data)_.

## Sobre o Projeto
Um Sistema inteligente para gestão da cadeia de hemocomponentes, integrando estoque, compatibilidade, validade e distribuição hospitalar com segurança e eficiência.


## Tecnologias usadas: 
Java 17, Spring Boot 3, PostgreSQL, Docker/Compose e GitHub Actions


## Integrantes:

|Nome|Email|Data de entrada no grupo|
|----|-----|------------------------|
|Mateus Felipe de Souza Oliveira|mfso2@cesar.school|24/08
|Vinicius da Cruz Mendes|vcm5@cesar.school|21/08
|Luiz Felipe Matias Xavier|lfmx@cesar.school|21/08
|Matheus de Assis Carvalho Conolly Silva|maccs@cesar.school|21/08
|Igor Kaua de Souza Siqueira|ikss2@cesar.school|21/08
|Bruno José Cavalcanti Duarte Filho|bjcdf@cesar.school|21/08
|Bruno Sottomayor Martin|bsm4@cesar.school|21/08

## Como rodar o projeto

### Com Docker (recomendado, igual em qualquer maquina)

Requisitos: Docker com Compose v2. Nada de Java ou Maven instalado.

```bash
git clone https://github.com/mateusoliveiraadev/HemoChain.git
cd HemoChain
cp .env.example .env            # Windows (cmd): copy .env.example .env
docker compose up -d --build
docker compose ps               # api e db devem aparecer como "healthy"
curl http://localhost:8080/actuator/health   # {"status":"UP"}
```

Abra http://localhost:8080. Para parar: `docker compose down` (os dados ficam no volume `hemochain-pgdata`). Para apagar tambem os dados: `docker compose down -v`.

Se a porta 8080 estiver ocupada, troque `API_PORT` no `.env`.

### Sem Docker (desenvolvimento local, banco H2 em arquivo)

Requer JDK 17. Na pasta do projeto, execute `./mvnw.cmd spring-boot:run` (Windows) ou `./mvnw spring-boot:run` e abra http://localhost:8080.
Cadastre um usuario sintetico com perfil **Gestor de Hemocentro**, faca login e selecione **Estoque e validade**.
O H2 grava em `./data/hemochain`; mantenha o mesmo diretorio de execucao para reutilizar o banco.
Para compilar, testar e gerar o JAR: `./mvnw.cmd verify`. Encerre a aplicacao antes de reempacotar o JAR no Windows.

---

# Desafio do PI: Container, TDD e Deploy automatizados

URL publica do sistema: **https://hemochain.onrender.com** (health: https://hemochain.onrender.com/actuator/health)

Observacao: o plano gratuito do Render dorme quando fica parado; a primeira requisicao pode levar cerca de 1 minuto.

## E1. Container automatizado

| Arquivo | Papel |
|---|---|
| `Dockerfile` | Multi-stage. Estagio 1 (`maven:3.9-eclipse-temurin-17`) compila e roda `mvn verify`, incluindo todos os testes. Estagio 2 (`eclipse-temurin:17-jre-alpine`) leva somente o JAR, roda como usuario sem privilegios e tem `HEALTHCHECK`. |
| `compose.yaml` | API + PostgreSQL 16, volume nomeado, healthcheck nos dois servicos e `depends_on` com `service_healthy`. |
| `.env.example` | Variaveis necessarias. O `.env` real esta no `.gitignore`. |
| `application-prod.properties` | Perfil usado no container: tudo vem de variaveis de ambiente. |

Se um teste falhar, `docker build` falha: nao existe imagem com teste vermelho.

Evidencias: `docs/evidencias/` (prints de `docker compose ps` e da API respondendo).

## E2. TDD

### Story map (Release 1)

| Backbone | Cadastrar estoque | Controlar validade | Requisitar | Alocar | Governar acesso |
|---|---|---|---|---|---|
| **Release 1** | US01 | US07 | US02 | **US03 (parte 1)** | US08 |
| Depois | | | | US03 reserva (T4), US04 rota | US05 temperatura, US06 painel |

### Historias da Release 1 quebradas em tarefas

**US03 (parte 1): hemacias compativeis por FEFO.** Entregue via TDD neste desafio.

| Tarefa | Nivel do teste | Teste | Situacao |
|---|---|---|---|
| T1 Regra ABO/Rh de hemacias | Unitario | `CompatibilidadeServiceTest` | feito |
| T2 Consulta de bolsas disponiveis ordenada por validade | Integracao (com banco) | `BolsaCompativelRepositoryTest` | feito |
| T3 Endpoint `GET /bolsas/compativeis?receptor=` restrito ao gestor | Aceitacao (BDD) | `CompatibilidadeAceitacaoTest` + `docs/bdd/compatibilidade.feature` | feito |
| T4 Reservar a bolsa para uma requisicao (US03 parte 2) | A definir | | pendente |

**US01 (estoque).** T1 validade por componente (unitario `ValidadeServiceTest`); T2 cadastro, duplicidade e campos obrigatorios (aceitacao `EstoqueControllerTest`); T3 persistencia e consulta (integracao, mesmo teste, H2).

**US07 (alertas e descarte).** T1 limiares 5 e 2 dias e fronteiras (unitario `ValidadeServiceTest`); T2 descarte automatico preserva o registro (integracao `EstoqueControllerTest`); T3 vencidas fora da lista de disponiveis (aceitacao).

**US02 e US08.** `RequisicaoServiceTest`, `UsuarioServiceTest`, `AcessoPorPerfilTest`, `HospitalServiceTest`.

### Testes por nivel

| Nivel | Onde | Como rodar |
|---|---|---|
| Unitario | Politicas sem Spring em `service`, invariantes em `entity/EntregaHospitalarTest`, estruturas em `estrutura` | `mvn test` |
| Integracao (com banco) | `BolsaCompativelRepositoryTest` (`@DataJpaTest`), `EstoqueControllerTest` | `mvn test` |
| Aceitacao | `CompatibilidadeAceitacaoTest` (cenarios Gherkin em `docs/bdd/`) | `mvn test` |
| Integracao com PostgreSQL real | job `postgres`: aceitacao/rollback e `HistoricoPostgresIT` | `mvn -Ppostgres-it -Dtest=AtendimentoHospitalarAceitacaoTest,RastreabilidadeTransacaoTest verify` (banco sintetico e variaveis em `entrega-04/api-e-operacao.md`) |
| Smoke de container | job `container`: Compose e `/actuator/health` | `docker compose up -d --build --wait` |

Rodar tudo: `./mvnw verify` (ou `docker build .`, que roda os testes no 1o estagio).

### Historico red -> green

Na branch `feature/pi-container-tdd-deploy`:

```
test: compatibilidade ABO/Rh de hemacias com FEFO (RED)     <- so testes; o build falha de proposito
feat: sugere hemacias compativeis (ABO/Rh) por FEFO ... (GREEN)
```

Veja com `git log --oneline`. O "vermelho" aqui e falha de compilacao (as classes ainda nao existiam), que e a forma mais comum do primeiro passo do TDD em Java.

### Quais regras ganharam teste primeiro, e por que

- **Compatibilidade ABO/Rh (US03).** Primeiro teste: um erro nessa tabela pode sugerir sangue incompativel para um paciente. E o maior risco do dominio, por isso a tabela completa dos 8 receptores esta no teste.
- **FEFO e bolsa vencida fora da sugestao.** Evita usar bolsa vencida e reduz descarte.
- **Acesso so do gestor ao endpoint.** Dado sensivel de estoque.

### O que ficou sem teste (e por que)

- As regras de US01, US07, US02 e US08 foram entregues antes deste desafio. Elas tem testes, mas **nao ha historico red -> green delas no Git**.
- A suite Maven nao executa a interface. Ha roteiros Playwright em `scripts/`, incluindo `entrega04-ui.cjs`; a execucao de 24/11 esta registrada na auditoria de 24/11/2026.
- `DadosSinteticosService` e `DadosSinteticosController` (gerador de dados de demonstracao).
- Agendamento por `cron` em horario real (o teste chama o metodo de verificacao diretamente).
- Autenticacao real: o acesso por perfil usa o cabecalho `X-Perfil`, mecanismo didatico das entregas anteriores.

### Testes na esteira

O job `test` roda `mvn verify` a cada push e a cada pull request. Teste vermelho deixa o job vermelho e, com a protecao da `main` ativada (ver `docs/DEPLOY.md`), o merge e bloqueado.

## E3. Deploy automatizado

```
push/PR --> [test: mvn verify] --> [container: compose sobe do zero + health] --> (so na main) [publish: imagem no GHCR] --> [deploy: Render] --> health da URL publica
```

- Ferramenta: **GitHub Actions** (`.github/workflows/ci-cd.yml`).
- Fluxo de branch: **GitHub Flow**. Branches curtas -> pull request -> `main` protegida -> deploy a cada merge.
- Provedor: **Render**, servico por imagem Docker (GHCR) + PostgreSQL gerenciado.
- Segredos: no cofre do GitHub (`RENDER_DEPLOY_HOOK_URL`) e nas variaveis do servico no Render. Nada no repositorio.
- Rollback: workflow **Rollback** (`.github/workflows/rollback.yml`). Informe o SHA de um commit estavel; a imagem dele ja esta no GHCR. Alternativa: botao *Rollback* do proprio Render.
- Passo a passo para configurar tudo (uma unica vez): `docs/DEPLOY.md`.
- Evidencias em `docs/evidencias/`:
  - Esteira vermelha: `e3-vermelho.png`; verde com 4 jobs: `e3-verde.png`; checks do PR: `e3-checks-pr.png`
  - Deploy no Render e URL no ar: `e3-render-deploy.png`, `e3-url.png`
  - Protecao da `main` e revisao obrigatoria: `e3-branch-protection.png`, `e3-revisao.png`
  - E1 (container, health, volume): `e1-compose-ps.png`, `e1-health.png`, `e1-volume.png`
  - E2 (TDD): `e2-vermelho.png`, `e2-verde.png`, `e2-historico.png`

## Decisoes

| Decisao | Escolha | Alternativas | Por que |
|---|---|---|---|
| Imagem base | `eclipse-temurin:17-jre-alpine` (runtime) e `maven:3.9-eclipse-temurin-17` (build) | `eclipse-temurin:17-jdk`, `openjdk` | JRE alpine e menor e tem menos pacotes vulneraveis; a compilacao fica no 1o estagio. Java 17 e o `java.version` do `pom.xml`. |
| Dados | PostgreSQL 16 com volume nomeado `hemochain-pgdata` | H2 em arquivo, MySQL, bind mount | Os dados sobrevivem ao `docker compose down`; PostgreSQL e o que o Render oferece como banco gerenciado, entao dev e producao usam o mesmo motor. H2 segue nos testes por ser rapido. |
| Build | Dockerfile multi-stage (build com Maven, runtime so com JRE) | Imagem unica com JDK | A imagem final nao carrega Maven nem codigo-fonte; fica menor e o `mvn verify` roda no 1o estagio, entao imagem so existe se os testes passam. |
| Rede | Rede propria do Compose; a API acessa o banco por `db:5432` | `localhost`, IP fixo | O DNS interno resolve o nome do servico; o banco nao e publicado no host. |
| Testes | Compatibilidade ABO/Rh primeiro | Validade, cadastro | Um erro ali poe um paciente em risco. |
| Fluxo de branch | GitHub Flow | Git Flow, GitLab Flow | Grupo pequeno, uma versao no ar, deploy a cada merge na `main`. |
| CI/CD e deploy | GitHub Actions + Render (imagem do GHCR) | GitLab CI, Railway, Fly.io | O codigo ja esta no GitHub; o Render tem plano gratuito e implanta uma imagem por tag, o que torna o rollback trivial. |
| Segredos | GitHub Secrets e variaveis do Render; `.env` no `.gitignore` | `.env` versionado | Senha de banco e URL do hook nunca entram no Git. `.env.example` so tem valores ficticios. |
| Healthcheck | Actuator `/actuator/health` | Endpoint proprio | Padrao do Spring Boot, sem detalhes expostos. |

## Uso de IA no Desafio do PI (20/10)

Declarado conforme a regra da disciplina. A IA rascunhou; o grupo valida e assina.

- **Ferramenta:** Claude (Anthropic), via Claude Code. As entregas anteriores usaram o Codex (ver Entrega 03).
- **O que a IA produziu neste desafio:** `Dockerfile`, `compose.yaml`, `.env.example`, perfil `prod`, workflows do GitHub Actions, `docs/DEPLOY.md`, os testes e a implementacao da compatibilidade ABO/Rh, este texto do README.
- **Prompt principal:** "Atue como Engenheiro de Software Sênior e Especialista em DevOps. Com base na estrutura atual do repositório HemoChain e nos requisitos do Desafio do PI (Container, TDD e Deploy Automatizados), realize a implementação das seguintes entregas diretamente na estrutura de pastas do projeto:

Regras de Negócio e TDD: Implemente a lógica de compatibilidade sanguínea ABO/Rh para os 8 tipos de receptores utilizando desenvolvimento guiado por testes (TDD).

Containerização: Crie o Dockerfile (utilizando multi-stage build para otimização), o compose.yaml configurado com o perfil prod e o arquivo .env.example.

Automação (CI/CD): Configure os workflows do GitHub Actions para automação de build, testes e deploy.

Documentação: Elabore o guia detalhado em docs/DEPLOY.md e atualize o README.md com as instruções de execução do projeto.

Diretrizes de execução: Priorize código limpo, siga as boas práticas do Spring Boot e salve todas as alterações diretamente nos arquivos correspondentes do repositório."
- **Limite conhecido:** o ambiente da IA nao conseguia baixar dependencias do Maven nem executar os testes. Por isso a validacao real foi feita pelo grupo: `docker compose up`, `mvn verify`, a esteira no GitHub Actions e o deploy no Render, com prints em `docs/evidencias/`.
- **Tambem gerado com IA:** os slides da apresentacao.
- **Validacao do grupo:** revisado por Bruno Martin em 20/10/2026.

---

# 1° Entrega 31/08 (Finalizado):
### 1. Histórias de Usuário
Foram definidas histórias de usuário claras e concisas, contendo descrição da funcionalidade, valor de negócio e critérios de aceitação utilizando BDD.

📄 Documento com as histórias:
https://github.com/mateusoliveiraadev/HemoChain/blob/main/User%20Stories.md

---

### 2. Protótipo Lo-Fi (Figma)
Protótipo de baixa fidelidade do HemoChain, desenvolvido no Figma de forma simples e intuitiva, contemplando as histórias de usuário US01, US02, US05, US06, US07 e US08 nesta primeira versão.

🎨 Acessar protótipo no Figma: https://www.figma.com/proto/9bukhNOO1d01FuRTQAeykD/EmoChain-entrega-01?node-id=3-3&p=f&t=Zfx04rPM9AhRBeHz-0&scaling=min-zoom&content-scaling=fixed&page-id=0%3A1&starting-point-node-id=3%3A3

---

### 3. Screencast do Protótipo

Demonstração da navegação e dos principais fluxos do primeiro protótipo Lo-Fi do HemoChain, contemplando as histórias de usuário US01, US02, US05, US06, US07 e US08.

▶️ Assistir no Youtube: https://youtu.be/oIFck2dseac?is=qg6glqN-vfdn1oYj

---

# 2° Entrega 21/09 (Finalizado):
### 1. Histórias de Usuário
Nesta entrega, implementamos mais 2 histórias ao nosso protótipo: a US08 - Controle de acesso por perfil de usuário e a US02 - Registro de requisição hospitalar. Com isso, ampliamos as funcionalidades do sistema e avançamos na implementação dos principais recursos previstos para o projeto.

📄 Documento com as histórias implementadas:
https://github.com/user-attachments/files/32494810/post-its.md


---

### 2. Issue/Bug Tracker
Este Bug Tracker reúne os principais problemas identificados durante o desenvolvimento, documentando suas causas e respectivas correções.
Também apresenta a classificação dos bugs por tipo, severidade e status, facilitando o acompanhamento e controle das correções.


<img width="660" height="640" alt="Captura de tela 2026-09-21 230835" src="https://github.com/user-attachments/assets/708f2148-4038-416a-a0e9-4acd630c6d7a" />

---

### 3. Screencast do Protótipo 
Neste vídeo, apresentamos uma demonstração do protótipo do HemoChain, mostrando o funcionamento do sistema e suas principais funcionalidades na prática.

▶️ Assistir no Youtube: https://youtu.be/DEyscop7MSQ

---

### 4. Screencast do Código 
Neste vídeo, apresentamos a implementação da aplicação utilizando Spring, explicando sua estrutura e demonstrando as histórias implementadas durante o desenvolvimento do projeto.

▶️ Assistir no Youtube: https://youtu.be/abhnkK4AO8s

---

# 3° Entrega 19/10 (Finalizado):

### 1. Histórias de Usuário
Neste documento, apresentamos as histórias de usuário definidas para a Entrega 03 do projeto HemoChain, com foco no gerenciamento de estoque de hemocomponentes e no controle de vencimentos

📄 Documento com as histórias implementadas:
[post-its.md](https://github.com/user-attachments/files/33717714/post-its.md)

---

### 2. Issue/Bug Tracker
Neste material, apresentamos o Bug Tracker da Entrega 03 do projeto HemoChain, documentando dois bugs identificados e corrigidos durante o desenvolvimento do sistema.

<img width="1600" height="1080" alt="bug-tracker" src="https://github.com/user-attachments/assets/b5005ea8-578f-4345-aead-b7e4b3bcf017" />

---

### 3. Screencast do Protótipo 
Neste vídeo, apresentamos uma demonstração prática do sistema desenvolvido, mostrando suas funcionalidades e como a aplicação funciona na prática.

O objetivo é demonstrar o funcionamento do sistema, apresentar seus principais recursos e mostrar os resultados do desenvolvimento do projeto.

▶️ Assistir no Youtube: https://youtu.be/-vNAE4rWjag

---

### 4. Screencast do Código 
Neste vídeo, apresentamos uma explicação do código desenvolvido para a aplicação utilizando Java e Spring Boot, demonstrando sua estrutura e o funcionamento dos principais componentes do projeto.

O objetivo é apresentar como o código foi organizado, explicar as principais partes da aplicação e mostrar como o Spring Boot é utilizado no desenvolvimento do backend.

▶️ Assistir no Youtube: https://youtu.be/LUkFA9IbRyM

---

# Entrega 04 09/11 (Finalizado)

Implementação e homologação local em 10/11/2026. [Branch publicada](https://github.com/mateusoliveiraadev/HemoChain/tree/feature/entrega-04-rastreabilidade-recebimento) e [PR Draft #8](https://github.com/mateusoliveiraadev/HemoChain/pull/8) disponíveis para revisão. Os vídeos dependem da equipe; o [relatório final](entrega-04/homologacao.md) distingue **CONCLUÍDO**, **PENDENTE** e **BLOQUEADO**.

### 1. Histórias de Usuário

#### Histórias implementadas — formato POST-IT

**US09 — Rastreabilidade completa da bolsa**

**Como** gestor de estoque do hemocentro, **eu quero** consultar os eventos automaticamente registrados de cada bolsa, **para que** acompanhe seu ciclo com histórico auditável e preservado.

Funcionalidades: cadastro, atualização com antes/depois, descarte, entrega atestada, recebimento, utilização e atraso de confirmação. Cada evento identifica bolsa, tipo, data/hora UTC, origem e detalhes. API e telas exibem ordem cronológica. Eventos e mudanças de estado são transacionais; PostgreSQL bloqueia alteração, exclusão e truncate do histórico. Bolsas anteriores não recebem histórico retroativo fabricado.

BDD: **Dado** que uma bolsa passou por diferentes estados, **quando** o gestor consultar seu histórico, **então** os eventos aparecem em ordem cronológica com data/hora e responsável ou origem. **Dado** um evento registrado, **quando** alguém tentar modificá-lo ou excluí-lo, **então** a operação é bloqueada e o registro original preservado.

**US10 — Confirmação de recebimento e uso hospitalar**

**Como** hospital solicitante, **eu quero** confirmar a condição de recebimento e registrar a utilização da bolsa entregue, **para que** o hemocentro acompanhe o desfecho da requisição.

Funcionalidades: vínculo explícito bolsa/requisição por atestação de entrega já ocorrida; seleção manual ABO/Rh/FEFO de hemácias; contexto hospitalar validado; condição íntegra ou não conforme; recebimento e uso sem duplicidade; estados totais/parciais; prazo configurável e alerta persistente integrado à US09. A **reserva automática da US03 continua pendente**. Não foram implementadas US04, US05 ou US06 nesta entrega.

BDD: **Dado** que uma bolsa foi entregue ao hospital, **quando** o hospital autorizado confirmar condição íntegra, **então** a requisição de uma bolsa passa a recebida e a bolsa fica apta a registrar uso enquanto válida. **Dado** que a entrega ultrapassou o prazo configurado sem confirmação, **quando** a verificação ocorrer, **então** gera alerta e sinaliza recebimento pendente.

📄 [POST-IT completo, critérios, evidências e limitações](entrega-04/post-its.md) · [BDD](docs/bdd/rastreabilidade-recebimento.feature) · [API e operação](entrega-04/api-e-operacao.md).

Fluxo demonstrável: **estoque → requisição → sugestão FEFO → atestação de entrega → recebimento → utilização → histórico final**. Use o novo botão **Entregas e recebimento** no menu. O hospital seleciona seu contexto nas telas; chamadas hospitalares exigem `X-Hospital-Id` além de `X-Perfil`. Esse mecanismo continua didático, sem autenticação robusta ou uso clínico homologado.

Prazo padrão: `recebimento.prazo=PT24H` (variável `RECEBIMENTO_PRAZO`). Verificação automática: 60 segundos. Na base exclusiva de demonstração, o prazo foi reduzido para cinco segundos para produzir o alerta de verdade. O registro de entrega é manual e não implementa transporte.

Testes locais: suíte completa com **83 testes** no build Docker/Java 17; PostgreSQL real com **17 testes de aceitação/rollback e 4 de integridade, migração e concorrência**. Jornada real da interface validada por Playwright/Edge; detalhes, comandos e resultados em [homologação](entrega-04/homologacao.md) e [evidências](entrega-04/evidencias/README.md). **GitHub Actions aprovado** em [push](https://github.com/mateusoliveiraadev/HemoChain/actions/runs/42755213594) e [PR](https://github.com/mateusoliveiraadev/HemoChain/actions/runs/42755395418): Maven, PostgreSQL, Docker/Compose e healthcheck. [Resultados remotos e checks atuais](entrega-04/evidencias/ci-github-actions.md). Publicação de imagem e deploy foram ignorados.

---

### 2. Issue/Bug Tracker

Quatro defeitos documentados: acesso entre contextos hospitalares, validação JPA de campo transitório, evolução do CHECK de status e DDL de default na reinicialização. Causa, severidade, correção e validação no [tracker](entrega-04/bug-tracker.md).

![Issues da Entrega 04 no GitHub](entrega-04/evidencias/github-issues.png)

Issues publicadas: [#4 — contexto hospitalar](https://github.com/mateusoliveiraadev/HemoChain/issues/4), [#5 — validação transitória](https://github.com/mateusoliveiraadev/HemoChain/issues/5), [#6 — estados legados](https://github.com/mateusoliveiraadev/HemoChain/issues/6) e [#7 — default PostgreSQL](https://github.com/mateusoliveiraadev/HemoChain/issues/7). Todas associadas ao [PR Draft #8](https://github.com/mateusoliveiraadev/HemoChain/pull/8), aguardando revisão e merge. O [quadro detalhado](entrega-04/bug-tracker.md) e sua [captura local](entrega-04/evidencias/bug-tracker.png) complementam o tracker. A imagem preexistente da Entrega 03 permanece preservada.

---

### 3. Screencast do Protótipo

Roteiro completo com telas, ações, falas e instruções: [screencast do sistema](entrega-04/roteiro-screencast-sistema.md). Capturas reais: [jornada e alerta](entrega-04/evidencias/README.md).

▶️ Assistir no Youtube: https://youtu.be/piyhNMP8Kl0

---

### 4. Screencast do Código

Roteiro com entidades, controllers, services, repositories, transações, testes e integração: [screencast do código](entrega-04/roteiro-screencast-codigo.md).

▶️ Assistir no Youtube: https://youtu.be/f07L0n2BKNA 

---

### Apresentação final e homologação

[Roteiro do produto integrado](entrega-04/roteiro-apresentacao-final.md) · [Auditoria inicial](entrega-04/auditoria.md) · [Checklist e relatório final](entrega-04/homologacao.md).

Implementação, testes e materiais preparados com apoio do **Codex**. A equipe deve revisar, compreender a solução e declarar o uso de IA conforme a disciplina. Sem merge na main ou deploy de produção nesta atividade.

---














## Observabilidade

A demonstração de RSD usa `compose.observabilidade.yaml`, com banco sintético e volumes separados do Compose de trabalho. Actuator/Micrometer, Prometheus, Grafana, Loki, Tempo, Node Exporter e cAdvisor; carga limitada opcional. [Instruções, métricas e evidências reais](docs/observabilidade/README.md). O Quick Tunnel foi autorizado e validado em 27/11/2026, exclusivamente para o Grafana, com usuário Viewer. [Acesso remoto e disponibilidade](docs/observabilidade/acesso-remoto.md). A janela de correção e o PDF final ainda precisam ser confirmados.
