# Imovato Backend

Imovato is an educational MVP that helps UNIPAMPA students find accommodation and share rent with colleagues.

The formal AS-IS reverse-engineering documentation is indexed at [docs/index.md](docs/index.md). It contains the system overview, requirements, architecture, domain model, API inventory, data architecture, deployment model, traceability matrix, and PlantUML sources.

## Operational guides

- [Local development](docs/local-development.md)
- [Demonstration data and seeding](docs/data-and-seeding.md)
- [Troubleshooting](docs/troubleshooting.md)
- [AWS deployment](docs/aws-deployment.md)
- [Deployment procedures](deploy/README.md)

## Quick start

```bash
git clone https://github.com/Imovato/backend.git
cd backend
git switch develop
cp .env.local.example .env.local
docker compose --env-file .env.local -f docker-compose.local.yml up -d --build
curl http://localhost:8080/cadastral/accommodations
```

Use the Gateway at `http://localhost:8080`. Eureka is available at `http://localhost:8761` and RabbitMQ management at `http://localhost:15672` when running locally.

To load demonstration data:

```bash
BASE_URL=http://localhost bash deploy/seed-demo-data.sh
```

## Contribution and safety

Read the [architecture documentation](docs/software-architecture.md) before changing service contracts. Keep changes focused, run the relevant validation, and document database, messaging, configuration, and testing impacts in the pull request.

Never commit environment files, passwords, JWT secrets, tokens, or real personal data. Seed addresses, users, and properties are fictional and are not real rental offers.
