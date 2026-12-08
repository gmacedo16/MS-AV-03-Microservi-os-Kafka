#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

: "${JAVA_HOME:?Defina JAVA_HOME para um JDK 17 antes de executar}"
JAVA="$JAVA_HOME/bin/java"
command -v jq >/dev/null
command -v curl >/dev/null
"$JAVA" -version
LOG_DIR=$(mktemp -d "${TMPDIR:-/tmp}/ms-av-03-e2e.XXXXXX")
pids=()
cleanup() {
    for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
    for pid in "${pids[@]}"; do wait "$pid" 2>/dev/null || true; done
    echo "Logs: $LOG_DIR"
}
trap cleanup EXIT

for port in 8888 8081 8082 8083; do
    if curl -s --max-time 1 "http://localhost:$port/" >/dev/null; then
        echo "Porta $port já atende HTTP; encerre o serviço antes deste teste." >&2
        exit 1
    fi
done

start() {
    "$JAVA" -jar "$1/target/$1-1.0.0-SNAPSHOT.jar" >"$LOG_DIR/$1.log" 2>&1 &
    pids+=("$!")
}
await_http() {
    for attempt in {1..60}; do
        if curl -fsS --max-time 2 "$1" >"$LOG_DIR/ready.json" 2>/dev/null; then return; fi
        sleep 1
    done
    echo "Timeout aguardando $1. Consulte $LOG_DIR" >&2
    return 1
}
request() {
    local method=$1 url=$2 expected=$3 body=${4:-}
    local code
    code=$(curl -sS --max-time 10 -X "$method" "$url" \
        -H 'Content-Type: application/json' -d "$body" \
        -o "$LOG_DIR/response.json" -w '%{http_code}')
    if [[ "$code" != "$expected" ]]; then
        echo "$method $url: esperado $expected, recebido $code" >&2
        cat "$LOG_DIR/response.json" >&2
        return 1
    fi
}
check() { jq -e "$1" "$LOG_DIR/response.json" >/dev/null; }

start config-server
await_http http://localhost:8888/actuator/health
for service in ticket-service technical-service financial-service; do
    request GET "http://localhost:8888/$service/default" 200
    check '.propertySources | length > 0'
    start "$service"
done
await_http http://localhost:8081/api/chamados
await_http http://localhost:8082/api/chamados/tecnico
await_http http://localhost:8083/api/chamados/financeiro

for category in TECNICO FINANCEIRO; do
    if [[ "$category" == TECNICO ]]; then
        port=8082; sector=tecnico; other=http://localhost:8083/api/chamados/financeiro
        update='{"tipoConexao":"FIBRA","velocidadeContratada":500,"velocidadeInformada":100,"possuiSinal":false,"enderecoInstalacao":"Rua E2E, 123","necessitaVisita":true}'
        initial='.tipoConexao == null and .velocidadeContratada == null and .velocidadeInformada == null and .possuiSinal == null and .enderecoInstalacao == null and .necessitaVisita == null'
        updated='.tipoConexao == "FIBRA" and .velocidadeContratada == 500 and .velocidadeInformada == 100 and .possuiSinal == false and .enderecoInstalacao == "Rua E2E, 123" and .necessitaVisita == true'
    else
        port=8083; sector=financeiro; other=http://localhost:8082/api/chamados/tecnico
        update='{"numeroFatura":"FAT-E2E","valorFatura":199.90,"dataVencimento":"2026-12-10","dataPagamento":"2026-12-07","formaPagamento":"PIX"}'
        initial='.numeroFatura == null and .valorFatura == null and .dataVencimento == null and .dataPagamento == null and .formaPagamento == null'
        updated='.numeroFatura == "FAT-E2E" and .valorFatura == 199.90 and .dataVencimento == "2026-12-10" and .dataPagamento == "2026-12-07" and .formaPagamento == "PIX"'
    fi
    payload=$(jq -nc --arg category "$category" '{nomeCliente:"Cliente E2E",email:"e2e@example.com",telefone:"11999999999",categoria:$category,descricao:"Validacao ponta a ponta"}')
    request POST http://localhost:8081/api/chamados 201 "$payload"
    check '.status == "ABERTO" and .dataAbertura != null'
    id=$(jq -r .id "$LOG_DIR/response.json")
    request GET "http://localhost:8081/api/chamados/$id" 200
    check ".id == \"$id\" and .categoria == \"$category\""
    url="http://localhost:$port/api/chamados/$sector"
    await_http "$url/$id"
    request GET "$url/$id" 200
    check "$initial"
    check ".id == \"$id\" and .nomeCliente == \"Cliente E2E\" and .descricao == \"Validacao ponta a ponta\""
    request GET "$other/$id" 404
    request PUT "$url/$id" 200 "$update"
    check "$updated"
    request GET "$url/$id" 200
    check "$updated"
    request GET "$url" 200
    check "any(.[]; .id == \"$id\")"
    request GET http://localhost:8081/api/chamados 200
    check "any(.[]; .id == \"$id\")"
    for attempt in {1..30}; do
        request GET "http://localhost:8081/api/chamados/$id/historico" 200
        if jq -e 'any(.[]; .evento | startswith("ENCAMINHADO:"))' "$LOG_DIR/response.json" >/dev/null; then break; fi
        sleep 1
    done
    check "length == 2 and .[0].evento == \"CHAMADO_CRIADO\" and .[1].evento == \"ENCAMINHADO:chamado-$sector\""
    request PUT "$url/$id" 400 '{}'
    request GET "$url/$id" 200
    check "$updated"
    echo "PASS $category id=$id: Kafka, isolamento de setor, consulta, atualização, listagem, histórico e validação HTTP"
done
request POST http://localhost:8081/api/chamados 400 '{}'
request GET http://localhost:8081/api/chamados/00000000-0000-0000-0000-000000000000 404
echo 'PASS validação ponta a ponta completa'
