#!/usr/bin/env bash
# Captures the README and site screenshots from a running emulator or simulator, one screen at a time.
#   capture.sh android phone|tablet   the device adb talks to (set ANDROID_SERIAL to pick one)
#   capture.sh ios phone|tablet       the booted simulator (set SIMULATOR to a UDID to pick one)
# Sign in to the local test server as "showcase" first (docs/test-server.md "Showcase"), in the default VibeyFin
# theme. For each screen the script says where to go, waits for Enter (s skips, q stops), and writes
# docs/images/screenshots/<platform>-<device>/<nn>-<screen>.webp with a clean status bar.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SCREENS="${ROOT}/scripts/screenshots/screens.tsv"
PLATFORM="${1:-}"
DEVICE="${2:-}"
OUT="${ROOT}/docs/images/screenshots/${PLATFORM}-${DEVICE}"
WORK="$(mktemp -d)"
ADB="${ANDROID_HOME:-${HOME}/Library/Android/sdk}/platform-tools/adb"
SIMULATOR="${SIMULATOR:-booted}"

usage() {
  echo "usage: capture.sh android|ios phone|tablet" >&2
  exit 2
}

android_demo_mode() { # $1 = enter|exit
  "$ADB" shell settings put global sysui_demo_allowed 1
  "$ADB" shell am broadcast -a com.android.systemui.demo -e command "$1" >/dev/null
  [ "$1" = "exit" ] && return 0
  "$ADB" shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941 >/dev/null
  "$ADB" shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null
  "$ADB" shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile hide >/dev/null
  "$ADB" shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null
}

ios_status_bar() { # $1 = override|clear
  if [ "$1" = "clear" ]; then
    xcrun simctl status_bar "$SIMULATOR" clear
  else
    xcrun simctl status_bar "$SIMULATOR" override --time 9:41 --batteryState charged --batteryLevel 100 \
      --wifiBars 3 --cellularMode notSupported
  fi
}

grab() { # $1 = png path
  if [ "$PLATFORM" = "android" ]; then
    "$ADB" exec-out screencap -p > "$1"
  else
    xcrun simctl io "$SIMULATOR" screenshot --type=png "$1" >/dev/null
  fi
}

save() { # $1 = png path, $2 = output name without extension
  if command -v cwebp >/dev/null; then
    cwebp -quiet -q 82 -resize 0 1600 "$1" -o "${OUT}/$2.webp"
  else
    echo "cwebp not found: keeping a PNG (brew install webp)" >&2
    cp "$1" "${OUT}/$2.png"
  fi
}

restore() {
  if [ "$PLATFORM" = "android" ]; then android_demo_mode exit; else ios_status_bar clear; fi
  rm -rf "$WORK"
}

case "$PLATFORM" in android|ios) ;; *) usage ;; esac
case "$DEVICE" in phone|tablet) ;; *) usage ;; esac
if [ "$PLATFORM" = "ios" ] && [ -d /Applications/Xcode.app ]; then
  export DEVELOPER_DIR="${DEVELOPER_DIR:-/Applications/Xcode.app/Contents/Developer}"
fi

mkdir -p "$OUT"
trap restore EXIT
if [ "$PLATFORM" = "android" ]; then android_demo_mode enter; else ios_status_bar override; fi

while IFS=$'\t' read -r name devices instruction; do
  case "$name" in ""|\#*) continue ;; esac
  case ",${devices}," in *",${DEVICE},"*) ;; *) continue ;; esac
  printf '\n%s\n  %s\n  Enter to capture, s to skip, q to stop: ' "$name" "$instruction"
  read -r answer </dev/tty
  case "$answer" in
    q) break ;;
    s) continue ;;
  esac
  grab "${WORK}/${name}.png"
  save "${WORK}/${name}.png" "$name"
  echo "  saved ${OUT#"${ROOT}/"}/${name}"
done < "$SCREENS"
