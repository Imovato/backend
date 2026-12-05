# Troubleshooting

## Compose variables are empty

Always provide the environment file explicitly:

~~~bash
docker compose --env-file .env.local -f docker-compose.local.yml config
~~~

On AWS, use .env instead of .env.local. Warnings such as POSTGRES_HOST variable is not set usually mean the environment file was omitted or the variable is missing.

## database does not exist

POSTGRES_DB must name an existing RDS database. Locally, PostgreSQL creates the configured database on first initialization. On RDS, create it through the console or connect to the administrative postgres database and run CREATE DATABASE transacional; as appropriate.

## PostgreSQL authentication errors

Check the endpoint, port, database, username, and password. Error 28P01 usually indicates an incorrect username or password. For RDS, verify that the security group permits TCP 5432 from the EC2 security group.

## Missing schema

~~~sql
CREATE SCHEMA IF NOT EXISTS cadastral;
CREATE SCHEMA IF NOT EXISTS transacional;
~~~

For local initialization changes, remove .local-data/postgres before restarting Compose; initialization scripts run only when the data directory is first created.

## Container restarts or the API returns 502/503

~~~bash
docker compose --env-file .env.local -f docker-compose.local.yml ps
docker compose --env-file .env.local -f docker-compose.local.yml logs --tail=200 cadastral
docker compose --env-file .env.local -f docker-compose.local.yml logs --tail=200 transacional
~~~

Wait for Eureka, PostgreSQL, and RabbitMQ to become healthy. A 404 may indicate an incorrect route; a 401 generally means that the route requires a token. Consult the [API inventory](api-documentation.md) and [known limitations](known-limitations.md) for implementation-specific behavior.

## EC2 memory pressure

Check free -h, docker stats, and dmesg | tail. A t3.small with swap is suitable only for a lightly loaded MVP; temporarily use a larger instance if the host experiences out-of-memory events.

## Images do not appear

Confirm that the file exists in the configured upload directory and that the directory is mounted into the Cadastral container. On AWS, verify /opt/imovato/data/uploads. Do not remove that directory without a backup.
