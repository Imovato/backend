# Arquitetura do MVP

```text
Cliente / aplicativo -> Gateway :8080 (AWS :80) -> Eureka :8761
                                                   |-> cadastral :5757
                                                   |-> transacional :5858

                 cadastral/transacional <-> RabbitMQ
                 cadastral/transacional <-> PostgreSQL
                 cadastral -> uploads locais (.local-data ou EBS da EC2)
```

## Serviços

- `discovery`: registra os serviços e permite que o Gateway os localize.
- `gateway`: única entrada HTTP recomendada para o cliente; em produção publica a porta 80.
- `cadastral`: usuários, autenticação e cadastro/consulta de imóveis.
- `transacional`: operações transacionais do domínio.
- RabbitMQ: transporte de eventos entre os serviços.
- PostgreSQL: banco relacional com os schemas `cadastral` e `transacional`.

O Gateway descobre os serviços pelo Eureka. Por isso, um container de negócio precisa receber as credenciais e o endereço do `discovery`; não se deve apontar o aplicativo diretamente para `localhost` dentro de outro container.

## Dados e arquivos

Cada serviço possui seu schema lógico. O Hibernate cria/atualiza as tabelas conforme a configuração do serviço. O PostgreSQL local é descartável e fica em `.local-data/postgres`; na AWS o PostgreSQL fica no RDS.

As imagens são recebidas pelo Cadastral e gravadas em `APP_UPLOADS_DIR`. No local, esse diretório é montado em `.local-data/uploads`. Na EC2, é montado em `/opt/imovato/data/uploads`, portanto o arquivo fica no volume EBS da máquina.

## Diferença entre os Compose

`docker-compose.local.yml` inclui PostgreSQL e RabbitMQ para qualquer aluno executar o sistema sem uma conta AWS. `docker-compose.prod.yml` mantém o RabbitMQ na EC2, usa PostgreSQL no RDS e publica apenas o Gateway.
