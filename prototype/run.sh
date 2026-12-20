#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mode=${1:-test}
[[ "$mode" == test || "$mode" == demo ]] || exit 2
for tool in git java mvn npm node python3 docker; do
  command -v "$tool" >/dev/null || { echo "Missing $tool. See prototype/README.md"; exit 1; }
done
docker info >/dev/null
umask 077

# Keep the demo scoped to this Codespace and the local development origins.
if [[ "$mode" == demo && -n "${CODESPACE_NAME:-}" ]]; then
  domain="${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:-app.github.dev}"
  export BANK_DEMO_ORIGINS="http://localhost:4200,https://localhost:4200,https://${CODESPACE_NAME}-4200.${domain}"
fi

work="$PWD/.prototype-local"
mkdir -p "$work"
front="${FRONTEND_DIR:-$work/frontend-mobile}"
if [[ ! -d "$front" ]]; then
  git clone --depth 1 --branch main https://github.com/tarunm12/frontend-mobile.git "$front"
fi
git -C "$front" rev-parse HEAD
(cd "$front" && npm ci --no-audit --no-fund)
mvn -B -ntp clean package
if [[ "$mode" == test ]]; then
  [[ -x "$work/env/bin/python" ]] || python3 -m venv "$work/env"
  "$work/env/bin/python" -m pip install 'playwright==1.55.0'
  "$work/env/bin/python" -m playwright install chromium
  exec "$work/env/bin/python" prototype/start.py "$mode" "$front"
fi
exec python3 prototype/start.py "$mode" "$front"
