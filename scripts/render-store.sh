#!/bin/bash
# Renders the store screenshots (design/store/store.html with the captions in store.js) to design/store/<set>/NN.jpg
# at each store's size: Play phone 1080x1920, Play tablet 2560x1600, App Store iPhone 6.9" 1320x2868, iPad 13" 2752x2064, iPhone Duo 2853x2007.
set -euo pipefail
cd "$(dirname "$0")/.."

CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
PORT=8766
SETS="android-phone:1080x1920:6 android-tablet:2560x1600:5 ios-phone:1320x2868:5 ios-tablet:2752x2064:5 ios-duo:2853x2007:5"
WORK="$(mktemp -d)"

[ -x "$CHROME" ] || { echo "Chrome not found; set CHROME to its binary" >&2; exit 1; }
python3 -m http.server "$PORT" --bind 127.0.0.1 >/dev/null 2>&1 &
SERVER=$!
trap 'kill "$SERVER"; rm -rf "$WORK"' EXIT
sleep 1

for entry in $SETS; do
  set_name="${entry%%:*}"
  size="${entry#*:}"; size="${size%%:*}"
  count="${entry##*:}"
  mkdir -p "design/store/$set_name"
  for index in $(seq 0 $((count - 1))); do
    png="$WORK/$set_name-$index.png"
    "$CHROME" --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=1 \
      --window-size="${size/x/,}" --virtual-time-budget=4000 \
      --screenshot="$png" "http://127.0.0.1:$PORT/design/store/store.html?set=$set_name&shot=$index" >/dev/null 2>&1
    sips -s format jpeg -s formatOptions 92 "$png" --out "design/store/$set_name/$(printf '%02d' $((index + 1))).jpg" >/dev/null
  done
  echo "Rendered design/store/$set_name ($count at $size)"
done
