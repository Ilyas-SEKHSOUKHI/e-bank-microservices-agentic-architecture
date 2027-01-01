#!/usr/bin/env bash
# Arrete les microservices lances par start-all.sh
cd "$(dirname "$0")/.."
for pid in logs/*.pid; do
  [ -e "$pid" ] || continue
  kill "$(cat "$pid")" 2>/dev/null && echo "Arret de $(basename "$pid" .pid)"
  rm -f "$pid"
done
