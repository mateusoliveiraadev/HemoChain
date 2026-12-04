# Demonstracao ao professor — AED U2

## Iniciar em ambiente sintetico

Na raiz do projeto, com JDK 17 ou superior e rede para o Maven Wrapper:

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.arguments=--server.port=18089 --spring.datasource.url=jdbc:h2:mem:aed-demo --spring.h2.console.enabled=false'
```

Abra `http://localhost:18089/login.html`. Esse comando usa H2 **em memoria**, separado
do banco de trabalho. Os dados desaparecem quando a instancia e encerrada. Nao aponte
os scripts de homologacao para producao ou para a stack RSD existente.
Em Linux/macOS, use `sh mvnw` no lugar de `.\mvnw.cmd`.

## Roteiro de 5–8 minutos

1. Crie um usuario sintetico de hospital e outro de gestor pelos formularios existentes.
2. Como hospital, cadastre tres hospitais sinteticos e um pedido de hemacias A- de
   quantidade 1 para cada um. Use a selecao de contexto hospitalar existente.
3. Como gestor, cadastre tres bolsas O-: uma coletada hoje e duas coletadas 30 dias
   antes de hoje. Com a configuracao didatica padrao, vencem em 35 e 5 dias.
   As duas de mesma validade devem ter codigos distintos.
4. Abra **Entregas e recebimento**, localize **Demonstracao AED U2** e atualize os pedidos.
   Marque os tres pedidos. Nas linhas selecionadas, use respectivamente `(1,0)`,
   `(3,0)` e `(0,2)`. Origem fixa `(0,0)`. Se houver pedidos do mesmo hospital,
   as coordenadas desse hospital precisam coincidir.
5. Execute a demonstracao. Mostre os IDs consultados/selecionados, posicoes do hash,
   compatibilidade O- → A-, validade e desempate pelo menor ID.
6. Mostre que a bolsa da segunda alocacao difere da primeira: o ID anterior saiu do
   indice temporario. A bolsa de validade posterior deve ficar por ultimo.
7. Explique a rota: origem → ponto `(1,0)` → `(3,0)` → `(0,2)`, total aproximado
   **6,605551 unidades sinteticas**. Ordenar so pela distancia inicial daria outra
   sequencia, pois `(0,2)` esta inicialmente mais perto da origem que `(3,0)`.
8. Execute novamente. As mesmas bolsas podem ser escolhidas, porque nenhuma reserva
   foi gravada. Mostre que o atendimento anterior e o estoque continuam disponiveis.
9. Execute o programa C e compare os resultados do exemplo fixo com Java pelo script abaixo.

Os IDs reais da tela sao gerados pelo banco e podem diferir de 1, 4, 7 etc. O exemplo
de equivalencia tem IDs e data fixos para permitir comparacao automatica reproduzivel.
Os testes tambem demonstram bolsa vencida, vencendo hoje, indisponivel e incompativel;
nao e necessario alterar estados manualmente no banco para a apresentacao.

## Compilar C e comprovar equivalencia

Com Python 3 e GCC ou Clang no PATH:

```powershell
python scripts/verificar-aed.py
```

O script executa testes Java direcionados, compila **e executa** U1 e U2 em C com
`-std=c11 -Wall -Wextra -Werror`, compara seis linhas calculadas e grava os resultados
em `target/aed-c.txt`, `target/aed-java.txt` e `target/aed-equivalencia.json`.
Ele deve terminar com `EQUIVALENCIA C/JAVA` e codigo de saida zero. Nao e usado `NDEBUG`,
pois os asserts do demonstrador C devem permanecer ativos.

Se nao houver compilador no Windows, uma alternativa utilizada nesta validacao foi:

```powershell
python -m pip install --target target/ferramentas-c ziglang==0.13.0
python scripts/verificar-aed.py --zig target/ferramentas-c/ziglang/zig.exe
```

Zig e apenas uma ferramenta local de compilacao C, instalada em `target/` ignorado.
Nao e dependencia do projeto, da aplicacao, do POM ou do Dockerfile. Tambem e possivel
informar outro executavel Zig com `--zig CAMINHO`.

Com GCC e Make, os alvos existentes e o novo alvo tambem funcionam separadamente:

```sh
make -C estrutura-dados-c test
make -C estrutura-dados-c test-u2
```

Para repetir a validacao estrita com GCC, incluindo o caso de enums curtos:

```sh
make -B -C estrutura-dados-c CC=gcc CFLAGS="-std=c11 -Wall -Wextra -Wpedantic -Wtype-limits -Werror" test test-u2
make -B -C estrutura-dados-c CC=gcc CFLAGS="-std=c11 -Wall -Wextra -Wpedantic -Wtype-limits -Werror -fshort-enums" test test-u2
```

As duas configuracoes foram verificadas com GCC 14.4.0. Os resultados estao em
[testes e resultados](validacao.md).

## Entrada HTTP minima

Use IDs de requisicoes existentes, de hemacias e com status `SOLICITADA`:

```http
POST /aed/demonstrar
Content-Type: application/json
X-Perfil: GESTOR_HEMOCENTRO

{"pedidos":[{"requisicaoId":101,"x":1,"y":0},{"requisicaoId":102,"x":3,"y":0},{"requisicaoId":103,"x":0,"y":2}]}
```

A resposta informa `escopo: TEMPORARIA_SEM_GRAVACAO`, data de referencia, capacidade
do hash, atendimentos com bolsas escolhidas e rota. Pedido inexistente retorna 404;
pedido ja atendido, 409; corpo/coordenadas/componente invalidos, 400; perfil nao autorizado,
403. Estoque insuficiente e um resultado valido 200, com `atendido=false`, sem alocacao
parcial e sem acrescentar aquele hospital a rota.

O endpoint usa o relogio UTC ja configurado na aplicacao. A data da execucao aparece
no painel. A regra de vencimento exige validade estritamente posterior a essa data.

## Testes dirigidos e regressao final

```powershell
.\mvnw.cmd '-Dtest=CompatibilidadeHemaciasTest,EstoqueFefoTest,IndiceEstoqueHashTest,VizinhoMaisProximoTest,DemonstracaoAedServiceTest,DemonstracaoAedAceitacaoTest,ArquiteturaTest' test
.\mvnw.cmd verify
```

O segundo comando e a regressao completa final e gera cobertura em `target/site/jacoco`.
O teste HTTP usa um banco H2 isolado por padrao. Para repeti-lo em PostgreSQL sintetico,
use o perfil `postgres-test`, as variaveis `HEMOCHAIN_TEST_DB_URL`, `HEMOCHAIN_TEST_DB_USER`,
`HEMOCHAIN_TEST_DB_PASSWORD` e `HEMOCHAIN_AED_TEST_DB_URL` (mesma URL do banco isolado).
Nao reutilize bancos com dados de outras entregas para esses testes.

O teste de navegador do painel esta em `scripts/aed-u2-ui.cjs`. Requer Playwright
ja instalado fora do repositorio e Edge; indique `PLAYWRIGHT_MODULE` com o caminho do
modulo e `HEMOCHAIN_URL` com a instancia sintetica. Ele cria somente dados sinteticos,
exercita o painel e salva capturas desktop/mobile em `target/aed-ui/`.

## Perguntas para os integrantes

- Por que nao usar ordinal do enum Java para a matriz C? As ordens dos enums diferem.
- Como se mantem FEFO sem ordenar tudo ao final? Cada insercao ja abre a posicao correta.
- O que ocorre com IDs que colidem? Ficam encadeados na mesma posicao do hash.
- Por que o vizinho muda a cada etapa? A distancia parte do ultimo ponto visitado.
- Por que hash nao torna todo o fluxo O(1)? Ainda lemos o estoque e fazemos insercoes FEFO.
- Alocar nesta tela reserva no banco? Nao; apenas impede repeticao dentro da execucao.
- Podemos aplicar a matriz ao plasma? Nao; a regra preservada e exclusiva de hemacias.
