# EC2 MVP deployment

This deployment runs the complete backend on one EC2 instance with Docker Compose.
Only the Gateway is published on port 80. RabbitMQ, Eureka, Cadastral, and Transacional
stay on the private Compose network; PostgreSQL is provided by RDS.

## First deployment

1. Launch an Ubuntu EC2 instance with at least 4 GiB RAM, an encrypted gp3 EBS volume,
   and an Elastic IP. Allow TCP 80 from the internet and TCP 22 only from your IP.
2. Connect to the instance and install Git:

   ```bash
   sudo apt-get update
   sudo apt-get install -y git
   ```

3. Clone this repository and run the bootstrap script:

   ```bash
   sudo mkdir -p /opt/imovato
   sudo chown "$USER":"$USER" /opt/imovato
   git clone --branch feat/aws-gambiarra --single-branch \
     https://github.com/Imovato/backend.git /opt/imovato/app
   cd /opt/imovato/app
   REPOSITORY_URL=https://github.com/Imovato/backend.git \
   REPOSITORY_BRANCH=feat/aws-gambiarra \
     bash deploy/ec2-bootstrap.sh
   ```

   The script installs Docker, creates the persistent directories, and creates
   `/opt/imovato/app/.env` from `.env.example`.

4. Reconnect to the instance so the Docker group membership takes effect, then edit
   `/opt/imovato/app/.env` and replace every placeholder with a strong value.
5. Create the two PostgreSQL schemas on RDS:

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

6. Start the stack:

   ```bash
   cd /opt/imovato/app
   docker compose --env-file .env -f docker-compose.prod.yml up -d --build
   docker compose --env-file .env -f docker-compose.prod.yml ps
   ```

The API is then available at `http://<elastic-ip>/` through the Gateway.

## Updates and operations

```bash
bash deploy/update.sh
docker compose --env-file .env -f docker-compose.prod.yml logs -f gateway
docker compose --env-file .env -f docker-compose.prod.yml restart cadastral
```

Uploads are stored at `/opt/imovato/data/uploads`. Both services use PostgreSQL on
the RDS endpoint configured in `.env`, with separate `cadastral` and `transacional`
schemas. RabbitMQ data remains under `/opt/imovato/data`. RDS backups/snapshots and
EBS persistence are not substitutes for an application recovery procedure.
