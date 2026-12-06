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

if [[ -n "$(git status --porcelain)" ]]; then
  echo "ERROR: server working tree has local changes." >&2
  echo "Commit/stash them before running deploy/update.sh." >&2
  exit 1
fi

mkdir -p deploy/state

echo "==> Backup current database"
if docker compose -f compose.prod.yaml ps --status running --services 2>/dev/null | grep -qx postgres; then
  ./deploy/backup.sh
else
  echo "No running PostgreSQL container; first deploy, backup skipped."
fi

echo "==> Pull latest code"
git fetch --prune
git pull --ff-only

TAG="$(git rev-parse --short HEAD)"
export APP_TAG="$TAG"

echo "==> Build image medical-accounting-app:${TAG}"
docker compose -f compose.prod.yaml build --pull app

echo "==> Restart application"
docker compose -f compose.prod.yaml up -d --remove-orphans

echo "==> Waiting for application health"
HEALTH_URL="http://${BIND_IP}:${APP_PORT:-80}/actuator/health"
for _ in $(seq 1 60); do
  if curl -fsS "$HEALTH_URL" >/dev/null 2>&1; then
    if [[ -f deploy/state/current-tag ]]; then
      cp deploy/state/current-tag deploy/state/previous-tag
    fi
    echo "$TAG" > deploy/state/current-tag
    docker tag "medical-accounting-app:${TAG}" "medical-accounting-app:latest"
    echo "==> Deployed ${TAG}; health: ${HEALTH_URL}"
    exit 0
  fi
  sleep 2
done

echo "ERROR: health check failed after 120s" >&2
docker compose -f compose.prod.yaml logs --tail=120 app >&2
exit 1
