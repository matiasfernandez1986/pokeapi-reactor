#!/usr/bin/env bash
set -euo pipefail

# Smoke HTTP ordenado para una aplicación local con app.persistence.mode=memory.
# Requiere curl, Python 3 y una instancia limpia en http://localhost:8080.

BASE_URL="${BASE_URL:-http://localhost:8080}"
ASH="11111111-1111-4111-8111-111111111111"
MISTY="22222222-2222-4222-8222-222222222222"
BODY_FILE="$(mktemp)"
trap 'rm -f "$BODY_FILE"' EXIT

printf 'Esperando la API en %s\n' "$BASE_URL"
ready=false
for attempt in {1..60}; do
  if curl -fsS -o /dev/null "$BASE_URL/api/v1/trainers/$ASH/pokemons/team" 2>/dev/null; then
    ready=true
    break
  fi
  sleep 1
done
if [[ "$ready" != true ]]; then
  printf 'La API no respondió dentro de 60 segundos.\n' >&2
  exit 1
fi

request() {
  local expected_status="$1"
  shift
  local actual_status
  actual_status="$(curl -sS -o "$BODY_FILE" -w '%{http_code}' "$@")"
  if [[ "$actual_status" != "$expected_status" ]]; then
    printf 'Esperaba HTTP %s y recibí %s\n' "$expected_status" "$actual_status" >&2
    cat "$BODY_FILE" >&2
    exit 1
  fi
}

assert_json() {
  python3 - "$BODY_FILE" "$1" "$2" <<'PY'
import json
import re
import sys

with open(sys.argv[1], encoding="utf-8") as response_file:
    value = json.load(response_file)
path = sys.argv[2]
expected_text = sys.argv[3]
if path == "length":
    actual = len(value)
else:
    for key, index in re.findall(r"\[(\d+)\]|([A-Za-z_][A-Za-z_0-9]*)", path):
        value = value[int(key)] if key else value[index]
    actual = value
if expected_text.startswith("s:"):
    expected = expected_text[2:]
else:
    expected = json.loads(expected_text)
if actual != expected:
    print(f"JSON mismatch at {path}: expected {expected!r}, got {actual!r}", file=sys.stderr)
    sys.exit(1)
PY
}

printf '1. Equipo y baúl vacíos; colección de Misty aislada\n'
request 200 "$BASE_URL/api/v1/trainers/$ASH/pokemons/team"
assert_json 'length' '0'
request 200 "$BASE_URL/api/v1/trainers/$ASH/pokemons/box"
assert_json 'length' '0'
request 200 "$BASE_URL/api/v1/trainers/$MISTY/pokemons/team"
assert_json 'length' '0'

printf '2. Payload de captura inválido -> 400\n'
request 400 -X POST "$BASE_URL/api/v1/trainers/$ASH/pokemons" \
  -H 'Content-Type: application/json' -d '{}'

CAPTURE_JSON='{
  "speciesId":25,
  "abilityId":9,
  "individualValues":{"HP":1,"ATTACK":1,"DEFENSE":1,"SPECIAL_ATTACK":1,"SPECIAL_DEFENSE":1,"SPEED":1},
  "effortValues":{"HP":0,"ATTACK":0,"DEFENSE":0,"SPECIAL_ATTACK":0,"SPECIAL_DEFENSE":0,"SPEED":0},
  "nature":"HARDY",
  "gender":"MALE",
  "shiny":false,
  "originalTrainerId":"11111111-1111-4111-8111-111111111111",
  "pokeballId":4,
  "initialLevel":5,
  "originLocationId":1,
  "moveIds":[]
}'

printf '3. Siete capturas: seis al equipo y una al baúl\n'
POKEMON_IDS=()
for number in {1..7}; do
  request 201 -X POST "$BASE_URL/api/v1/trainers/$ASH/pokemons" \
    -H 'Content-Type: application/json' -d "$CAPTURE_JSON"
  assert_json '.speciesId' '25'
  POKEMON_IDS+=("$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["id"])' "$BODY_FILE")")
  if [[ "$number" -le 6 ]]; then
    assert_json '.location' 's:ACTIVE_TEAM'
    assert_json '.slot' "$((number - 1))"
  else
    assert_json '.location' 's:BOX'
    assert_json '.slot' '0'
  fi
done

request 200 "$BASE_URL/api/v1/trainers/$ASH/pokemons/team"
assert_json 'length' '6'
assert_json '.[0].speciesName' 's:pikachu'
assert_json '.[0].individualValues.HP' '1'
assert_json '.[0].nature' 's:HARDY'
request 200 "$BASE_URL/api/v1/trainers/$ASH/pokemons/box"
assert_json 'length' '1'
assert_json '.[0].id' "s:${POKEMON_IDS[6]}"
assert_json '.[0].location' 's:BOX'

printf '4. Detalle individual y consultas con UUID malformado\n'
request 200 "$BASE_URL/api/v1/trainers/$ASH/pokemons/${POKEMON_IDS[0]}"
assert_json '.id' "s:${POKEMON_IDS[0]}"
assert_json '.speciesName' 's:pikachu'
assert_json '.initialLevel' '5'
request 400 "$BASE_URL/api/v1/trainers/invalid/pokemons/team"
request 400 "$BASE_URL/api/v1/trainers/invalid/pokemons/box"
request 400 "$BASE_URL/api/v1/trainers/$ASH/pokemons/not-a-uuid"
request 404 "$BASE_URL/api/v1/trainers/$ASH/pokemons/00000000-0000-4000-8000-000000000000"
request 404 "$BASE_URL/api/v1/trainers/$MISTY/pokemons/${POKEMON_IDS[0]}"

printf '5. Traslado con equipo lleno -> 400; UUID desconocido/malformado -> 404/400\n'
request 400 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/${POKEMON_IDS[6]}/location" \
  -H 'Content-Type: application/json' -d '{"location":"ACTIVE_TEAM"}'
assert_json '.error' 's:Storage is full: ACTIVE_TEAM'
request 404 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/00000000-0000-4000-8000-000000000000/location" \
  -H 'Content-Type: application/json' -d '{"location":"BOX"}'
request 400 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/not-a-uuid/location" \
  -H 'Content-Type: application/json' -d '{"location":"BOX"}'
request 400 -X PATCH "$BASE_URL/api/v1/trainers/invalid/pokemons/${POKEMON_IDS[0]}/location" \
  -H 'Content-Type: application/json' -d '{"location":"BOX"}'

printf '6. Payloads de traslado inválidos -> 400\n'
for invalid_body in '{}' '{"location":null}' '{"location":"UNKNOWN"}' 'null' '{'; do
  request 400 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/${POKEMON_IDS[0]}/location" \
    -H 'Content-Type: application/json' -d "$invalid_body"
done

printf '7. Traslado en ambos sentidos, primer slot libre y ubicación repetida -> 200/400\n'
request 200 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/${POKEMON_IDS[0]}/location" \
  -H 'Content-Type: application/json' -d '{"location":"BOX"}'
assert_json '.id' "s:${POKEMON_IDS[0]}"
assert_json '.location' 's:BOX'
assert_json '.slot' '1'
request 200 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/${POKEMON_IDS[6]}/location" \
  -H 'Content-Type: application/json' -d '{"location":"ACTIVE_TEAM"}'
assert_json '.id' "s:${POKEMON_IDS[6]}"
assert_json '.location' 's:ACTIVE_TEAM'
assert_json '.slot' '0'
request 400 -X PATCH "$BASE_URL/api/v1/trainers/$ASH/pokemons/${POKEMON_IDS[6]}/location" \
  -H 'Content-Type: application/json' -d '{"location":"ACTIVE_TEAM"}'
assert_json '.error' 's:Pokemon is already in ACTIVE_TEAM'

printf '8. Completar baúl y capturar con ambas ubicaciones llenas -> 400\n'
for number in {1..29}; do
  request 201 -X POST "$BASE_URL/api/v1/trainers/$ASH/pokemons" \
    -H 'Content-Type: application/json' -d "$CAPTURE_JSON"
  assert_json '.location' 's:BOX'
done
request 400 -X POST "$BASE_URL/api/v1/trainers/$ASH/pokemons" \
  -H 'Content-Type: application/json' -d "$CAPTURE_JSON"
assert_json '.error' 's:Storage is full: BOX'

printf 'OK: escenarios HTTP de captura, equipo, baúl, detalle y traslado cotejados.\n'
