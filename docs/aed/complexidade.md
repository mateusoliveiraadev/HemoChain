# Complexidade a partir do codigo implementado

Convencoes: `n` = bolsas lidas, `p` = pedidos, `m` = posicoes do hash, `k_i` = candidatas
validas e compativeis do pedido i, `q` = bolsas alocadas no lote, `d` = hospitais
distintos atendidos. IDs, datas, tipos e coordenadas possuem tamanho fixo neste modelo.
No fluxo `m=2*n+1`, `k_i<=n`, `q<=n` e `d<=p`. O banco e a serializacao sao discutidos
separadamente; nao sao ocultados sob o custo de uma consulta hash.

## Matriz ABO/Rh

`podeDoarHemacias` valida duas entradas, executa dois switches com oito casos e consulta
uma posicao. Melhor, medio e pior: **Theta(1)**. C faz validacoes de faixa e a mesma
consulta. A matriz tem 64 posicoes constantes: **Theta(1)** de espaco.
`doadoresCompativeis` percorre oito tipos: tambem Theta(1) neste dominio fixo. A
validacao exaustiva testa 8*8 pares; nao e um percurso do estoque.

## FEFO por insercao em vetor

`EstoqueFefo.inserir` / `aed_fefo_inserir` comparam com o elemento anterior e deslocam
ate abrir espaco. Com `k` elementos existentes:

- Melhor: **Theta(1)**, quando entra no final ou o vetor esta vazio.
- Medio: **Theta(k)**, supondo posicao de insercao aproximadamente uniforme.
- Pior: **Theta(k)**, quando todos os elementos precisam ser deslocados.
- Espaco auxiliar da insercao: Theta(1); o vetor reservado ocupa **Theta(n)** no fluxo.

Para construir `k_i` candidatas: melhor Theta(k_i), medio/pior Theta(k_i^2), pela soma
de deslocamentos `0+1+...+(k_i-1)`. Em Java criar o vetor de capacidade n tambem custa
Theta(n), pois suas referencias sao inicializadas. Acessar uma posicao com `obter` e
Theta(1). Copiar as primeiras `quantidade` bolsas e linear na quantidade.
FEFO nao elimina a necessidade de percorrer o estoque, verificar status/validade e
consultar a matriz. Nao se atribui O(1) a toda a selecao.

## Hash com encadeamento separado

`posicao` calcula um modulo: Theta(1). `buscar` e `remover` percorrem uma cadeia.
`inserir` primeiro chama `buscar` para impedir duplicata, depois liga um no na cabeca.
Se `l` e o comprimento da cadeia, essas operacoes custam O(1+l).

- Melhor: Theta(1), cadeia vazia ou chave na cabeca.
- Esperado: **Theta(1+alpha)**, com boa distribuicao, `alpha=n/m`.
- Pior: **Theta(n)**, se os IDs colidirem na mesma posicao.
- A remocao continua tendo custo de busca, mesmo que religar o elo seja constante.
- Armazenamento: **Theta(n+m)**, somando vetor e nos. Auxiliar por busca/remocao: Theta(1).

No fluxo a capacidade cresce com o tamanho da entrada e alpha<1/2. O custo esperado
por operacao e constante sob a hipotese de boa distribuicao; IDs adversarios ainda
podem colidir. Construir o indice custa O(m+n) esperado e O(m+n^2) no pior caso,
pois a verificacao de duplicata pode percorrer cadeias cada vez maiores. Em C liberar
o indice custa Theta(m+n). Nao existe redimensionamento ou custo amortizado de rehash.

## Vizinho mais proximo

O primeiro par de lacos valida IDs duplicados em `d*(d-1)/2` comparacoes. O laco de
etapas depois executa `d` varreduras de `d` posicoes. Ha `d*(d+1)/2` calculos de
distancia entre destinos ainda nao visitados. Cada calculo aritmetico tem custo constante.

Para d crescente, melhor, medio e pior: **Theta(d^2)**. Mesmo com vizinhos obvios, nao
ha encerramento antecipado da varredura. Vazio/um destino tem custo constante.
Visitados e percurso usam **Theta(d)** de espaco. Nao ha matriz de distancias d*d:
as distancias sao calculadas sob demanda. A matriz ABO/Rh e outra estrutura, de tamanho fixo.

## Fluxo integrado Java

O codigo real executa:

1. Validacao dos pedidos e coordenadas do mesmo hospital: Theta(p^2).
2. Construcao do hash: O(m+n) esperado; O(m+n^2) pior.
3. Para cada pedido, n consultas hash e verificacoes constantes. Custo esperado O(p*n);
   pior O(p*n^2) por colisoes. O contador mostrado no painel e n por pedido, inclusive
   consultas a IDs ja alocados, que retornam ausentes.
4. Construcao FEFO de cada pedido: O(p*n + soma(k_i^2)), incluindo criacao dos vetores.
5. Alocacao e remocao de q bolsas: O(q) esperado; O(q*n) pior. Como q<=n, este ultimo
   termo ja cabe no O(n^2) da expressao abaixo.
6. Eliminacao de hospitais repetidos por varredura: O(p*d), limitado por O(p^2).
7. Rota: Theta(d^2).

Assim, um limite superior esperado e:

`O(m + n + p^2 + p*n + soma(k_i^2) + d^2)`.

Com todas as colisoes, o limite superior e:

`O(m + n^2 + p^2 + p*n^2 + soma(k_i^2) + d^2)`.

Para um pedido, FEFO pode dominar com O(n^2), mesmo com hash bem distribuido. Isso
e aceitavel para o exemplo academico e nao foi disfarçado como otimizacao de banco.
Espaco vivo dos vetores, hash, destinos e resultados: **O(n+p+d)**, pois q<=n e nao
guardamos um log de todas as comparacoes. O GC pode recolher os vetores de pedidos
anteriores quando deixam de ser referenciados. C libera cada FEFO explicitamente.

No exemplo C, `aed_alocar` tem a mesma varredura, matriz, insercoes e remocoes por
pedido. O programa demonstrador usa tres pedidos fixos de hospitais distintos; a
validacao de lote e a deduplicacao geral de hospitais ficam na aplicacao Java.

## Banco e aplicacao

O endpoint le p pedidos pela interface publica `AtendimentoDaRequisicao.ficha` e
materializa n bolsas por `ConsultaDeEstoque.listarSemVerificarValidade`. A leitura
dos pedidos tambem resolve seus hospitais. Ha O(p) consultas de pedido/hospital e
uma consulta de estoque. Esta ultima reaproveita `listarPorValidade(null)` e pode
ordenar os dados no banco; isso nao substitui a insercao FEFO manual. O tempo de SQL,
indices, ordenacao, rede e hidratacao nao e provado pela notacao dos algoritmos em memoria.
Serializacao e exibicao percorrem os resultados (ate q bolsas, p pedidos e d+1 pontos).
O endpoint nao executa atualizacao, reserva, descarte ou registro de evento.

Nao se atribuiu a uma consulta PostgreSQL a funcao de cumprir o requisito de hash ou
de insercao ordenada. Medicoes de JaCoCo indicam cobertura, nao provam complexidade.
