# Desenvolvimento local

Este é o caminho recomendado para estudar e alterar o backend. O Docker executa as dependências e compila os serviços dentro das próprias imagens; não é necessário instalar Java ou Maven na máquina para o primeiro teste.

## 1. Instalar os pré-requisitos

- Git;
- Docker Desktop no Windows/macOS ou Docker Engine e Docker Compose plugin no Linux;
- pelo menos 4 GB de memória disponíveis para o Docker;
- `curl` para testar a API.

No Windows, habilite WSL2 quando o Docker Desktop solicitar. Depois confirme:

```bash
docker --version
docker compose version
git --version
```

## 2. Baixar o código

```bash
git clone https://github.com/Imovato/backend.git
cd backend
git switch develop
```

O ambiente local acompanha a branch `develop`, usada para desenvolvimento. Para criar uma alteração, crie uma branch própria a partir dela:

```bash
git switch -c feature/minha-alteracao
```

## 3. Criar a configuração local

```bash
cp .env.local.example .env.local
```

Os valores do exemplo são apenas para a máquina local. Não use essas credenciais na AWS. O arquivo `.env.local` é ignorado pelo Git.

Antes de iniciar, valide a expansão das variáveis:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml config
```

## 4. Subir o ambiente

```bash
docker compose --env-file .env.local -f docker-compose.local.yml up -d --build
docker compose --env-file .env.local -f docker-compose.local.yml ps
```

Na primeira execução, o Maven baixa dependências e pode levar alguns minutos. Aguarde os serviços terminarem de iniciar:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml logs -f gateway
```

Pressione `Ctrl+C` para sair dos logs; isso não para os containers.

## 5. Testar

O ponto de entrada é o Gateway:

```bash
curl -i http://localhost:8080/cadastral/accommodations
```

Interfaces auxiliares:

- Eureka: <http://localhost:8761>
- RabbitMQ: <http://localhost:15672> (use the credentials configured in `.env.local`)
- PostgreSQL: `localhost:5432`, banco `transacional` (use the credentials configured in `.env.local`)

Para carregar os 20 imóveis fictícios voltados a estudantes da UNIPAMPA:

```bash
BASE_URL=http://localhost bash deploy/seed-demo-data.sh
```

O script precisa ser executado na raiz do repositório e usa as imagens existentes em `cadastral/uploads`.

## 6. Ver logs e reconstruir um serviço

```bash
docker compose --env-file .env.local -f docker-compose.local.yml logs -f cadastral
docker compose --env-file .env.local -f docker-compose.local.yml restart gateway
docker compose --env-file .env.local -f docker-compose.local.yml up -d --build cadastral gateway
```

## 7. Parar e limpar

Parar sem apagar os dados locais:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml down
```

Apagar também o banco, o RabbitMQ e os uploads locais:

```bash
docker compose --env-file .env.local -f docker-compose.local.yml down
rm -rf .local-data
```

O segundo comando é destrutivo para os dados locais. Na próxima inicialização, o SQL de `docker/postgres/init` criará novamente os schemas.
