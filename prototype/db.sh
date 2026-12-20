#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
vol=$(python3 -c 'import json; print(json.load(open(".prototype-local/demo.json"))["volume"])')
[[ "$vol" =~ ^bank-demo-[0-9a-f]{12}$ ]] || exit 1
id=$(docker ps --filter "volume=$vol" --format '{{.ID}}')
[[ "$id" =~ ^[0-9a-f]+$ ]] || { echo 'Expected one running demo. Start bash prototype/run.sh demo first.'; exit 1; }
if [[ "${1:-}" == shell ]]; then
  exec docker exec -it -e PGOPTIONS=-cdefault_transaction_read_only=on "$id" psql -X -U bankdemo -d bankdemo -P pager=off
fi
docker exec -i -e PGOPTIONS=-cdefault_transaction_read_only=on "$id" psql -X -v ON_ERROR_STOP=1 -U bankdemo -d bankdemo < prototype/inspect.sql
