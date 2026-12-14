#!/bin/bash
# Assembles the project site (site/, the logos, the brand font, docs/images and the store screenshots) into one folder, as GitHub Pages serves it.
# Usage: scripts/site.sh [out dir, default _site]          builds it
#        scripts/site.sh --serve [port, default 8000]      builds into a temporary folder and serves it on localhost
set -e
cd "$(dirname "$0")/.."

build() {
  local out="$1"

  rm -rf "$out"
  mkdir -p "$out/logos" "$out/images" "$out/fonts"
  cp -R site/. "$out/"
  cp design/logos/*.svg "$out/logos/"
  cp iosApp/iosApp/Fonts/ArchivoCondensed-ExtraBold.ttf "$out/fonts/"
  cp -R docs/images/. "$out/images/"
  mkdir -p "$out/images/store"
  for set_dir in design/store/*/; do
    mkdir -p "$out/images/store/$(basename "$set_dir")"
    cp "$set_dir"*.jpg "$out/images/store/$(basename "$set_dir")/"
  done
}

if [ "$1" = "--serve" ]; then
  port="${2:-8000}"
  out="$(mktemp -d)/site"

  build "$out"
  echo "Serving the site at http://localhost:$port (Ctrl-C to stop)"
  exec python3 -m http.server "$port" --bind 127.0.0.1 --directory "$out"
fi

build "${1:-_site}"
