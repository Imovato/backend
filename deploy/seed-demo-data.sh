#!/usr/bin/env bash
set -euo pipefail

# Seeds a small, recognizable dataset through the public API.
# Run from the repository root after the stack is deployed.
BASE_URL="${BASE_URL:-http://localhost}"
API="${BASE_URL%/}/cadastral"
HOST_EMAIL="${HOST_EMAIL:-demo.host@imovato.local}"
HOST_PASSWORD="${HOST_PASSWORD:-ImovatoDemoHost2026!}"
GUEST_EMAIL="${GUEST_EMAIL:-demo.guest@imovato.local}"
GUEST_PASSWORD="${GUEST_PASSWORD:-ImovatoDemoGuest2026!}"

register_user() {
  local email="$1" password="$2" name="$3" username="$4" cpf="$5" type="$6"
  curl -fsS -o /tmp/imovato-seed-register.out -w "register $email: HTTP %{http_code}\n" \
    -X POST "$API/users" -H 'Content-Type: application/json' \
    --data "{\"email\":\"$email\",\"name\":\"$name\",\"userName\":\"$username\",\"cpf\":\"$cpf\",\"password\":\"$password\",\"role\":\"$type\",\"type\":\"$type\",\"phone\":\"51999990000\",\"address\":\"Rua Demo, 100, Porto Alegre\"}" \
    || true
}

register_user "$HOST_EMAIL" "$HOST_PASSWORD" "Imovato Demo Host" "demo_host" "90000000001" "ROLE_HOST"
register_user "$GUEST_EMAIL" "$GUEST_PASSWORD" "Imovato Demo Guest" "demo_guest" "90000000002" "ROLE_GUEST"

login_response="$(curl -fsS -X POST "$API/auth" -H 'Content-Type: application/json' \
  --data "{\"email\":\"$HOST_EMAIL\",\"password\":\"$HOST_PASSWORD\"}")"
token="$(printf '%s' "$login_response" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')"
if [[ -z "$token" ]]; then
  echo "Could not authenticate demo host. Response: $login_response" >&2
  exit 1
fi

mapfile -t images < <(find cadastral/uploads -type f \( -iname '*.jpg' -o -iname '*.jpeg' -o -iname '*.png' \) | sort | head -3)
if [[ "${#images[@]}" -lt 3 ]]; then
  echo "At least three image files are required under cadastral/uploads" >&2
  exit 1
fi

create_accommodation() {
  local title="$1" city="$2" state="$3" type="$4" price="$5" number="$6"
  local payload
  payload="{\"title\":\"$title\",\"neighborhood\":\"Centro\",\"codAddress\":\"90010-000\",\"city\":\"$city\",\"description\":\"Acomodacao de demonstracao do MVP Imovato, pronta para testes.\",\"address\":\"Rua Demo\",\"state\":\"$state\",\"price\":$price,\"streetNumber\":$number,\"imageQuantity\":3,\"accommodationType\":\"$type\",\"maxOccupancy\":4,\"roomCount\":2,\"bathroomCount\":1,\"allowsPets\":true,\"isSharedHosting\":false,\"imagesUrls\":[]}"
  curl -fsS -X POST "$API/accommodations" -H "Authorization: Bearer $token" \
    --form-string "dados=$payload" \
    -F "images=@${images[0]}" -F "images=@${images[1]}" -F "images=@${images[2]}"
  printf '\n'
}

create_accommodation "Demo apartamento no Centro de Porto Alegre" "Porto Alegre" "RS" "APARTMENT" 180.00 100
create_accommodation "Demo casa para familias em Pelotas" "Pelotas" "RS" "HOUSE" 240.00 200

echo "Demo data seeded. Host: $HOST_EMAIL | Guest: $GUEST_EMAIL"
