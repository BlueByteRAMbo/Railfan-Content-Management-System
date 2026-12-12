#!/usr/bin/env bash
# Nightly database backup. Keeps the newest 14 files.
# Usage: ./scripts/backup.sh   (run from the project folder that holds docker-compose.prod.yml)
#
# Run every night at 02:30:
#   ( crontab -l 2>/dev/null; echo '30 2 * * * cd /path/to/project && ./scripts/backup.sh >> backups/backup.log 2>&1' ) | crontab -
#
# Restore (replaces current data; try it on a spare database first):
#   gunzip -c backups/rcms-YYYYMMDD-HHMMSS.sql.gz | docker compose -f docker-compose.prod.yml exec -T db psql -U railfan railfan_archive
#
# Copy the backups folder to another drive or cloud storage too: a backup on the same disk does not survive that disk.
set -euo pipefail
DIR="${BACKUP_DIR:-./backups}"
COMPOSE_FILE="${COMPOSE_FILE:-docker-compose.prod.yml}"
mkdir -p "$DIR"
FILE="$DIR/rcms-$(date +%Y%m%d-%H%M%S).sql.gz"
docker compose -f "$COMPOSE_FILE" exec -T db \
  pg_dump -U "${POSTGRES_USER:-railfan}" "${POSTGRES_DB:-railfan_archive}" | gzip > "$FILE"
# An empty dump still gzips to ~20 bytes, so check the uncompressed content instead.
if ! gunzip -c "$FILE" | head -c 1 | grep -q .; then
  echo "Backup is empty, something went wrong" >&2; rm -f "$FILE"; exit 1
fi
ls -1t "$DIR"/rcms-*.sql.gz | tail -n +15 | xargs -r rm --
echo "Wrote $FILE"
