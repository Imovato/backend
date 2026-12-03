#!/usr/bin/env bash
set -Eeuo pipefail

APP_DIR="${APP_DIR:-/opt/imovato/app}"
cd "$APP_DIR"
REPOSITORY_BRANCH="${REPOSITORY_BRANCH:-$(git branch --show-current)}"
if [[ -z "$REPOSITORY_BRANCH" ]]; then
  echo "REPOSITORY_BRANCH must identify the version to update" >&2
  exit 1
fi
git fetch origin "$REPOSITORY_BRANCH"
git checkout "$REPOSITORY_BRANCH"
git pull --ff-only origin "$REPOSITORY_BRANCH"
docker compose --env-file .env -f docker-compose.prod.yml up -d --build
docker compose --env-file .env -f docker-compose.prod.yml ps
