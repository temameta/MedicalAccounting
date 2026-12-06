#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f deploy/state/previous-tag ]]; then
  echo "ERROR: deploy/state/previous-tag not found." >&2
  exit 1
fi

TAG="$(cat deploy/state/previous-tag)"
CURRENT_TAG="$(cat deploy/state/current-tag 2>/dev/null || true)"

echo "WARNING: database migrations are not rolled back automatically."
echo "If the previous version is incompatible with the current schema, restore a backup."
echo "Rolling back application image to ${TAG}..."
read -r -p "Continue? [y/N] " answer
if [[ "${answer}" != "y" && "${answer}" != "Y" ]]; then
  echo "Cancelled."
  exit 0
fi

export APP_TAG="$TAG"
docker compose -f compose.prod.yaml up -d --no-build --remove-orphans

echo "==> Waiting for application health"
set -a
# shellcheck disable=SC1091
source ./.env
set +a
HEALTH_URL="http://${BIND_IP}:${APP_PORT:-80}/actuator/health"
for _ in $(seq 1 60); do
  if curl -fsS "$HEALTH_URL" >/dev/null 2>&1; then
    echo "$TAG" > deploy/state/current-tag
    if [[ -n "$CURRENT_TAG" ]]; then
      echo "$CURRENT_TAG" > deploy/state/previous-tag
    fi
    echo "==> Rolled back to ${TAG}"
    exit 0
  fi
  sleep 2
done

echo "ERROR: health check failed after rollback" >&2
docker compose -f compose.prod.yaml logs --tail=120 app >&2
exit 1
