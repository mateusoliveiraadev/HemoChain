CC = gcc
CFLAGS = -Wall -Wextra -std=c11 -g
SRC = src/estoque.c src/fila.c src/pilha.c src/main.c
BIN = rota_vital_estruturas

.PHONY: all test clean test-u2

all: $(BIN)

$(BIN): $(SRC)
	$(CC) $(CFLAGS) -o $(BIN) $(SRC)

test: $(BIN)
	./$(BIN)

# Alvo independente: nao substitui a demonstracao nem os testes da Unidade 1.
U2_SRC = src/compatibilidade_u2.c src/fefo_u2.c src/hash_u2.c src/rota_u2.c src/alocacao_u2.c src/demo_u2.c
rota_vital_u2: $(U2_SRC) include/aed_u2.h include/bolsa.h
	$(CC) $(CFLAGS) -o $@ $(U2_SRC) -lm

test-u2: rota_vital_u2
	./rota_vital_u2

clean:
	rm -f $(BIN) rota_vital_u2
