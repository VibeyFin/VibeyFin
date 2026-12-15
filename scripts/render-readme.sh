#!/bin/bash
# Renders the README panels (design/readme/panels.html) to docs/images/readme/<panel>.webp. Needs Chrome and cwebp.
set -euo pipefail
cd "$(dirname "$0")/.."

CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
PORT=8767
PANELS="hero artwork player screens yours"
OUT="docs/images/readme"
WORK="$(mktemp -d)"

[ -x "$CHROME" ] || { echo "Chrome not found; set CHROME to its binary" >&2; exit 1; }
command -v cwebp >/dev/null || { echo "cwebp not found (brew install webp)" >&2; exit 1; }
python3 -m http.server "$PORT" --bind 127.0.0.1 >/dev/null 2>&1 &
SERVER=$!
trap 'kill "$SERVER"; rm -rf "$WORK"' EXIT
sleep 1

mkdir -p "$OUT"
for panel in $PANELS; do
  "$CHROME" --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=1 \
    --default-background-color=00000000 --window-size=1760,800 --virtual-time-budget=4000 \
    --screenshot="$WORK/$panel.png" "http://127.0.0.1:$PORT/design/readme/panels.html#$panel" >/dev/null 2>&1
  cwebp -quiet -q 88 "$WORK/$panel.png" -o "$OUT/$panel.webp"
  echo "Rendered $OUT/$panel.webp"
done
