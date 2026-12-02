# Coleção de contrato

Verifica, endpoint a endpoint, que o serviço responde como o `cadastral` respondia antes da migração. Serve de baseline (E2E-01 da TechSpec) e de prova de paridade na virada.

## Arquivos

| Arquivo | Função |
|---|---|
| `contrato.mjs` | Coleção: 53 verificações sobre `/auth`, `/users`, `/accommodations`, `/accommodations/search` e `/images` |
| `cloudinary-stub.mjs` | Servidor local que imita o Cloudinary (devolve uma URL por upload) |
| `openapi-cadastral.json` | OpenAPI do `cadastral` exportado de `/v3/api-docs` |
| `resultado-cadastral.json` | Resultado do baseline medido contra o `cadastral` |
| `resultado-transacional.json` | Gerado ao executar contra o `transacional` (não versionar) |

Requisitos: Node 18 ou superior (usa `fetch` e `FormData` nativos) e Docker para subir o `cadastral`. Não há dependências npm.

## Executar contra o cadastral (baseline)

Use uma pilha isolada, porque a coleção cria usuários e acomodações.

```bash
docker network create contrato-net
docker run -d --name contrato-mongo --network contrato-net mongo:7
docker run -d --name contrato-rabbit --network contrato-net \
  -e RABBITMQ_DEFAULT_USER=imovato -e RABBITMQ_DEFAULT_PASS=imovato rabbitmq:3.13-management-alpine

STUB_PORTA=3020 node cloudinary-stub.mjs &

docker run -d --name contrato-cadastral --network contrato-net --env-file ../../../.env -p 3010:8080 \
  -e SPRING_PROFILES_ACTIVE=local -e MONGODB_URI=mongodb://contrato-mongo:27017/imovato \
  -e RABBIT_HOST=contrato-rabbit -e RABBIT_USER=imovato -e RABBIT_PASSWORD=imovato \
  -e JWT_SECRET=<segredo-de-desenvolvimento> -e UPLOADS_DIR=/data/uploads/ \
  -e "CLOUDINARY_URL=cloudinary://k:s@stub?upload_prefix=http://host.docker.internal:3020" \
  backend-cadastral

set -a; . ../../../.env; set +a
node contrato.mjs http://localhost:3010 cadastral
```

`JWT_SECRET` precisa ter valor: no `.env` ele fica vazio e o `docker-compose.yml` o sobrescreve. Use o valor de desenvolvimento do compose.

## Executar contra o transacional

```bash
ADMIN1_EMAIL=... ADMIN1_PASSWORD=... node contrato.mjs http://localhost:<porta> transacional
```

O segundo argumento ativa as diferenças esperadas, e as divergências que ele aceita aparecem como `desvioEsperado` em `resultado-transacional.json`. O processo sai com código 0 quando tudo confere e 1 quando alguma verificação falha.

## Diferenças esperadas (TechSpec, decisões D7, D8 e D11)

| Verificação | cadastral | transacional | Motivo |
|---|---|---|---|
| Email, username ou CPF duplicado; tipo administrador; casa duplicada | 401 | 400 com `ErrorResponse` | D8 |
| `GET /users/{id}` inexistente | 401 | 404 | D8 |
| `PUT` e `DELETE` de acomodação alheia | 401 | 403 | D8 |
| `PUT /accommodations/{id}` sem `images` | `imagesUrls` vazio | imagens mantidas | D7 |
| `PUT /accommodations/{id}` de uma casa sem mudar o endereço | 401 (a validação enxerga a própria casa) | 200 (a duplicidade só é reavaliada se o endereço mudar) | D11 |

O `cadastral` responde 401, e não 500 ou 403, nesses casos: o redirecionamento do Spring para `/error` é protegido e perde a autenticação. O mesmo vale para acesso negado por `@PreAuthorize` (hóspede em `GET /users`, usuário em `GET /users/{id}` de outro), que continua 401 no transacional, por usar a mesma cadeia de segurança.

## Limpeza

```bash
docker rm -f contrato-cadastral contrato-mongo contrato-rabbit
docker network rm contrato-net
```

Encerre também o processo do `cloudinary-stub.mjs`.
