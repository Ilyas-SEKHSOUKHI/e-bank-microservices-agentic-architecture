#!/usr/bin/env bash
# Compile puis lance tous les microservices. Journaux dans logs/. Arret : scripts/stop-all.sh
# Prerequis : docker compose up -d (Keycloak et Kafka)
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs

services=(discovery-service config-service customer-service ebank-service credit-service analytics-service releves-service ebank-bot gateway-service)
declare -A ports=([discovery-service]=8761 [config-service]=8888 [customer-service]=8056 [ebank-service]=8057
  [credit-service]=8059 [analytics-service]=8061 [releves-service]=8060 [ebank-bot]=8058 [gateway-service]=9999)

start() {
  java -jar "$1"/target/"$1"-0.0.1-SNAPSHOT.jar > "logs/$1.log" 2>&1 &
  echo $! > "logs/$1.pid"
}

wait_for() {
  for _ in $(seq 120); do
    if curl -s -o /dev/null "http://localhost:${ports[$1]}/actuator/health"; then echo "  $1 : http://localhost:${ports[$1]}"; return; fi
    if ! kill -0 "$(cat "logs/$1.pid")" 2>/dev/null; then break; fi
    sleep 1
  done
  echo "Echec du demarrage de $1, voir logs/$1.log" >&2; exit 1
}

if [[ "${1:-}" != "--no-build" ]]; then
  for s in "${services[@]}"; do echo "Compilation de $s"; (cd "$s" && sh ./mvnw -q -B -DskipTests package); done
fi

echo "Demarrage"
# La configuration, la decouverte et les clients d'abord : les autres services en dependent
for s in discovery-service config-service; do start "$s"; done
for s in discovery-service config-service; do wait_for "$s"; done
start customer-service; wait_for customer-service
others=(ebank-service credit-service analytics-service releves-service gateway-service)
for s in "${others[@]}"; do start "$s"; done
for s in "${others[@]}"; do wait_for "$s"; done
# Le chatbot charge les outils MCP des microservices en demarrant : il passe en dernier
start ebank-bot; wait_for ebank-bot
echo "Pret. La Gateway voit les services apres environ 30 s (rafraichissement Eureka)."
