#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "ERROR: .env not found in $ROOT_DIR" >&2
  exit 1
fi

set -a
# shellcheck disable=SC1091
source ./.env
set +a

mkdir -p backups

if ! docker compose -f compose.prod.yaml ps --status running --services 2>/dev/null | grep -qx postgres; then
  echo "PostgreSQL is not running yet; backup skipped."
  exit 0
fi

STAMP="$(date +%Y%m%d-%H%M%S)"
BACKUP_FILE="backups/medical-accounting-${STAMP}.sql.gz"

docker compose -f compose.prod.yaml exec -T postgres \
  pg_dump -U "${POSTGRES_USER}" -d "${POSTGRES_DB}" | gzip > "${BACKUP_FILE}"

find backups -type f -name 'medical-accounting-*.sql.gz' -mtime +14 -delete

echo "Backup written: ${BACKUP_FILE}"
