#!/usr/bin/env bash
set -Eeuo pipefail

APP_DIR="${APP_DIR:-/opt/imovato/app}"
REPOSITORY_BRANCH="${REPOSITORY_BRANCH:-feat/aws-gambiarra}"
cd "$APP_DIR"
git fetch origin "$REPOSITORY_BRANCH"
git checkout "$REPOSITORY_BRANCH"
git pull --ff-only origin "$REPOSITORY_BRANCH"
docker compose --env-file .env -f docker-compose.prod.yml up -d --build
docker compose --env-file .env -f docker-compose.prod.yml ps
