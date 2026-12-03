#!/usr/bin/env bash
set -Eeuo pipefail

APP_DIR="${APP_DIR:-/opt/imovato/app}"
DATA_DIR="${DATA_DIR:-/opt/imovato/data}"
REPOSITORY_URL="${REPOSITORY_URL:-}"

if [[ -z "$REPOSITORY_URL" ]]; then
  echo "REPOSITORY_URL must point to the backend Git repository" >&2
  exit 1
fi

if [[ -d "$APP_DIR/.git" ]]; then
  REPOSITORY_BRANCH="${REPOSITORY_BRANCH:-$(git -C "$APP_DIR" branch --show-current)}"
else
  REPOSITORY_BRANCH="${REPOSITORY_BRANCH:-main}"
fi

if [[ -z "$REPOSITORY_BRANCH" ]]; then
  echo "REPOSITORY_BRANCH must identify the version to deploy" >&2
  exit 1
fi

sudo apt-get update
sudo apt-get install -y ca-certificates curl git
curl -fsSL https://get.docker.com | sudo sh
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER" || true

sudo mkdir -p "$APP_DIR" "$DATA_DIR/rabbitmq" "$DATA_DIR/uploads"
sudo chown -R "$USER":"$USER" "$APP_DIR" "$DATA_DIR"

if [[ ! -d "$APP_DIR/.git" ]]; then
  git clone --branch "$REPOSITORY_BRANCH" --single-branch "$REPOSITORY_URL" "$APP_DIR"
else
  git -C "$APP_DIR" fetch origin "$REPOSITORY_BRANCH"
  git -C "$APP_DIR" checkout "$REPOSITORY_BRANCH"
  git -C "$APP_DIR" pull --ff-only origin "$REPOSITORY_BRANCH"
fi

if [[ -d "$APP_DIR/cadastral/uploads" && -z "$(find "$DATA_DIR/uploads" -mindepth 1 -maxdepth 1 -print -quit)" ]]; then
  cp -a "$APP_DIR/cadastral/uploads/." "$DATA_DIR/uploads/"
fi

cd "$APP_DIR"
if [[ ! -f .env ]]; then
  cp .env.example .env
  echo "Created $APP_DIR/.env. Fill in the placeholders before starting Compose."
  exit 0
fi

docker compose --env-file .env -f docker-compose.prod.yml up -d --build
docker compose --env-file .env -f docker-compose.prod.yml ps
