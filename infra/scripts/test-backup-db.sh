#!/usr/bin/env bash
set -euo pipefail
script=$(cd "$(dirname "$0")" && pwd)/backup-db.sh
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/bin" "$tmp/snapshots"
printf '#!/bin/sh\nprintf "synthetic backup"\nexit "${FIXTURE_EXIT:-0}"\n' > "$tmp/bin/docker"
chmod +x "$tmp/bin/docker"
export PATH="$tmp/bin:$PATH" OUTPICK_BACKUP_DIR="$tmp/snapshots"
old="$OUTPICK_BACKUP_DIR/outpick-db-20000101T000000Z-ABCDEFGH.sql.gz"
touch -t 200001011200 "$old"
bash "$script"
[[ ! -e "$old" ]]
[[ $(find "$OUTPICK_BACKUP_DIR" -type f -perm 0600 | wc -l) -eq 1 ]]
[[ $(find "$OUTPICK_BACKUP_DIR" -type d -perm 0700 | wc -l) -eq 1 ]]
gzip -dc "$OUTPICK_BACKUP_DIR"/*.gz | grep -qx 'synthetic backup'
if FIXTURE_EXIT=1 bash "$script"; then exit 1; fi
[[ $(find "$OUTPICK_BACKUP_DIR" -type f | wc -l) -eq 1 ]]
echo 'PASS private backup permissions, content, retention and failure cleanup'
