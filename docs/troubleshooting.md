# Problemas comuns

## Variáveis aparecem vazias no Compose

Use sempre o arquivo de ambiente explicitamente:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml config
```

Na AWS, use `.env` no lugar de `.env.local`. Avisos como `POSTGRES_HOST variable is not set` indicam que o `--env-file` foi omitido ou que a variável não existe.

## `database does not exist`

`POSTGRES_DB` precisa ser um banco já criado no RDS. No local, o container cria `transacional` na primeira inicialização. No RDS, crie o banco pelo console ou conecte no banco administrativo `postgres` e execute `CREATE DATABASE transacional;`.

## Erro de autenticação PostgreSQL

Confira endpoint, porta, banco, usuário e senha. Um erro `28P01` geralmente é senha/usuário incorreto. Também verifique se o Security Group do RDS permite 5432 vindo do Security Group da EC2.

## Schema inexistente

```sql
CREATE SCHEMA IF NOT EXISTS cadastral;
CREATE SCHEMA IF NOT EXISTS transacional;
```

No local, ao alterar o SQL de inicialização, remova `.local-data/postgres` e suba o Compose novamente; scripts de init só rodam na primeira criação do volume.

## Container reinicia ou a API retorna 502/503

```bash
docker compose --env-file .env.local -f docker-compose.local.yml ps
docker compose --env-file .env.local -f docker-compose.local.yml logs --tail=200 cadastral
docker compose --env-file .env.local -f docker-compose.local.yml logs --tail=200 transacional
```

Espere Eureka, PostgreSQL e RabbitMQ ficarem saudáveis. Um `404` pode ser rota incorreta; um `401` normalmente significa que a rota exige token.

## EC2 sem memória

Confira `free -h`, `docker stats` e `dmesg | tail`. A configuração `t3.small` com swap é adequada apenas para o MVP com pouca carga; considere voltar temporariamente para `t3.medium` se houver OOM (Out Of Memory).

## Imagem não aparece

Confirme que o arquivo está em `cadastral/uploads` antes do seed local e que `/opt/imovato/data/uploads` existe e está montado no container Cadastral na AWS. Não apague esse diretório sem backup.
