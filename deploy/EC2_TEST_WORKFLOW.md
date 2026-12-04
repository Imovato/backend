# Fluxo de teste temporário na EC2

Este procedimento usa a branch normal `feat/modernization` na EC2. Não é necessário usar
commit detached, `git switch --detach` ou informar SHA manualmente.

## Atualizar o código

Na EC2:

```bash
cd /opt/imovato/app
git status --short
git fetch origin feat/modernization
git checkout feat/modernization
git pull --ff-only origin feat/modernization
git log -1 --oneline
```

Se `git status --short` mostrar alterações, preserve-as e revise-as antes de atualizar.

## Reconstruir o serviço alterado

Reconstrua somente o serviço afetado:

```bash
docker compose --env-file .env -f docker-compose.prod.yml build --no-cache SERVICE
docker compose --env-file .env -f docker-compose.prod.yml up -d --force-recreate SERVICE
```

Substitua `SERVICE` por `cadastral`, `discovery`, `gateway` ou `transacional`.
Se uma configuração compartilhada mudou, reconstrua todos os serviços afetados.

## Validar a versão atual

Use logs recentes para não confundir falhas antigas com o resultado atual:

```bash
docker compose --env-file .env -f docker-compose.prod.yml ps
docker compose --env-file .env -f docker-compose.prod.yml logs --since=2m SERVICE
```

`Up 1 second` pode indicar um loop de reinicialização. Confirme que o serviço permanece `Up`
por alguns minutos.

Não use `docker compose down` em uma atualização comum e não execute `docker system prune`
durante o teste; as imagens antigas ajudam no rollback.

## Ciclo de colaboração

```text
commit focado -> push da branch -> checkout e pull na EC2 -> rebuild do serviço
-> logs recentes -> diagnóstico do próximo resultado
```

Ao analisar logs, primeiro verifique a branch/commit implantado, depois identifique o primeiro
`Caused by` ou `APPLICATION FAILED TO START`. Diferencie erros fatais de avisos não fatais e
registre cada correção relacionada em um commit separado.
