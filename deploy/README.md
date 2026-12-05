# Implantação do MVP na EC2

Para começar pelo ambiente local, leia [`../docs/local-development.md`](../docs/local-development.md). Este arquivo é o roteiro da implantação AWS.

Esta implantação executa o backend completo em uma EC2 com Docker Compose. Apenas o
Gateway é publicado na porta 80. RabbitMQ, Eureka, Cadastral e Transacional ficam na
rede privada do Compose; PostgreSQL é fornecido pelo RDS.

## Primeira implantação

1. Crie uma EC2 Ubuntu com pelo menos 4 GiB de RAM, volume EBS gp3 criptografado e
   Elastic IP. Libere TCP 80 para a internet e TCP 22 somente para o seu IP.
2. Conecte-se à instância e instale o Git:

   ```bash
   sudo apt-get update
   sudo apt-get install -y git
   ```

3. Clone este repositório e execute o bootstrap:

   ```bash
   sudo mkdir -p /opt/imovato
   sudo chown "$USER":"$USER" /opt/imovato
   export REPOSITORY_URL=https://github.com/Imovato/backend.git
   export REPOSITORY_BRANCH="main"
   git clone --branch "$REPOSITORY_BRANCH" --single-branch \
     "$REPOSITORY_URL" /opt/imovato/app
   cd /opt/imovato/app
   REPOSITORY_URL="$REPOSITORY_URL" REPOSITORY_BRANCH="$REPOSITORY_BRANCH" \
     bash deploy/ec2-bootstrap.sh
   ```

   O script instala Docker, cria os diretórios persistentes e cria
   `/opt/imovato/app/.env` a partir de `.env.example`.

4. Reconecte-se para aplicar o grupo Docker e edite `/opt/imovato/app/.env`,
   substituindo todos os placeholders por valores fortes.
5. Crie os dois schemas PostgreSQL no RDS:

   ```bash
   sudo apt-get install -y postgresql-client
   psql --host "$POSTGRES_HOST" --port 5432 \
     --username "$POSTGRES_USER" --dbname "$POSTGRES_DB"
   ```

   ```sql
   CREATE SCHEMA IF NOT EXISTS cadastral AUTHORIZATION imovato_admin;
   CREATE SCHEMA IF NOT EXISTS transacional AUTHORIZATION imovato_admin;
   \q
   ```

   Load the variables first with `set -a; source .env; set +a`.

6. Suba a stack:

   ```bash
   cd /opt/imovato/app
   docker compose --env-file .env -f docker-compose.prod.yml up -d --build
   docker compose --env-file .env -f docker-compose.prod.yml ps
   ```

   Compose starts the one-shot `db-migrations` service first. On the first
   deployment it baselines the existing non-empty RDS database at Flyway
   version `0`; subsequent deployments apply only new versioned SQL files.

Depois, a API estará disponível em `http://<elastic-ip>/` pelo Gateway.

## Atualizações e operação

```bash
bash deploy/update.sh
docker compose --env-file .env -f docker-compose.prod.yml logs -f gateway
docker compose --env-file .env -f docker-compose.prod.yml restart cadastral
```

Check migration status after an update:

```bash
docker compose --env-file .env -f docker-compose.prod.yml ps db-migrations
docker compose --env-file .env -f docker-compose.prod.yml logs db-migrations
```

If a migration fails, the application services remain blocked by their
`service_completed_successfully` dependency. Do not bypass the migration
container or restore `ddl-auto: update`; inspect the failed migration, take an
RDS snapshot, correct the migration, and deploy again.

As imagens ficam em `/opt/imovato/data/uploads`. Os dois serviços usam PostgreSQL no
endpoint RDS configurado em `.env`, com os schemas `cadastral` e `transacional`.
Os dados do RabbitMQ ficam em `/opt/imovato/data`. Backups/snapshots do RDS e a
persistência do EBS não substituem um procedimento de recuperação testado.

Para custos e redução da instância, faça snapshot do EBS, confirme swap e observe
`free -h`/`docker stats` antes de mudar o tipo. Consulte também
[`../docs/troubleshooting.md`](../docs/troubleshooting.md).
