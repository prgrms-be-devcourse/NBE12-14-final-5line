#!/usr/bin/env bash
# Run from the OUTPICK deployment directory on an encrypted volume.
set -euo pipefail
umask 077
: "${OUTPICK_BACKUP_DIR:?Set an absolute dedicated backup directory}"
directory="$OUTPICK_BACKUP_DIR"
[[ "$directory" = /* && "$directory" != / && ! -L "$directory" ]] || exit 2
mkdir -p -- "$directory"
directory=$(cd "$directory" && pwd -P)
case "$directory/" in "$PWD/"*) echo "Choose a backup directory outside the repository" >&2; exit 2;; esac
[[ -O "$directory" ]] || exit 2
chmod 700 "$directory"
temporary=$(mktemp "$directory/.outpick-db.XXXXXXXX")
trap 'rm -f -- "$temporary"' EXIT
docker compose -f compose.deploy.yaml exec -T mysql sh -c \
    'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysqldump --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF --user="$MYSQL_USER" --databases "$MYSQL_DATABASE"' | gzip -c > "$temporary"
gzip -t "$temporary"
stamp=$(date -u +%Y%m%dT%H%M%SZ)
mv -- "$temporary" "$directory/outpick-db-$stamp-${temporary##*.}.sql.gz"
# Rotate only completed snapshots from this script, after a successful new dump.
find "$directory" -maxdepth 1 -type f -name 'outpick-db-????????T??????Z-????????.sql.gz' -mtime +29 -delete
