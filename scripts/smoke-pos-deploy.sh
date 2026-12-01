#!/usr/bin/env bash
# Smoke test pos-deploy do HemoChain. So faz GETs e um login invalido: nao cria dados de negocio.
# (GET /bolsas e /requisicoes/pendencias apenas antecipam as verificacoes agendadas de validade e prazo.)
# Uso: scripts/smoke-pos-deploy.sh https://hemochain.onrender.com
# Roda no job "container" (contra o Compose local) e no job "deploy" (contra a URL publica).
set -euo pipefail

BASE="${1:?Informe a URL base, ex.: https://hemochain.onrender.com}"
BASE="${BASE%/}"
GESTOR=(-H "X-Perfil: GESTOR_HEMOCENTRO")
falhas=0

# verificar <descricao> <status esperado> <trecho esperado no corpo ou vazio> <curl args...>
verificar() {
  local descricao="$1" esperado="$2" trecho="$3"; shift 3
  local corpo status
  corpo="$(mktemp)"
  status="$(curl -sS --max-time 60 -o "$corpo" -w '%{http_code}' "$@" || echo 000)"
  if [[ "$status" == "$esperado" ]] && { [[ -z "$trecho" ]] || grep -qF -- "$trecho" "$corpo"; }; then
    echo "OK    $descricao (HTTP $status)"
  else
    echo "FALHA $descricao: esperado HTTP $esperado${trecho:+ com '$trecho'}, recebido HTTP $status"
    head -c 300 "$corpo"; echo
    falhas=$((falhas + 1))
  fi
  rm -f "$corpo"
}

verificar "health"                                  200 '"status":"UP"' "$BASE/actuator/health"
verificar "pagina inicial"                          200 '<html'          "$BASE/"
verificar "estoque (gestor)"                        200 '['              "${GESTOR[@]}" "$BASE/bolsas"
verificar "estoque sem perfil e recusado"           403 ''               "$BASE/bolsas"
verificar "alertas de validade (gestor)"            200 '['              "${GESTOR[@]}" "$BASE/bolsas/alertas"
verificar "sugestao FEFO compativel (alocacao)"     200 '['              "${GESTOR[@]}" "$BASE/bolsas/compativeis?receptor=O_NEGATIVO"
verificar "receptor invalido e recusado"            400 ''               "${GESTOR[@]}" "$BASE/bolsas/compativeis?receptor=X"
verificar "bolsa inexistente"                       404 ''               "${GESTOR[@]}" "$BASE/bolsas/999999999"
verificar "requisicoes (gestor)"                    200 '['              "${GESTOR[@]}" "$BASE/requisicoes"
verificar "pendencias de recebimento (expedicao)"   200 '['              "${GESTOR[@]}" "$BASE/requisicoes/pendencias"
verificar "login invalido"                          401 ''               -H 'Content-Type: application/json' \
          -d '{"email":"smoke-inexistente@example.invalid","senha":"x"}' "$BASE/usuarios/login"

if (( falhas > 0 )); then
  echo "Smoke test reprovado: $falhas verificacao(oes) falharam."
  exit 1
fi
echo "Smoke test aprovado em $BASE"
