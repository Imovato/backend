# EC2 MVP deployment

This deployment runs the complete backend on one EC2 instance with Docker Compose.
Only the Gateway is published on port 80. MongoDB, MySQL, RabbitMQ, Eureka, Cadastral,
and Transacional stay on the private Compose network.

## First deployment

1. Launch an Ubuntu EC2 instance with at least 4 GiB RAM, an encrypted gp3 EBS volume,
   and an Elastic IP. Allow TCP 80 from the internet and TCP 22 only from your IP.
2. Connect to the instance and run:

   ```bash
   REPOSITORY_URL=https://github.com/<organization>/<repository>.git \
     bash deploy/ec2-bootstrap.sh
   ```

3. Edit `/opt/imovato/app/.env` and replace every placeholder with a strong value.
4. Start the stack:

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

Uploads are stored at `/opt/imovato/data/uploads`. Database and RabbitMQ data are
stored under `/opt/imovato/data`. Back up this directory and use database-native dumps
before destructive maintenance. EBS is persistent storage, but it is not a substitute
for backups.
