# Temporary EC2 Test Workflow

This procedure uses the normal feat/modernization branch on EC2. Detached HEADs and manually supplied SHAs are not required.

## Update the source

~~~bash
cd /opt/imovato/app
git status --short
git fetch origin feat/modernization
git checkout feat/modernization
git pull --ff-only origin feat/modernization
git log -1 --oneline
~~~

If git status --short shows changes, preserve and review them before updating.

## Rebuild an affected service

~~~bash
docker compose --env-file .env -f docker-compose.prod.yml build --no-cache SERVICE
docker compose --env-file .env -f docker-compose.prod.yml up -d --force-recreate SERVICE
~~~

Replace SERVICE with cadastral, discovery, gateway, or transacional. Rebuild all affected services when shared configuration changes.

## Validate the deployed version

Use recent logs so older failures are not mistaken for the current result:

~~~bash
docker compose --env-file .env -f docker-compose.prod.yml ps
docker compose --env-file .env -f docker-compose.prod.yml logs --since=2m SERVICE
~~~

An Up 1 second status may indicate a restart loop. Confirm that the service remains up for several minutes.

Do not run docker compose down for an ordinary update or docker system prune during testing; old images support rollback.

## Collaboration cycle

~~~text
focused commit -> push branch -> checkout and pull on EC2 -> rebuild service
-> recent logs -> diagnose the next result
~~~

When reading logs, first verify the deployed branch/commit, then find the first Caused by or APPLICATION FAILED TO START. Separate fatal errors from non-fatal warnings and record each related correction in its own commit.
