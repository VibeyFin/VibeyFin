#!/usr/bin/env bash
# Renders the promo SVGs in design/promo/ to the PNGs the README, the site and the social preview use.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="$(mktemp -d)"

# rsvg-convert won't read files outside the SVG's folder, so each logo becomes a sizeless data URI (sharp at any width).
render() { # $1 = promo name, $2 = output width
  local source="${ROOT}/design/promo/$1.svg"
  local inlined="${WORK}/$1.svg"
  cp "$source" "$inlined"
  for logo in $(grep -o '\.\./logos/[a-z-]*\.svg' "$source" | sort -u); do
    sed -i.bak "s#${logo}#data:image/svg+xml;base64,$(sed -E '1s/ width="[0-9.]+" height="[0-9.]+"//' "${ROOT}/design/promo/${logo}" | base64 | tr -d '\n')#g" "$inlined"
  done
  rsvg-convert -w "$2" "$inlined" -o "${ROOT}/docs/images/$1.png"
}

command -v rsvg-convert >/dev/null || { echo "rsvg-convert not found: brew install librsvg" >&2; exit 1; }
trap 'rm -rf "$WORK"' EXIT
render banner 2560
render social-preview 1280
echo "Rendered docs/images/banner.png and docs/images/social-preview.png"
