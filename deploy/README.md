# MVP Deployment to EC2

For local development, read [the local development guide](../docs/local-development.md). This file describes the AWS procedure.

The deployment runs the backend in Docker Compose on one EC2 instance. Only the Gateway is published on port 80. RabbitMQ, Eureka, Cadastral, and Transacional remain on the private Compose network; PostgreSQL is provided by RDS.

## First deployment

1. Create an Ubuntu EC2 instance with at least 4 GiB RAM, an encrypted gp3 EBS volume, and an Elastic IP. Allow TCP 80 publicly and TCP 22 only from the operator’s IP.
2. Connect and install Git:

   ~~~bash
   sudo apt-get update
   sudo apt-get install -y git
   ~~~

3. Clone the repository and run bootstrap:

   ~~~bash
   sudo mkdir -p /opt/imovato
   sudo chown "$USER":"$USER" /opt/imovato
   export REPOSITORY_URL=https://github.com/Imovato/backend.git
   export REPOSITORY_BRANCH="main"
   git clone --branch "$REPOSITORY_BRANCH" --single-branch \
     "$REPOSITORY_URL" /opt/imovato/app
   cd /opt/imovato/app
   REPOSITORY_URL="$REPOSITORY_URL" REPOSITORY_BRANCH="$REPOSITORY_BRANCH" \
     bash deploy/ec2-bootstrap.sh
   ~~~

4. Reconnect to apply Docker group membership and edit /opt/imovato/app/.env, replacing every placeholder with a strong value.
5. Create the PostgreSQL schemas in RDS:

   ~~~bash
   sudo apt-get install -y postgresql-client
   psql --host "$POSTGRES_HOST" --port 5432 \
     --username "$POSTGRES_USER" --dbname "$POSTGRES_DB"
   ~~~

   ~~~sql
   CREATE SCHEMA IF NOT EXISTS cadastral AUTHORIZATION imovato_admin;
   CREATE SCHEMA IF NOT EXISTS transacional AUTHORIZATION imovato_admin;
   \q
   ~~~

   Load variables first with set -a; source .env; set +a.

6. Start and inspect the stack:

   ~~~bash
   cd /opt/imovato/app
   docker compose --env-file .env -f docker-compose.prod.yml up -d --build
   docker compose --env-file .env -f docker-compose.prod.yml ps
   ~~~

   Compose starts db-migrations first. On the first deployment it baselines the existing database at Flyway version 0; later deployments apply new versioned SQL files.

The API is then available at http://<elastic-ip>/ through the Gateway.

## Updates and operation

~~~bash
bash deploy/update.sh
docker compose --env-file .env -f docker-compose.prod.yml logs -f gateway
docker compose --env-file .env -f docker-compose.prod.yml restart cadastral
~~~

Check migration status after updates:

~~~bash
docker compose --env-file .env -f docker-compose.prod.yml ps db-migrations
docker compose --env-file .env -f docker-compose.prod.yml logs db-migrations
~~~

If a migration fails, application services remain blocked by their service_completed_successfully dependency. Do not bypass the migration container or restore ddl-auto: update; inspect the failed migration, take an RDS snapshot, correct the migration, and deploy again.

Uploads are stored at /opt/imovato/data/uploads, and RabbitMQ data at /opt/imovato/data. RDS snapshots and EBS persistence are not substitutes for a tested recovery procedure.
