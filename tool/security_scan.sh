#!/usr/bin/env bash

set -euo pipefail

failures=0

scan() {
  local description="$1"
  local pattern="$2"
  shift 2

  if matches=$(git grep -n -E "$pattern" -- "$@" 2>/dev/null); then
    printf 'Sensitive pattern found (%s):\n%s\n' "$description" "$matches" >&2
    failures=1
  fi
}

scan "private values in log calls" \
  'log(ger)?\.(trace|debug|info|warn|error).*\b(getPassword|getEmail|getCpf|getName|getUserName|getGuest|password|email\(\)|cpf\(\)|userName\(\)|authorization|url=|e\.getMessage|user details)' \
  ':(glob)**/*.java'

scan "direct console output" \
  'System\.(out|err)|printStackTrace' \
  ':(glob)**/*.java'

scan "known committed credential or token patterns" \
  "sqp_[A-Za-z0-9]+|change-me-before-production|admin123|imovato_dev|password:[[:space:]]*[\"']?(un_user|123456|admin)" \
  ':(glob)**/application*.yml' ':(glob)**/*.properties' ':(glob)**/*.env'

tracked_env_files=$(git ls-files | while IFS= read -r path; do
  if [[ "$path" == */.env || "$path" == .env ]] && [ -f "$path" ]; then
    printf '%s\n' "$path"
  fi
done)

if [ -n "$tracked_env_files" ]; then
  printf 'Tracked .env files found:\n%s\n' "$tracked_env_files" >&2
  failures=1
fi

if [ "$failures" -ne 0 ]; then
  exit 1
fi

echo "Security scan passed"
