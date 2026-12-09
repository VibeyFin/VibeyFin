#!/usr/bin/env bash
# Adds the Blender open movies (Creative Commons CC BY 3.0, (c) Blender Foundation | www.blender.org) to the local test server as the
# library "Open Movies", and a user `demo` that sees only that library. Use `demo` for store screenshots and demos: they show titles we
# are free to show, and none of the test fixtures. Opt in: it downloads about 1.5 GB. Idempotent; run start.sh first.
#
#   scripts/test-server/open-movies.sh
#
# Signs in as user demo, password vibeyfin-test (on the Android emulator the server is http://10.0.2.2:8196).
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

OPEN_DIR="${DATA}/media/open-movies"
FFMPEG_IN_CONTAINER="/usr/lib/jellyfin-ffmpeg/ffmpeg"
DEMO_USER="demo"
DEMO_PASS="vibeyfin-test"

# folder | directory listing on download.blender.org | pattern of the 720p file's name | poster second | backdrop second | year | genre | overview
films=(
  "Big Buck Bunny (2008)|https://download.blender.org/peach/bigbuckbunny_movies/|720p|330|200|2008|Animation|A giant rabbit with a heart bigger than himself is bullied by three rodents, and finds a way to answer back."
  "Sintel (2010)|https://download.blender.org/durian/movies/|720|300|600|2010|Animation|A girl searches the world for a baby dragon she once cared for, and finds out how far she is willing to go."
  "Tears of Steel (2012)|https://download.blender.org/demo/movies/ToS/|720|400|180|2012|Science Fiction|A group of warriors and scientists try to save the world from destructive robots in a future Amsterdam."
)

video_in() { find "$1" -maxdepth 1 -type f \( -name '*.mp4' -o -name '*.mov' -o -name '*.mkv' \) | head -1; }

# Reads the directory listing and takes the first video whose name matches the pattern (a plain file before a zip)
find_download() { # listing url, pattern
  local names
  names="$(curl -fsL "$1" | grep -oE 'href="[^"?/][^"]*"' | sed -E 's/^href="//; s/"$//')" || return 1
  { echo "$names" | grep -iE "$2" | grep -iE '\.(mp4|mov|mkv)$' | head -1
    echo "$names" | grep -iE "$2" | grep -iE '\.zip$' | head -1; } | grep -m1 . | sed "s|^|$1|"
}

curl -sf "${JF_URL}/System/Info/Public" >/dev/null || { echo "Jellyfin is not running: run scripts/test-server/start.sh first"; exit 1; }
mkdir -p "$OPEN_DIR"

for film in "${films[@]}"; do
  IFS='|' read -r folder listing pattern poster backdrop year genre overview <<<"$film"
  mkdir -p "${OPEN_DIR}/${folder}"
  [ -n "$(video_in "${OPEN_DIR}/${folder}")" ] && continue
  url="$(find_download "$listing" "$pattern" || true)"
  if [ -z "$url" ]; then
    echo "Skipped ${folder}: no ${pattern} video in ${listing}. The listing has:"
    curl -fsL "$listing" | grep -oE 'href="[^"?/][^"]*"' | sed -E 's/^href="//; s/"$//' | head -40
    continue
  fi
  echo "Downloading ${folder} from ${url}"
  target="${OPEN_DIR}/${folder}/$(basename "$url")"
  if curl -fL --retry 3 -o "${target}.part" "$url"; then
    mv "${target}.part" "$target"
    case "$target" in *.zip) (cd "${OPEN_DIR}/${folder}" && unzip -oq "$(basename "$target")" && rm "$(basename "$target")");; esac
  else
    rm -f "${target}.part"; echo "Skipped ${folder}: the download failed"
  fi
done

# Artwork from frames of each film, and a movie.nfo with the title, year, genre and overview
for film in "${films[@]}"; do
  IFS='|' read -r folder listing pattern poster backdrop year genre overview <<<"$film"
  dir="${OPEN_DIR}/${folder}"
  video="$(video_in "$dir")"
  [ -n "$video" ] || continue
  inside="/media/open-movies/${folder}/$(basename "$video")"
  title="${folder% (*}"
  [ -s "${dir}/poster.jpg" ] || podman exec "$JF_NAME" "$FFMPEG_IN_CONTAINER" -y -loglevel error -ss "$poster" -i "$inside" \
    -frames:v 1 -vf "crop=ih*2/3:ih,scale=600:900" -q:v 2 "/media/open-movies/${folder}/poster.jpg"
  [ -s "${dir}/backdrop.jpg" ] || podman exec "$JF_NAME" "$FFMPEG_IN_CONTAINER" -y -loglevel error -ss "$backdrop" -i "$inside" \
    -frames:v 1 -vf "scale=1920:-2" -q:v 2 "/media/open-movies/${folder}/backdrop.jpg"
  cat >"${dir}/movie.nfo" <<EOF
<movie>
  <title>${title}</title>
  <year>${year}</year>
  <genre>${genre}</genre>
  <plot>${overview} (c) Blender Foundation | www.blender.org, CC BY 3.0.</plot>
</movie>
EOF
done

TOKEN="$(curl -sf -H "$AUTH_HDR" -H 'Content-Type: application/json' -X POST "${JF_URL}/Users/AuthenticateByName" \
  -d "{\"Username\":\"${JF_USER}\",\"Pw\":\"${JF_PASS}\"}" | sed -E 's/.*"AccessToken":"([^"]+)".*/\1/')"
AUTHED=(-H "${AUTH_HDR}, Token=\"${TOKEN}\"")

OPTIONS='{"LibraryOptions":{"EnableTrickplayImageExtraction":false,"ExtractTrickplayImagesDuringLibraryScan":false,"EnableChapterImageExtraction":false,"EnableRealtimeMonitor":false,"LocalMetadataReaderOrder":["Nfo"]}}'
if ! curl -sf "${AUTHED[@]}" "${JF_URL}/Library/VirtualFolders" | grep -q '"Name":"Open Movies"'; then
  curl -sf "${AUTHED[@]}" -H 'Content-Type: application/json' -X POST \
    "${JF_URL}/Library/VirtualFolders?name=Open%20Movies&collectionType=movies&paths=/media/open-movies&refreshLibrary=false" -d "$OPTIONS" >/dev/null
fi
curl -sf "${AUTHED[@]}" -X POST "${JF_URL}/Library/Refresh" >/dev/null || true

# The demo user: sees the Open Movies library only
LIBRARY_ID="$(curl -sf "${AUTHED[@]}" "${JF_URL}/Library/VirtualFolders" | python3 -I -c "
import sys, json
print(next(f['ItemId'] for f in json.load(sys.stdin) if f['Name'] == 'Open Movies'))")"
DEMO_ID="$(curl -sf "${AUTHED[@]}" "${JF_URL}/Users" | python3 -I -c "
import sys, json
print(next((u['Id'] for u in json.load(sys.stdin) if u['Name'] == '${DEMO_USER}'), ''))")"
if [ -z "$DEMO_ID" ]; then
  DEMO_ID="$(curl -sf "${AUTHED[@]}" -H 'Content-Type: application/json' -X POST "${JF_URL}/Users/New" \
    -d "{\"Name\":\"${DEMO_USER}\",\"Password\":\"${DEMO_PASS}\"}" | python3 -I -c "
import sys, json
print(json.load(sys.stdin)['Id'])")"
fi
curl -sf "${AUTHED[@]}" "${JF_URL}/Users/${DEMO_ID}" | python3 -I -c "
import sys, json
policy = json.load(sys.stdin)['Policy']
policy['EnableAllFolders'] = False
policy['EnabledFolders'] = ['${LIBRARY_ID}']
print(json.dumps(policy))" | curl -sf "${AUTHED[@]}" -H 'Content-Type: application/json' -X POST "${JF_URL}/Users/${DEMO_ID}/Policy" -d @- >/dev/null

curl -sf "${AUTHED[@]}" "${JF_URL}/System/Configuration" | python3 -I -c "
import sys, json
config = json.load(sys.stdin)
config['ServerName'] = 'VibeyFin Demo'
print(json.dumps(config))" | curl -sf "${AUTHED[@]}" -H 'Content-Type: application/json' -X POST "${JF_URL}/System/Configuration" -d @- >/dev/null

echo "Open Movies ready: sign in as ${DEMO_USER} / ${DEMO_PASS} at ${JF_URL} (emulator: http://10.0.2.2:${JF_PORT})"
echo "Films: Blender Foundation, CC BY 3.0, www.blender.org"
