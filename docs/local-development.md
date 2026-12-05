# Local Development

This guide covers the practical local workflow. The formal system description is in the [documentation index](index.md).

## Prerequisites

- Git
- Docker Desktop on Windows/macOS, or Docker Engine and the Docker Compose plugin on Linux
- At least 4 GB of memory available to Docker
- `curl` for API checks

Verify the tools:

```bash
docker --version
docker compose version
git --version
```

## Get the source

```bash
git clone https://github.com/Imovato/backend.git
cd backend
git switch develop
git switch -c feature/my-change
```

## Configure the local environment

```bash
cp .env.local.example .env.local
docker compose --env-file .env.local -f docker-compose.local.yml config
```

The example values are for local development only. Do not use them in AWS. `.env.local` is ignored by Git.

## Start the stack

```bash
docker compose --env-file .env.local -f docker-compose.local.yml up -d --build
docker compose --env-file .env.local -f docker-compose.local.yml ps
docker compose --env-file .env.local -f docker-compose.local.yml logs -f gateway
```

The first build downloads Maven dependencies and may take several minutes. Press `Ctrl+C` to leave the log stream without stopping containers.

## Verify the environment

The Gateway is the normal entry point:

```bash
curl -i http://localhost:8080/cadastral/accommodations
```

Auxiliary interfaces:

- Eureka: <http://localhost:8761>
- RabbitMQ management: <http://localhost:15672>
- PostgreSQL: `localhost:5432`, database configured in `.env.local`

For the endpoint inventory and authorization behavior, see [API documentation](api-documentation.md).

## Logs and rebuilds

```bash
docker compose --env-file .env.local -f docker-compose.local.yml logs -f cadastral
docker compose --env-file .env.local -f docker-compose.local.yml restart gateway
docker compose --env-file .env.local -f docker-compose.local.yml up -d --build cadastral gateway
```

## Stop and clean up

Stop without deleting local data:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml down
```

To delete the local PostgreSQL, RabbitMQ, and upload data:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml down
rm -rf .local-data
```

The second command is destructive for local data. Initialization SQL runs again only when a new PostgreSQL data directory is created.
