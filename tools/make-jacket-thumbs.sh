#!/usr/bin/env bash
# Rebuilds androidApp/src/main/assets/jackets/<hash>.webp: one 160x160 thumbnail per distinct jacket URL in the bundled catalog.
# Needs sqlite3, curl and an ffmpeg with libwebp. Re-run after refreshing androidApp/src/main/assets/catalog.db.
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
out="$root/androidApp/src/main/assets/jackets"
size=160
quality=65
parallel=16
mkdir -p "$out"
sqlite3 "$root/androidApp/src/main/assets/catalog.db" "select distinct image_url from songs where image_url != ''" |
  xargs -P "$parallel" -I{} bash -c '
    url=$1; out=$2; size=$3; quality=$4
    name=$(basename "$url" .png)
    [ -s "$out/$name.webp" ] && exit 0
    curl -fsS --retry 3 "$url" | ffmpeg -loglevel error -y -i - -vf "scale=${size}:${size}:flags=lanczos" -c:v libwebp -quality "$quality" -frames:v 1 "$out/$name.webp"
  ' _ {} "$out" "$size" "$quality"
echo "$(ls "$out" | wc -l) thumbnails, $(du -sh "$out" | cut -f1)"
