#!/usr/bin/env bash
set -euo pipefail

# Seeds fictional student-housing listings for all ten UNIPAMPA campuses.
# Run from the repository root after the stack is deployed.
BASE_URL="${BASE_URL:-http://localhost}"
API="${BASE_URL%/}/cadastral"
HOST_EMAIL="${HOST_EMAIL:-demo.host@imovato.local}"
HOST_PASSWORD="${HOST_PASSWORD:-ImovatoDemoHost2026!}"
GUEST_EMAIL="${GUEST_EMAIL:-demo.guest@imovato.local}"
GUEST_PASSWORD="${GUEST_PASSWORD:-ImovatoDemoGuest2026!}"

register_user() {
  local email="$1" password="$2" name="$3" username="$4" cpf="$5" type="$6"
  curl -sS -o /tmp/imovato-seed-register.out -w "register $email: HTTP %{http_code}\n" \
    -X POST "$API/users" -H 'Content-Type: application/json' \
    --data "{\"email\":\"$email\",\"name\":\"$name\",\"userName\":\"$username\",\"cpf\":\"$cpf\",\"password\":\"$password\",\"role\":\"$type\",\"type\":\"$type\",\"phone\":\"51999990000\",\"address\":\"Rua Demo, 100\"}" \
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

existing_accommodations="$(curl -fsS "$API/accommodations")"
find_id_by_title() {
  python3 -c 'import json, sys
title = sys.argv[1]
for item in json.load(sys.stdin):
    if item.get("title") == title:
        print(item.get("id", ""))
        break' "$1" <<< "$existing_accommodations"
}

# Remove only the two listings created by the previous version of this script.
for legacy_title in \
  "Demo apartamento no Centro de Porto Alegre" \
  "Demo casa para familias em Pelotas"; do
  legacy_id="$(find_id_by_title "$legacy_title")"
  if [[ -n "$legacy_id" ]]; then
    curl -fsS -X DELETE "$API/accommodations/$legacy_id" \
      -H "Authorization: Bearer $token" >/dev/null
    echo "removed legacy listing: $legacy_title"
  fi
done

create_accommodation() {
  local title="$1" city="$2" neighborhood="$3" address="$4" cep="$5"
  local type="$6" price="$7" number="$8" max_occupancy="$9"
  local room_count="${10}" bathroom_count="${11}" allows_pets="${12}"
  local shared_hosting="${13}" description="${14}"
  local existing_id payload

  existing_id="$(find_id_by_title "$title")"
  if [[ -n "$existing_id" ]]; then
    echo "already exists: $title"
    return 0
  fi

  payload="{\"title\":\"$title\",\"neighborhood\":\"$neighborhood\",\"codAddress\":\"$cep\",\"city\":\"$city\",\"description\":\"$description\",\"address\":\"$address\",\"state\":\"RS\",\"price\":$price,\"streetNumber\":$number,\"imageQuantity\":3,\"accommodationType\":\"$type\",\"maxOccupancy\":$max_occupancy,\"roomCount\":$room_count,\"bathroomCount\":$bathroom_count,\"allowsPets\":$allows_pets,\"isSharedHosting\":$shared_hosting,\"imagesUrls\":[]}"
  curl -fsS -X POST "$API/accommodations" -H "Authorization: Bearer $token" \
    --form-string "dados=$payload" \
    -F "images=@${images[0]}" -F "images=@${images[1]}" -F "images=@${images[2]}"
  printf '\n'
}

# All listings are fictional. Prices are monthly room/bed estimates in BRL,
# designed to exercise sharing, occupancy, pet, city, and accommodation filters.
while IFS='|' read -r title city neighborhood address cep type price number max_occupancy room_count bathroom_count allows_pets shared_hosting description; do
  [[ -z "$title" ]] && continue
  create_accommodation "$title" "$city" "$neighborhood" "$address" "$cep" \
    "$type" "$price" "$number" "$max_occupancy" "$room_count" "$bathroom_count" \
    "$allows_pets" "$shared_hosting" "$description"
done <<'DATA'
Quarto individual em república perto do campus de Alegrete|Alegrete|Centro|Rua General Sampaio|97540-001|HOUSE|650.00|101|4|4|2|true|true|Quarto mobiliado em casa compartilhada, com cozinha e sala comuns e internet incluída.
Apartamento de 2 quartos para dividir em Alegrete|Alegrete|Cidade Alta|Rua dos Andradas|97540-002|APARTMENT|850.00|202|3|2|1|false|true|Apartamento compacto para duas ou três pessoas dividirem as despesas, próximo ao comércio.
Vaga em casa compartilhada na região central de Bagé|Bagé|Centro|Rua Sete de Setembro|96400-001|HOUSE|700.00|111|5|5|2|true|true|República estudantil com quartos individuais, lavanderia, pátio e áreas comuns amplas.
Apartamento compartilhado para colegas em Bagé|Bagé|São Judas|Rua General Osório|96400-002|APARTMENT|900.00|222|4|3|2|false|true|Apartamento com três quartos, ideal para formar uma república de colegas do mesmo curso.
Quarto mobiliado para estudante em Caçapava do Sul|Caçapava do Sul|Centro|Rua Barão de Caçapava|96570-001|HOUSE|580.00|121|3|3|1|true|true|Casa tranquila com quarto mobiliado, internet e divisão das contas entre os moradores.
Casa de 3 quartos para dividir em Caçapava|Caçapava do Sul|Vila Pinheiro|Rua do Campus|96570-002|HOUSE|620.00|232|5|3|2|true|true|Casa para grupo de estudantes, com sala de estudos, cozinha equipada e pátio.
Quarto em república estudantil de Dom Pedrito|Dom Pedrito|Centro|Rua Borges de Medeiros|96450-001|HOUSE|550.00|131|4|4|2|false|true|República com quartos individuais e espaço coletivo para estudar e cozinhar.
Apartamento compacto para dividir em Dom Pedrito|Dom Pedrito|Centro|Rua Andrade Neves|96450-002|APARTMENT|760.00|242|3|2|1|false|true|Apartamento de dois quartos com aluguel compartilhado e condomínio baixo.
Quarto com internet incluída em Itaqui|Itaqui|Centro|Rua Tiradentes|97650-001|HOUSE|500.00|141|3|3|1|true|true|Quarto mobiliado em casa compartilhada, com internet incluída no valor mensal.
Casa compartilhada para estudantes em Itaqui|Itaqui|Progresso|Rua Independência|97650-002|HOUSE|560.00|252|4|4|2|true|true|Casa simples e funcional para uma república de estudantes, com lavanderia e área externa.
Quarto individual em Jaguarão|Jaguarão|Centro|Rua XV de Novembro|96300-001|HOUSE|520.00|151|3|3|1|false|true|Quarto individual em casa compartilhada, com ambiente silencioso para estudos.
Apartamento para duas colegas em Jaguarão|Jaguarão|Vila Kennedy|Rua Júlio de Castilhos|96300-002|APARTMENT|680.00|262|2|2|1|false|true|Apartamento de dois quartos para dividir entre colegas, com cozinha e sala integradas.
República feminina próxima ao centro de Santana do Livramento|Santana do Livramento|Centro|Rua dos Andradas|97573-001|HOUSE|720.00|161|5|5|2|false|true|Casa compartilhada com quartos individuais, sala de estudos e regras de convivência definidas.
Apartamento mobiliado para dividir em Santana do Livramento|Santana do Livramento|Simon Bolívar|Rua Rivadávia Corrêa|97573-002|APARTMENT|980.00|272|4|3|2|false|true|Apartamento mobiliado para estudantes que querem dividir aluguel e contas mensais.
Quarto em casa compartilhada no centro de São Borja|São Borja|Centro|Rua Aparício Mariense|97670-001|HOUSE|570.00|171|4|4|2|true|true|Casa com quarto mobiliado, internet compartilhada e cozinha grande para os moradores.
Apartamento de 2 quartos para estudantes em São Borja|São Borja|Passo|Rua Venâncio Aires|97670-002|APARTMENT|780.00|282|3|2|1|false|true|Apartamento prático para dividir entre dois ou três colegas, com espaço para estudos.
Quarto econômico em república de São Gabriel|São Gabriel|Centro|Rua General Mallet|97300-001|HOUSE|480.00|181|4|4|2|true|true|Opção econômica de quarto em república, com áreas comuns e divisão proporcional das contas.
Casa para grupo de estudantes em São Gabriel|São Gabriel|Vila Maria|Rua Duque de Caxias|97300-002|HOUSE|540.00|292|5|4|2|true|true|Casa com quatro quartos, pátio e sala ampla para um grupo dividir o aluguel.
Quarto mobiliado perto do campus de Uruguaiana|Uruguaiana|Centro|Rua Santana|97500-001|HOUSE|680.00|191|5|5|2|false|true|Quarto mobiliado em residência compartilhada, com internet rápida e espaço de estudos.
Apartamento para república em Uruguaiana|Uruguaiana|São Miguel|Rua Duque de Caxias|97500-002|APARTMENT|920.00|302|4|3|2|true|true|Apartamento com três quartos para colegas, cozinha equipada e área de serviço.
DATA

echo "UNIPAMPA student-housing data seeded. Host: $HOST_EMAIL | Guest: $GUEST_EMAIL"
