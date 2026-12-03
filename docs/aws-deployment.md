# Implantação na AWS

O procedimento completo está em [`deploy/README.md`](../deploy/README.md). Este resumo explica a ordem:

1. Crie uma EC2 Ubuntu, Elastic IP e Security Group com TCP 80 público e TCP 22 apenas para o seu IP.
2. Crie um RDS PostgreSQL na mesma VPC da EC2, sem acesso público, liberando TCP 5432 somente para o Security Group da EC2.
3. Na EC2, clone a branch `feat/aws-gambiarra` e execute `deploy/ec2-bootstrap.sh`.
4. Preencha `/opt/imovato/app/.env` com endpoint, usuário, senha e banco do RDS.
5. Crie os schemas `cadastral` e `transacional` no RDS.
6. Suba `docker-compose.prod.yml` e valide com `docker compose ps` e `curl`.
7. Execute o seed usando o Elastic IP.

Nunca coloque senha do RDS, segredo JWT ou chave SSH no Git. O RDS deve permanecer privado. Antes de reduzir ou alterar a EC2, faça snapshot do volume EBS e mantenha swap/monitoramento conforme explicado em `deploy/README.md`.

Para acessar um RDS privado a partir do seu computador, use um túnel SSH pela EC2:

```bash
ssh -i ~/imovato-mvp-key.pem -N \
  -L 5433:imovato-postgres.xxxxxx.us-east-1.rds.amazonaws.com:5432 \
  ubuntu@SEU_ELASTIC_IP
```

Depois conecte um cliente PostgreSQL em `localhost:5433`. O túnel permanece ativo enquanto essa sessão SSH estiver aberta.
