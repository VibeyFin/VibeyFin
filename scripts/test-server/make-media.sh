#!/usr/bin/env bash
# Generates test media with the ffmpeg inside the Jellyfin image (nothing needed on the host).
#   shows/Test Show/Season 01/Test Show S01E01.mkv   3 min, chapters Intro 0:10-0:40, Credits 2:30-end
#   shows/Test Show/Season 01/Test Show S01E02.mkv   second episode, same chapters
#   shows/Test Show/Season 01/Test Show S01E03.mkv   third and fourth: with "After 2 episodes" the still-watching
#   shows/Test Show/Season 01/Test Show S01E04.mkv   prompt appears in the third, because a fourth follows it
#   movies/HDR Sample (2026)/HDR Sample (2026).mkv   20 s HEVC HDR10 (10-bit, bt2020 / smpte2084)
#   movies/Long Scrub (2026)/Long Scrub (2026).mkv   25 min of 640x360 H.264 at 12 fps: 150 trickplay thumbnails, so two tiles
#     (100 and 50), to check that scrub-preview tiles are prefetched in order and kept with a download
#   movies/Neon Night (2026), Quiet Harbor (2025), Old Classic (1999)   5 s clips with a movie.nfo each, for the Home
#     category buttons: genres Drama, Thriller and Science Fiction, and release years 2026 to 1999 for "New".
#     Jellyfin reads the .nfo as local metadata (no online lookup).
#   movies/Filler 01 (2003) ... Filler 24 (2026)   copies of one clip, genres in turn, to fill a category page
#   movies/Kid Friendly (G), Grown Up Only (R), Tagged For Adults (G, tag no-kids) (2026)   rated clips for the kids user
#   movies/Critics Pick (2001)   PG, critic rating 92, rating 8.4, studio Neon, tag festival: for the Library filters
#   failures/<Name> (2026)/<Name> (2026).mkv         20 s clips with one thing a player may refuse: Plain Clip (the
#                                                    baseline), DTS Audio, MKV VP9 Opus, AV1 AC3, Text Subtitles, Image
#                                                    Subtitles, Languages (English and German audio, three text subtitles),
#                                                    TrueHD HEVC (10-bit HEVC, TrueHD 5.1), ASS Subtitles (styled ASS track),
#                                                    Plain MP4 (H.264 and AAC in MP4, a direct play on a Cast receiver)
#   failures/MPEG2 TS (2026)/MPEG2 TS (2026).ts, failures/AVI DivX (2026)/AVI DivX (2026).avi
#                                                    20 s clips in containers a player may not open: MPEG-2 video in TS,
#                                                    MPEG-4 part 2 (DivX) in AVI
#   failures/UHD Load (2026)/UHD Load (2026).mkv     10 minutes of 3840x2160 HEVC 10-bit HDR10: large and slow to make
#   failures/DV Profile 8 (2026)/                    not generated (ffmpeg cannot encode Dolby Vision): a licensed
#                                                    sample goes in there by hand (docs/test-server.md)
#   failures/Truncated (2026)/Truncated (2026).mp4   an MP4 cut in half: no moov atom, nothing can be read from it
#   Page fixtures (3 s, 320x180 clips, small artwork, .nfo with lockdata): shows/Saga Show (Specials, Season 1 with
#     8 episodes, Season 2; backdrop and logo), shows/Solo Season (one season, poster only), movies/Starlit Crown
#     (2026) and II (2027) (artwork, cast, genres), movies/Bare Item (2026) (no artwork). User data: seed-userdata.sh
#   shows/Growing Show/Season 01/Growing Show S01E01.mkv   3 s clip, the series that gains an episode (notifications)
# Flags (each does only that, then exits; the server must be running):
#   --add-episode      adds Growing Show S01E02 (titled by its file name) and asks the server to scan the library
#   --remove-episode   removes it again and scans, so the episode can be added anew
#   Download fixtures: movies/Big Download (2026) (about 280 MB, 60 s of noise: long enough to pause, kill and resume a
#     download), movies/Download Subs (2026) (artwork, cast, and two external .srt files next to the clip),
#     movies/Download Languages (2026) (English and German audio, English, German and forced English .srt files)
#   movies/Delete Subtitles (2026): two external .srt files that deleting a subtitle removes; each run puts them back
#   showcase/films/<Title> (<Year>), showcase/series/Caminandes   Blender open movies with CC BY artwork from Wikimedia
#     Commons, for screenshots (needs network once). Sintel is 60 s with an Intro chapter; only the "showcase" user sees them
set -euo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"

MEDIA="${DATA}/media"
EP_DIR="${MEDIA}/shows/Test Show/Season 01"
HDR_DIR="${MEDIA}/movies/HDR Sample (2026)"
mkdir -p "$EP_DIR" "$HDR_DIR" "${DATA}/work"

ff() {
  podman run --rm -v "${DATA}:/data" --entrypoint /usr/lib/jellyfin-ffmpeg/ffmpeg "$JF_IMAGE" -hide_banner -loglevel error -y "$@"
}

# --add-episode / --remove-episode: Growing Show S01E02 appears or goes, then the server scans (docs/test-server.md).
scan_library() {
  local token
  token=$(curl -sf -H "$AUTH_HDR" -H 'Content-Type: application/json' -X POST "${JF_URL}/Users/AuthenticateByName" \
    -d "{\"Username\":\"${JF_USER}\",\"Pw\":\"${JF_PASS}\"}" | sed -E 's/.*"AccessToken":"([^"]+)".*/\1/')
  curl -sf -X POST -H "${AUTH_HDR}, Token=\"${token}\"" "${JF_URL}/Library/Refresh"
  echo "Library scan started on ${JF_URL}"
}
GROWING_E02="${MEDIA}/shows/Growing Show/Season 01/Growing Show S01E02"
case "${1:-}" in
  --add-episode)
    [ -f "${MEDIA}/shows/Growing Show/Season 01/Growing Show S01E01.mkv" ] || { echo "Run make-media.sh without flags first" >&2; exit 1; }
    # No .nfo: the server picks the new file up before a scan reads one, so its title is the file name.
    cp "${MEDIA}/shows/Growing Show/Season 01/Growing Show S01E01.mkv" "${GROWING_E02}.mkv"
    scan_library
    exit 0 ;;
  --remove-episode)
    rm -f "${GROWING_E02}.mkv" "${GROWING_E02}.nfo"
    scan_library
    exit 0 ;;
  "") ;;
  *) echo "Unknown flag: $1 (use --add-episode or --remove-episode)" >&2; exit 2 ;;
esac

# Chapter metadata, in milliseconds.
cat > "${DATA}/work/chapters.txt" <<'META'
;FFMETADATA1
[CHAPTER]
TIMEBASE=1/1000
START=0
END=10000
title=Scene 1
[CHAPTER]
TIMEBASE=1/1000
START=10000
END=40000
title=Intro
[CHAPTER]
TIMEBASE=1/1000
START=40000
END=150000
title=Episode
[CHAPTER]
TIMEBASE=1/1000
START=150000
END=180000
title=Credits
META

episode() { # $1 = output file name, $2 = test pattern
  [ -f "${EP_DIR}/$1" ] && return 0
  ff -f lavfi -i "${2}=size=640x360:rate=24:duration=180" \
     -f lavfi -i "sine=frequency=440:duration=180" \
     -i /data/work/chapters.txt -map_metadata 2 -map_chapters 2 -map 0:v -map 1:a \
     -c:v libx264 -preset veryfast -pix_fmt yuv420p -g 48 -c:a aac -b:a 64k -shortest \
     "/data/media/shows/Test Show/Season 01/$1"
}
episode "Test Show S01E01.mkv" testsrc2
episode "Test Show S01E02.mkv" smptebars
episode "Test Show S01E03.mkv" rgbtestsrc
episode "Test Show S01E04.mkv" smptehdbars

if [ ! -f "${HDR_DIR}/HDR Sample (2026).mkv" ]; then
  ff -f lavfi -i "testsrc2=size=1280x720:rate=24:duration=20,format=yuv420p10le,setparams=color_primaries=bt2020:color_trc=smpte2084:colorspace=bt2020nc:range=tv" \
     -f lavfi -i "sine=frequency=330:duration=20" \
     -c:v libx265 -preset veryfast -pix_fmt yuv420p10le \
     -x265-params "hdr10=1:repeat-headers=1:master-display=G(13250,34500)B(7500,3000)R(34000,16000)WP(15635,16450)L(10000000,1):max-cll=1000,400" \
     -tag:v hvc1 -c:a aac -b:a 64k -shortest \
     "/data/media/movies/HDR Sample (2026)/HDR Sample (2026).mkv"
fi
# Trickplay across several tiles: 25 minutes at one thumbnail per 10 s is 150 thumbnails, more than one 10x10 tile holds.
LONG_DIR="${MEDIA}/movies/Long Scrub (2026)"
mkdir -p "$LONG_DIR"
if [ ! -f "${LONG_DIR}/Long Scrub (2026).mkv" ]; then
  ff -f lavfi -i "testsrc2=size=640x360:rate=12:duration=1500" -f lavfi -i "sine=frequency=360:duration=1500" \
     -c:v libx264 -preset veryfast -crf 32 -pix_fmt yuv420p -g 48 -c:a aac -b:a 48k -shortest \
     "/data/media/movies/Long Scrub (2026)/Long Scrub (2026).mkv"
fi
# Home category buttons (docs/test-server.md "Fixtures"): small clips with studio and genre set through an .nfo.
nfo_movie() { # $1 = folder name, $2 = title, $3 = year, $4 = studio, $5.. = genres
  local name="$1" title="$2" year="$3" studio="$4"; shift 4
  local dir="${MEDIA}/movies/${name}"
  mkdir -p "$dir"
  if [ ! -f "${dir}/${name}.mkv" ]; then
    ff -f lavfi -i "testsrc2=size=640x360:rate=24:duration=5" -f lavfi -i "sine=frequency=520:duration=5" \
       -c:v libx264 -preset veryfast -pix_fmt yuv420p -c:a aac -b:a 64k -shortest "/data/media/movies/${name}/${name}.mkv"
  fi
  {
    echo "<movie><title>${title}</title><year>${year}</year><studio>${studio}</studio>"
    for genre in "$@"; do echo "<genre>${genre}</genre>"; done
    echo "</movie>"
  } > "${dir}/movie.nfo"
}
nfo_movie "Neon Night (2026)" "Neon Night" 2026 "A24" "Drama" "Thriller"
nfo_movie "Quiet Harbor (2025)" "Quiet Harbor" 2025 "Neon" "Drama"
nfo_movie "Old Classic (1999)" "Old Classic" 1999 "Neon" "Science Fiction"
touch -t "$(date -v-60d +%Y%m%d%H%M 2>/dev/null || date -d '60 days ago' +%Y%m%d%H%M)" "${MEDIA}/movies/Old Classic (1999)/Old Classic (1999).mkv"
cat > "${MEDIA}/shows/Test Show/tvshow.nfo" <<'NFO'
<tvshow><title>Test Show</title><studio>A24</studio><genre>Drama</genre></tvshow>
NFO
# Filler: 24 more movies (one clip copied, so cheap), 2003 to 2026, genres Drama, Thriller, Action and Comedy in turn.
# Enough for a category page to scroll, to jump between years, and for the genre sheet's counts to differ.
genres=(Drama Thriller Action Comedy)
for n in $(seq 1 24); do
  year=$((2002 + n)); genre="${genres[$(((n - 1) % 4))]}"; name="Filler $(printf '%02d' "$n") ($year)"
  dir="${MEDIA}/movies/${name}"
  mkdir -p "$dir"
  [ -f "${dir}/${name}.mkv" ] || cp "${MEDIA}/movies/Quiet Harbor (2025)/Quiet Harbor (2025).mkv" "${dir}/${name}.mkv"
  echo "<movie><title>Filler $(printf '%02d' "$n")</title><year>${year}</year><genre>${genre}</genre></movie>" > "${dir}/movie.nfo"
done
# A title long enough to wrap onto two lines in a poster tile, to check a row keeps one height as it scrolls.
nfo_movie "The Extraordinarily Long Title Of A Film (2026)" "The Extraordinarily Long Title Of A Film That Keeps Going" 2026 "A24" "Drama"
# Rated fixtures for the kids user (seed-userdata.sh): a G movie, an R movie, and a G movie with the tag "no-kids".
# The kids user is capped at PG and blocks that tag, so it sees only Kid Friendly. Same clip copied, so cheap.
rated_movie() { # $1 = folder name, $2 = title, $3 = year, $4 = rating, $5 = extra nfo (optional)
  local name="$1" dir="${MEDIA}/movies/$1"
  mkdir -p "$dir"
  [ -f "${dir}/${name}.mkv" ] || cp "${MEDIA}/movies/Quiet Harbor (2025)/Quiet Harbor (2025).mkv" "${dir}/${name}.mkv"
  echo "<movie><title>$2</title><lockdata>true</lockdata><year>$3</year><mpaa>$4</mpaa>${5:-}</movie>" > "${dir}/movie.nfo"
}
rated_movie "Kid Friendly (2026)" "Kid Friendly" 2026 "G"
rated_movie "Grown Up Only (2026)" "Grown Up Only" 2026 "R"
rated_movie "Tagged For Adults (2026)" "Tagged For Adults" 2026 "G" "<tag>no-kids</tag>"
# Library filters (issue #23): a critic and community rating, a studio, a tag and two genres, so rating, studio, tag and
# "all genres" filters each have something to find that the other fixtures don't.
rated_movie "Critics Pick (2001)" "Critics Pick" 2001 "PG" "<criticrating>92</criticrating><rating>8.4</rating><studio>Neon</studio><tag>festival</tag><genre>Drama</genre><genre>Comedy</genre>"
# Failure fixtures: 20 s clips, no chapters (so no segments), in the Failures library (no trickplay).
failure() { # $1 = title, $2 = extension, rest = ffmpeg arguments after the two generated inputs
  local title="$1" ext="$2" out
  shift 2
  out="failures/${title} (2026)/${title} (2026).${ext}"
  [ -f "${MEDIA}/${out}" ] && return 0
  mkdir -p "$(dirname "${MEDIA}/${out}")"
  ff -f lavfi -i "testsrc2=size=640x360:rate=24:duration=20" \
     -f lavfi -i "sine=frequency=440:duration=20" "$@" -t 20 "/data/media/${out}"
}
H264=(-c:v libx264 -preset veryfast -pix_fmt yuv420p)

# Two text subtitle tracks, and one image (PGS) track: ffmpeg cannot encode PGS, so a .sup with a
# single white bar from 1 s to 15 s is written by hand (segments: PCS, WDS, PDS, ODS, END).
printf '1\n00:00:01,000 --> 00:00:15,000\nEnglish subtitle\n' > "${DATA}/work/english.srt"
printf '1\n00:00:01,000 --> 00:00:15,000\nDeutscher Untertitel\n' > "${DATA}/work/german.srt"
python3 -I - "${DATA}/work/image.sup" <<'SUP'
import struct, sys

def segment(ms, kind, payload):
    return b"PG" + struct.pack(">IIBH", ms * 90, 0, kind, len(payload)) + payload

W, H, X, Y = 60, 16, 290, 300
rle = (b"\x00" + bytes([0x80 | W, 1]) + b"\x00\x00") * H  # W pixels of colour 1, then end of line
out = b""
for ms, shown in ((1000, True), (15000, False)):
    out += segment(ms, 0x16, struct.pack(">HHBHBBBB", 640, 360, 0x10, 1 if shown else 2, 0x80, 0, 0, 1 if shown else 0)
                   + (struct.pack(">HBBHH", 0, 0, 0, X, Y) if shown else b""))
    if shown:
        out += segment(ms, 0x17, struct.pack(">BBHHHH", 1, 0, X, Y, W, H))
        out += segment(ms, 0x14, struct.pack(">BB", 0, 0) + bytes([0, 16, 128, 128, 0]) + bytes([1, 235, 128, 128, 255]))
        out += segment(ms, 0x15, struct.pack(">HBB", 0, 0, 0xC0) + struct.pack(">I", len(rle) + 4)[1:]
                       + struct.pack(">HH", W, H) + rle)
    out += segment(ms, 0x80, b"")
open(sys.argv[1], "wb").write(out)
SUP

failure "Plain Clip" mkv "${H264[@]}" -c:a aac -b:a 64k
# What every Cast receiver plays as it is: H.264 and AAC in MP4, the moov atom first so it starts without a seek.
failure "Plain MP4" mp4 "${H264[@]}" -profile:v high -level:v 4.1 -c:a aac -b:a 64k -movflags +faststart
failure "DTS Audio" mkv "${H264[@]}" -c:a dts -strict -2
failure "MKV VP9 Opus" mkv -c:v libvpx-vp9 -deadline realtime -cpu-used 8 -c:a libopus
failure "AV1 AC3" mkv -c:v libsvtav1 -preset 12 -pix_fmt yuv420p10le -c:a ac3 -b:a 192k
failure "Text Subtitles" mkv -i /data/work/english.srt -i /data/work/german.srt \
  -map 0:v -map 1:a -map 2 -map 3 "${H264[@]}" -c:a aac -b:a 64k -c:s srt \
  -metadata:s:s:0 language=eng -metadata:s:s:1 language=deu
# Text subtitle codecs the server has no subtitle profile for: mov_text (the MP4 text track) and WebVTT inside a Matroska file.
failure "MovText Subtitles" mp4 -i /data/work/english.srt -map 0:v -map 1:a -map 2 "${H264[@]}" -c:a aac -b:a 64k -c:s mov_text \
  -metadata:s:s:0 language=eng
failure "WebVTT Subtitles" mkv -i /data/work/english.srt -map 0:v -map 1:a -map 2 "${H264[@]}" -c:a aac -b:a 64k -c:s webvtt \
  -metadata:s:s:0 language=eng
failure "Image Subtitles" mkv -i /data/work/image.sup \
  -map 0:v -map 1:a -map 2 "${H264[@]}" -c:a aac -b:a 64k -c:s copy
# Languages: two audio tracks told apart by pitch (English 440 Hz, the default; German 880 Hz) and three text
# subtitles (English, German, and a forced English one), for the preferred audio and subtitle language settings.
printf '1\n00:00:01,000 --> 00:00:15,000\nForced English subtitle\n' > "${DATA}/work/forced.srt"
failure "Languages" mkv -f lavfi -i "sine=frequency=880:duration=20" \
  -i /data/work/english.srt -i /data/work/german.srt -i /data/work/forced.srt \
  -map 0:v -map 1:a -map 2:a -map 3 -map 4 -map 5 "${H264[@]}" -c:a aac -b:a 64k -c:s srt \
  -metadata:s:a:0 language=eng -metadata:s:a:0 title=English -metadata:s:a:1 language=ger -metadata:s:a:1 title=Deutsch \
  -disposition:a:0 default -disposition:a:1 0 \
  -metadata:s:s:0 language=eng -metadata:s:s:1 language=ger -metadata:s:s:2 language=eng -metadata:s:s:2 title=Forced \
  -disposition:s:0 0 -disposition:s:1 0 -disposition:s:2 forced
# TrueHD: six channels (the mono tone upmixed to 5.1), or stereo when the encoder refuses six. TrueHD needs -strict -2.
HEVC10=(-c:v libx265 -preset veryfast -pix_fmt yuv420p10le)
TRUEHD_OUT="${MEDIA}/failures/TrueHD HEVC (2026)/TrueHD HEVC (2026).mkv"
if [ ! -f "$TRUEHD_OUT" ]; then
  failure "TrueHD HEVC" mkv "${HEVC10[@]}" -af "aformat=channel_layouts=5.1" -c:a truehd -strict -2 -ar 48000 ||
    { rm -f "$TRUEHD_OUT"; failure "TrueHD HEVC" mkv "${HEVC10[@]}" -c:a truehd -strict -2 -ar 48000 -ac 2; }
fi
# Old containers and codecs: MPEG-2 video with MP2 audio in an MPEG transport stream, and MPEG-4 part 2 (DivX tag)
# with MP3 audio in AVI.
failure "MPEG2 TS" ts -c:v mpeg2video -pix_fmt yuv420p -b:v 2M -c:a mp2 -b:a 128k
failure "AVI DivX" avi -c:v mpeg4 -vtag DIVX -pix_fmt yuv420p -b:v 2M -c:a libmp3lame -b:a 128k
# ASS subtitles: one styled ASS track (bold, coloured, positioned), one line after another. Written by hand, like the .sup.
cat > "${DATA}/work/styled.ass" <<'ASS'
[Script Info]
ScriptType: v4.00+
PlayResX: 640
PlayResY: 360

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: Plain,Arial,24,&H00FFFFFF,&H000000FF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2,1,2,20,20,20,1
Style: Bold,Arial,28,&H00FFFFFF,&H000000FF,&H00000000,&H80000000,-1,0,0,0,100,100,0,0,1,2,1,2,20,20,20,1
Style: Colour,Arial,28,&H0000FFFF,&H000000FF,&H00000000,&H80000000,0,0,0,0,100,100,0,0,1,2,1,2,20,20,20,1

[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
Dialogue: 0,0:00:01.00,0:00:07.00,Bold,,0,0,0,,Bold line
Dialogue: 0,0:00:07.00,0:00:13.00,Colour,,0,0,0,,Coloured line
Dialogue: 0,0:00:13.00,0:00:19.00,Plain,,0,0,0,,{\an7\pos(40,40)}Positioned line
ASS
failure "ASS Subtitles" mkv -i /data/work/styled.ass -map 0:v -map 1:a -map 2 "${H264[@]}" -c:a aac -b:a 64k \
  -c:s ass -metadata:s:s:0 language=eng
# UHD Load: 10 minutes of 4K HDR10 for the battery and thermal test. Large and slow to make (a CPU-bound 4K encode), so it
# is made once. The HDR10 flags are the HDR Sample's; testsrc2 at 24 fps, the fastest preset, a modest CRF.
UHD_OUT="${MEDIA}/failures/UHD Load (2026)/UHD Load (2026).mkv"
if [ ! -f "$UHD_OUT" ]; then
  mkdir -p "$(dirname "$UHD_OUT")"
  ff -f lavfi -i "testsrc2=size=3840x2160:rate=24:duration=600,format=yuv420p10le,setparams=color_primaries=bt2020:color_trc=smpte2084:colorspace=bt2020nc:range=tv" \
     -f lavfi -i "sine=frequency=330:duration=600" \
     -c:v libx265 -preset ultrafast -crf 30 -pix_fmt yuv420p10le \
     -x265-params "hdr10=1:repeat-headers=1:master-display=G(13250,34500)B(7500,3000)R(34000,16000)WP(15635,16450)L(10000000,1):max-cll=1000,400" \
     -tag:v hvc1 -c:a aac -b:a 64k -shortest "/data/media/failures/UHD Load (2026)/UHD Load (2026).mkv"
fi

# An MP4 written normally (moov atom at the end) and cut in half: nothing can be read from it.
TRUNCATED="${MEDIA}/failures/Truncated (2026)/Truncated (2026).mp4"
if [ ! -f "$TRUNCATED" ]; then
  mkdir -p "$(dirname "$TRUNCATED")"
  ff -f lavfi -i "testsrc2=size=640x360:rate=24:duration=20" -f lavfi -i "sine=frequency=440:duration=20" \
     "${H264[@]}" -c:a aac -b:a 64k -shortest /data/work/truncated.mp4
  head -c "$(( $(wc -c < "${DATA}/work/truncated.mp4") / 2 ))" "${DATA}/work/truncated.mp4" > "$TRUNCATED"
fi

# ---- Page fixtures (docs/test-server.md "Page fixtures"): series, artwork, people, collection ----
# Tiny clips (3 s, 320x180, one clip copied many times), small artwork, metadata in .nfo files.
MINI="${DATA}/work/mini.mkv"
if [ ! -f "$MINI" ]; then
  ff -f lavfi -i "testsrc2=size=320x180:rate=12:duration=3" -f lavfi -i "sine=frequency=600:duration=3" \
     "${H264[@]}" -c:a aac -b:a 32k -shortest /data/work/mini.mkv
fi
clip() { mkdir -p "$(dirname "$1")"; [ -f "$1" ] || cp "$MINI" "$1"; }
# image <out relative to media> <lavfi source>: one JPEG frame. Skipped when it exists.
image() {
  [ -f "${MEDIA}/$1" ] && return 0
  mkdir -p "$(dirname "${MEDIA}/$1")"
  ff -f lavfi -i "$2" -frames:v 1 -update 1 -q:v 6 "/data/media/$1"
}
# logo <out relative to media>: transparent PNG with white bars (a stand-in wordmark).
logo() {
  [ -f "${MEDIA}/$1" ] && return 0
  mkdir -p "$(dirname "${MEDIA}/$1")"
  ff -f lavfi -i "color=c=black@0.0:s=600x200,format=rgba,drawbox=x=20:y=40:w=560:h=40:color=white@1:t=fill,drawbox=x=120:y=110:w=360:h=40:color=white@1:t=fill" \
     -frames:v 1 -update 1 "/data/media/$1"
}
artwork() { # $1 = folder relative to media, $2 = seed pattern (poster, backdrop, logo)
  image "$1/poster.jpg" "${2}=size=400x600:rate=1"
  image "$1/backdrop.jpg" "${2}=size=1280x720:rate=1"
  logo "$1/logo.png"
}

# Saga Show: Specials (season 0, 2 episodes), Season 1 (8 episodes, so a phone list scrolls), Season 2 (3 episodes).
# Poster, backdrop and logo (qualifies for the Home hero). Season 1 poster too. Episodes 1, 2, 5 of season 1 have a
# still; 1, 2, 4 have a synopsis; the others have neither.
SAGA="${MEDIA}/shows/Saga Show"
mkdir -p "$SAGA"
artwork "shows/Saga Show" testsrc2
image "shows/Saga Show/season01-poster.jpg" "smptebars=size=400x600:rate=1"
cat > "${SAGA}/tvshow.nfo" <<'NFO'
<tvshow><title>Saga Show</title><lockdata>true</lockdata><year>2024</year><studio>Neon</studio><genre>Drama</genre><genre>Science Fiction</genre>
<plot>A long-running saga with specials and two seasons, to exercise the series page, season picker and episode list.</plot>
<actor><name>Ada Vance</name><role>Captain Mira</role><type>Actor</type></actor>
<actor><name>Ben Okoro</name><role>Dr. Hale</role><type>Actor</type></actor></tvshow>
NFO
episode_nfo() { # $1 = file base (no extension), $2 = title, $3 = season, $4 = episode, $5 = plot (may be empty)
  local plot=""
  [ -n "$5" ] && plot="<plot>$5</plot>"
  echo "<episodedetails><title>$2</title><lockdata>true</lockdata><season>$3</season><episode>$4</episode>${plot}</episodedetails>" > "${1}.nfo"
}
for n in 1 2; do
  clip "${SAGA}/Season 00/Saga Show S00E0${n}.mkv"
  episode_nfo "${SAGA}/Season 00/Saga Show S00E0${n}" "Special ${n}" 0 "$n" "Behind the scenes, part ${n}."
done
for n in 1 2 3 4 5 6 7 8; do
  base="${SAGA}/Season 01/Saga Show S01E0${n}"
  clip "${base}.mkv"
  case "$n" in
    1|2|4) episode_nfo "$base" "Chapter ${n}" 1 "$n" "Synopsis of chapter ${n}: the crew faces a new problem and a longer sentence follows so the text can wrap on a phone." ;;
    *) episode_nfo "$base" "Chapter ${n}" 1 "$n" "" ;;
  esac
  case "$n" in 1|2|5) image "shows/Saga Show/Season 01/Saga Show S01E0${n}-thumb.jpg" "testsrc2=size=640x360:rate=1" ;; esac
done
for n in 1 2 3; do
  base="${SAGA}/Season 02/Saga Show S02E0${n}"
  clip "${base}.mkv"
  episode_nfo "$base" "Return ${n}" 2 "$n" "Season two, episode ${n}."
done

# Solo Season: a series with a single season of two episodes, poster only (no backdrop, no logo).
SOLO="${MEDIA}/shows/Solo Season"
mkdir -p "$SOLO"
echo "<tvshow><title>Solo Season</title><lockdata>true</lockdata><year>2025</year><genre>Comedy</genre><plot>One season only.</plot></tvshow>" > "${SOLO}/tvshow.nfo"
image "shows/Solo Season/poster.jpg" "rgbtestsrc=size=400x600:rate=1"
for n in 1 2; do
  clip "${SOLO}/Season 01/Solo Season S01E0${n}.mkv"
  episode_nfo "${SOLO}/Season 01/Solo Season S01E0${n}" "Only ${n}" 1 "$n" ""
done

# Starlit Crown (2026) and Starlit Crown II (2027): poster, backdrop, logo, cast, director, genres, plot.
# Both go into the "Crown Collection" box set (made by seed-userdata.sh through the API).
crown() { # $1 = folder name, $2 = title, $3 = year, $4 = pattern
  local dir="${MEDIA}/movies/$1"
  clip "${dir}/$1.mkv"
  artwork "movies/$1" "$4"
  cat > "${dir}/movie.nfo" <<NFO
<movie><title>$2</title><lockdata>true</lockdata><year>$3</year><studio>A24</studio><genre>Drama</genre><genre>Science Fiction</genre><genre>Thriller</genre>
<tagline>Every crown has a cost.</tagline><plot>A rich test movie with a plot, a tagline, a director and a cast, for the movie detail page.</plot>
<mpaa>PG-13</mpaa><rating>7.8</rating><director>Cleo Marsh</director>
<actor><name>Ada Vance</name><role>Queen Ilsa</role><type>Actor</type><order>0</order></actor>
<actor><name>Ben Okoro</name><role>Marshal Teo</role><type>Actor</type><order>1</order></actor>
<actor><name>Dara Quinn</name><role>The Envoy</role><type>Actor</type><order>2</order></actor>
<actor><name>Eli Park</name><role>Page</role><type>Actor</type><order>3</order></actor></movie>
NFO
}
crown "Starlit Crown (2026)" "Starlit Crown" 2026 smptehdbars
crown "Starlit Crown II (2027)" "Starlit Crown II" 2027 rgbtestsrc

# Bare Item: a movie with no artwork of any kind (no poster, backdrop or logo), no cast.
BARE="${MEDIA}/movies/Bare Item (2026)"
clip "${BARE}/Bare Item (2026).mkv"
echo "<movie><title>Bare Item</title><lockdata>true</lockdata><year>2026</year></movie>" > "${BARE}/movie.nfo"

# Growing Show: one episode now; --add-episode adds the second later, as a new title for the notifications.
GROWING="${MEDIA}/shows/Growing Show"
mkdir -p "$GROWING"
echo "<tvshow><title>Growing Show</title><lockdata>true</lockdata><year>2026</year><genre>Drama</genre><plot>A show that gains an episode.</plot></tvshow>" > "${GROWING}/tvshow.nfo"
clip "${GROWING}/Season 01/Growing Show S01E01.mkv"
episode_nfo "${GROWING}/Season 01/Growing Show S01E01" "First Arrival" 1 1 ""

# ---- Download fixtures (docs/test-server.md "Download fixtures") ----
# Big Download: 60 s of random noise in 640x360 H.264 at a very high quality, about 280 MB, so that a download takes
# long enough on the emulator to pause it, kill the app and resume. Slow the emulator's network to stretch it further.
BIG="${MEDIA}/movies/Big Download (2026)"
mkdir -p "$BIG"
if [ ! -f "${BIG}/Big Download (2026).mkv" ]; then
  ff -f lavfi -i "color=c=gray:s=640x360:r=24:d=60,geq=lum='random(1)*255':cb=128:cr=128" \
     -f lavfi -i "sine=frequency=700:duration=60" \
     -c:v libx264 -preset veryfast -pix_fmt yuv420p -crf 6 -c:a aac -b:a 64k -shortest \
     "/data/media/movies/Big Download (2026)/Big Download (2026).mkv"
fi
echo "<movie><title>Big Download</title><lockdata>true</lockdata><year>2026</year></movie>" > "${BIG}/movie.nfo"

# Download Subs: a small clip with artwork and cast and two external subtitle files (English and German). External
# subtitles are separate downloads from the video, so this is what checks that they come along.
SUBS="${MEDIA}/movies/Download Subs (2026)"
clip "${SUBS}/Download Subs (2026).mkv"
artwork "movies/Download Subs (2026)" testsrc2
printf '1\n00:00:00,500 --> 00:00:02,500\nEnglish subtitle\n' > "${SUBS}/Download Subs (2026).en.srt"
printf '1\n00:00:00,500 --> 00:00:02,500\nDeutscher Untertitel\n' > "${SUBS}/Download Subs (2026).de.srt"
cat > "${SUBS}/movie.nfo" <<'NFO'
<movie><title>Download Subs</title><lockdata>true</lockdata><year>2026</year><genre>Drama</genre>
<plot>A short movie with artwork, cast and two external subtitle files, to check what a download keeps.</plot>
<actor><name>Ada Vance</name><role>Narrator</role><type>Actor</type><order>0</order></actor></movie>
NFO

# Delete Subtitles: two external subtitle files (English and French) to delete from the app. Deleting one removes the file
# from this folder for good, so each run writes both again; scan the library afterwards to list them.
DELSUBS="${MEDIA}/movies/Delete Subtitles (2026)"
clip "${DELSUBS}/Delete Subtitles (2026).mkv"
printf '1\n00:00:00,500 --> 00:00:02,500\nEnglish subtitle\n' > "${DELSUBS}/Delete Subtitles (2026).en.srt"
printf '1\n00:00:00,500 --> 00:00:02,500\nSous-titre fran\xc3\xa7ais\n' > "${DELSUBS}/Delete Subtitles (2026).fr.srt"
echo "<movie><title>Delete Subtitles</title><lockdata>true</lockdata><year>2026</year></movie>" > "${DELSUBS}/movie.nfo"

# Download Languages: English and German audio told apart by pitch (English 440 Hz, the default; German 880 Hz) and three
# external subtitle files (English, German, and a forced English one). Only subtitle files come along with a download, so
# this is what checks that a download plays offline with the tracks the preferred languages pick.
LANGS="${MEDIA}/movies/Download Languages (2026)"
mkdir -p "$LANGS"
if [ ! -f "${LANGS}/Download Languages (2026).mkv" ]; then
  ff -f lavfi -i "testsrc2=size=320x180:rate=24:duration=10" -f lavfi -i "sine=frequency=440:duration=10" \
     -f lavfi -i "sine=frequency=880:duration=10" -map 0:v -map 1:a -map 2:a "${H264[@]}" -c:a aac -b:a 64k \
     -metadata:s:a:0 language=eng -metadata:s:a:0 title=English -metadata:s:a:1 language=ger -metadata:s:a:1 title=Deutsch \
     -disposition:a:0 default -disposition:a:1 0 -t 10 "/data/media/movies/Download Languages (2026)/Download Languages (2026).mkv"
fi
printf '1\n00:00:00,500 --> 00:00:09,500\nEnglish subtitle\n' > "${LANGS}/Download Languages (2026).en.srt"
printf '1\n00:00:00,500 --> 00:00:09,500\nDeutscher Untertitel\n' > "${LANGS}/Download Languages (2026).de.srt"
printf '1\n00:00:00,500 --> 00:00:09,500\nForced English subtitle\n' > "${LANGS}/Download Languages (2026).en.forced.srt"
echo "<movie><title>Download Languages</title><lockdata>true</lockdata><year>2026</year></movie>" > "${LANGS}/movie.nfo"

# ---- Seerr fixtures (docs/test-server.md "Seerr"): real TMDB ids, so Seerr matches them to its catalogue ----
# Night of the Living Dead (1968, public domain, TMDB 10331): a whole movie, which Seerr shows as available.
NOTLD="${MEDIA}/movies/Night of the Living Dead (1968)"
clip "${NOTLD}/Night of the Living Dead (1968).mkv"
echo '<movie><title>Night of the Living Dead</title><lockdata>true</lockdata><year>1968</year><tmdbid>10331</tmdbid><uniqueid type="tmdb" default="true">10331</uniqueid><genre>Horror</genre></movie>' > "${NOTLD}/movie.nfo"
# Sherlock (2010, TMDB 19885): season 1 only (its three episodes), so Seerr shows the series as partly available.
SHERLOCK="${MEDIA}/shows/Sherlock"
mkdir -p "$SHERLOCK"
echo '<tvshow><title>Sherlock</title><lockdata>true</lockdata><year>2010</year><tmdbid>19885</tmdbid><uniqueid type="tmdb" default="true">19885</uniqueid><genre>Crime</genre><actor><name>Benedict Cumberbatch</name><role>Sherlock Holmes</role><type>Actor</type><order>0</order><tmdbid>71580</tmdbid></actor></tvshow>' > "${SHERLOCK}/tvshow.nfo"
for n in 1 2 3; do
  clip "${SHERLOCK}/Season 01/Sherlock S01E0${n}.mkv"
  episode_nfo "${SHERLOCK}/Season 01/Sherlock S01E0${n}" "Episode ${n}" 1 "$n" ""
done

# ---- Showcase fixtures (docs/test-server.md "Showcase"): Blender open movies, CC BY artwork from Wikimedia Commons ----
COMMONS="https://upload.wikimedia.org/wikipedia/commons/thumb"
FILMS="${MEDIA}/showcase/films"
CAMINANDES="${MEDIA}/showcase/series/Caminandes"
TITLE_FONT="${DIR}/../../androidMobile/src/main/res/font/archivo_condensed_extra_bold.ttf"
POSTER_BBB="c/c5/Big_buck_bunny_poster_big.jpg/960px-Big_buck_bunny_poster_big.jpg"
POSTER_ED="0/0c/ElephantsDreamPoster.jpg/960px-ElephantsDreamPoster.jpg"
POSTER_SINTEL="8/8f/Sintel_poster.jpg/960px-Sintel_poster.jpg"
STILL_SINTEL="f/fa/Sintel-screenshot-1.jpg/1280px-Sintel-screenshot-1.jpg"
POSTER_TOS="7/70/Tos-poster.png/960px-Tos-poster.png"
POSTER_COSMOS="c/c5/CosmosLaundromatPoster.jpg/960px-CosmosLaundromatPoster.jpg"
STILL_COSMOS="8/88/CosmosLaundromatYouTubeThumbnail.jpg/1280px-CosmosLaundromatYouTubeThumbnail.jpg"
POSTER_SPRING="2/25/Spring2019AlphaPosterBlender.jpg/960px-Spring2019AlphaPosterBlender.jpg"
POSTER_SPRITE="e/e5/Sprite_Fright-movie_poster.jpg/960px-Sprite_Fright-movie_poster.jpg"
COVER_LLAMA_DRAMA="6/61/Pablo_Vazquez_-_Caminandes_-_Episode_1_-_Llama_Drama_-_Cover_thumbnail.png/1280px-Pablo_Vazquez_-_Caminandes_-_Episode_1_-_Llama_Drama_-_Cover_thumbnail.png"
COVER_GRAN_DILLAMA="a/a8/Blender_Foundation_-_Caminandes_-_Episode_2_-_Gran_Dillama_-_Cover_thumbnail.png/1280px-Blender_Foundation_-_Caminandes_-_Episode_2_-_Gran_Dillama_-_Cover_thumbnail.png"
STILL_LLAMIGOS="b/b2/Blender_Foundation_-_Caminandes_-_Episode_3_-_Llamigos_-_Koro_and_Oti_share_more_food_to_eat_at_night.png/1280px-Blender_Foundation_-_Caminandes_-_Episode_3_-_Llamigos_-_Koro_and_Oti_share_more_food_to_eat_at_night.png"
COVER_LLAMIGOS="a/aa/Blender_Foundation_-_Caminandes_-_Episode_3_-_Llamigos_-_Cover_thumbnail.png/1280px-Blender_Foundation_-_Caminandes_-_Episode_3_-_Llamigos_-_Cover_thumbnail.png"

# commons_art <path under commons/thumb> <out relative to media> <width> <height> [crop x, default centred]
commons_art() {
  local crop_x="${5:-(iw-ow)/2}"
  local source_name
  source_name="art-$(basename "$1")"
  [ -f "${MEDIA}/$2" ] && return 0
  mkdir -p "$(dirname "${MEDIA}/$2")"
  [ -f "${DATA}/work/${source_name}" ] || curl -sfL -A "VibeyFin test server" -o "${DATA}/work/${source_name}" "${COMMONS}/$1"
  ff -i "/data/work/${source_name}" -vf "scale=$3:$4:force_original_aspect_ratio=increase,crop=$3:$4:${crop_x}" \
     -frames:v 1 -update 1 -q:v 3 "/data/media/$2"
}

# title_logo <title> <out relative to media>: the brand's movie-logo stand-in, since these films publish no logo image.
title_logo() {
  [ -f "${MEDIA}/$2" ] && return 0
  mkdir -p "$(dirname "${MEDIA}/$2")"
  [ -f "${DATA}/work/archivo.ttf" ] || cp "$TITLE_FONT" "${DATA}/work/archivo.ttf"
  ff -f lavfi -i "color=c=black@0.0:s=1800x240,format=rgba" \
     -vf "drawtext=fontfile=/data/work/archivo.ttf:text='$1':fontcolor=white:fontsize=180:x=(w-tw)/2:y=(h-th)/2" \
     -frames:v 1 -update 1 "/data/media/$2"
}

# showcase_movie <title> <year> <director> <genres, comma-separated> <plot> <poster> <backdrop, or "" to cut one from the
# poster> [cast as "Name=Role" ...]
showcase_movie() {
  local dir="${FILMS}/$1 ($2)"
  local backdrop="${7:-$6}"
  local genres
  local cast=""
  local member
  genres="$(echo "$4" | sed -E 's#([^,]+),?#<genre>\1</genre>#g')"
  for member in "${@:8}"; do
    cast="${cast}<actor><name>${member%%=*}</name><role>${member#*=}</role><type>Actor</type></actor>"
  done
  clip "${dir}/$1 ($2).mkv"
  commons_art "$6" "showcase/films/$1 ($2)/poster.jpg" 600 900
  commons_art "$backdrop" "showcase/films/$1 ($2)/backdrop.jpg" 1280 720
  echo "<movie><title>$1</title><lockdata>true</lockdata><year>$2</year><studio>Blender Foundation</studio>${genres}<plot>$5</plot><director>$3</director>${cast}</movie>" > "${dir}/movie.nfo"
}

# caminandes_episode <number> <title> <cover> <plot>
caminandes_episode() {
  local base="${CAMINANDES}/Season 01/Caminandes S01E0$1"
  clip "${base}.mkv"
  commons_art "$3" "showcase/series/Caminandes/Season 01/Caminandes S01E0$1-thumb.jpg" 1280 720
  episode_nfo "$base" "$2" 1 "$1" "$4"
}

# Sintel is made first and runs 60 s, so the player has an Intro to skip and trickplay to scrub; clip() then keeps it.
commons_art "$STILL_SINTEL" "showcase/films/Sintel (2010)/backdrop.jpg" 1280 720
if [ ! -f "${FILMS}/Sintel (2010)/Sintel (2010).mkv" ]; then
  cat > "${DATA}/work/sintel-chapters.txt" <<'META'
;FFMETADATA1
[CHAPTER]
TIMEBASE=1/1000
START=0
END=5000
title=Scene 1
[CHAPTER]
TIMEBASE=1/1000
START=5000
END=20000
title=Intro
[CHAPTER]
TIMEBASE=1/1000
START=20000
END=50000
title=Story
[CHAPTER]
TIMEBASE=1/1000
START=50000
END=60000
title=Credits
META
  ff -loop 1 -i "/data/media/showcase/films/Sintel (2010)/backdrop.jpg" -f lavfi -i "sine=frequency=220:duration=60" \
     -i /data/work/sintel-chapters.txt -map_metadata 2 -map_chapters 2 -map 0:v -map 1:a -t 60 \
     -vf "scale=1280:720,format=yuv420p" -c:v libx264 -preset veryfast -profile:v main -level 4.0 -r 24 -g 48 \
     -color_range tv -c:a aac -b:a 48k \
     "/data/media/showcase/films/Sintel (2010)/Sintel (2010).mkv"
fi

showcase_movie "Big Buck Bunny" 2008 "Sacha Goedegebure" "Animation,Comedy" \
  "A gentle giant of a rabbit takes his revenge on three rodents who bully the forest's smaller creatures." "$POSTER_BBB" ""
showcase_movie "Elephants Dream" 2006 "Bassam Kurdali" "Animation,Science Fiction" \
  "Two men wander a vast, shifting machine, one sure it is a world of wonders and the other less so." "$POSTER_ED" ""
showcase_movie "Sintel" 2010 "Colin Levy" "Animation,Fantasy,Adventure" \
  "A lonely young woman crosses a harsh world to find the baby dragon she once rescued and raised." "$POSTER_SINTEL" "$STILL_SINTEL" \
  "Halina Reijn=Sintel" "Thom Hoffman=Shaman"
showcase_movie "Tears of Steel" 2012 "Ian Hubert" "Science Fiction,Action" \
  "In a future Amsterdam, a band of scientists stage a last stand against the robots they created." "$POSTER_TOS" ""
showcase_movie "Cosmos Laundromat" 2015 "Mathieu Auvray" "Animation,Comedy,Drama" \
  "On a desolate island a weary sheep named Franck meets a salesman who offers him the gift of a lifetime." "$POSTER_COSMOS" "$STILL_COSMOS"
showcase_movie "Spring" 2019 "Andy Goralczyk" "Animation,Fantasy" \
  "A shepherd girl and her dog face ancient spirits to keep the cycle of life turning." "$POSTER_SPRING" ""
showcase_movie "Sprite Fright" 2021 "Matthew Luhn" "Animation,Comedy,Horror" \
  "Teenagers on a woodland weekend learn the hard way that the local sprites do not like visitors." "$POSTER_SPRITE" ""

# The Home hero needs a backdrop and a logo: the titles with a real still get a logo.
title_logo "Sintel" "showcase/films/Sintel (2010)/logo.png"
title_logo "Cosmos Laundromat" "showcase/films/Cosmos Laundromat (2015)/logo.png"
title_logo "Caminandes" "showcase/series/Caminandes/logo.png"

# Every cover carries its title across the middle, so the poster is the left edge of the third, which has none.
commons_art "$COVER_LLAMIGOS" "showcase/series/Caminandes/poster.jpg" 600 900 0
commons_art "$STILL_LLAMIGOS" "showcase/series/Caminandes/backdrop.jpg" 1280 720
echo "<tvshow><title>Caminandes</title><lockdata>true</lockdata><year>2013</year><studio>Blender Foundation</studio><genre>Animation</genre><genre>Comedy</genre><plot>Koro the llama sets out across Patagonia, one stubborn plan at a time.</plot><director>Pablo Vazquez</director></tvshow>" > "${CAMINANDES}/tvshow.nfo"
caminandes_episode 1 "Llama Drama" "$COVER_LLAMA_DRAMA" "Koro wants the grass on the other side of the road, and the road has other ideas."
caminandes_episode 2 "Gran Dillama" "$COVER_GRAN_DILLAMA" "The grass is greener beyond an electric fence, so Koro tries every way through it."
caminandes_episode 3 "Llamigos" "$COVER_LLAMIGOS" "Winter comes, food runs short, and Koro meets a penguin with the same idea."

echo "Media ready under ${MEDIA}"
