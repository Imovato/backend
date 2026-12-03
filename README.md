# Imovato Backend

Backend do Imovato, um MVP para estudantes encontrarem moradia e compartilharem aluguel com colegas da UNIPAMPA.

Este README é o ponto de entrada. O caminho recomendado é:

1. [Rodar localmente](docs/local-development.md)
2. [Entender a arquitetura](docs/architecture.md)
3. [Conhecer dados e seed](docs/data-and-seeding.md)
4. [Consultar problemas comuns](docs/troubleshooting.md)
5. [Implantar na AWS](docs/aws-deployment.md)

## Para quem é este projeto

O repositório foi organizado para ser usado por alunos em etapas iniciais do desenvolvimento. Não é necessário conhecer tudo antes de começar, mas ajuda ter conhecimento básico de:

- terminal e comandos de navegação;
- Git e GitHub;
- HTTP, JSON e APIs REST;
- Java, Maven e noções de Spring Boot;
- Docker e Docker Compose;
- SQL e PostgreSQL;
- conceitos básicos de redes e AWS para a implantação.

Os documentos explicam os comandos e os motivos das decisões. Quando aparecer um termo novo, consulte o [glossário de troubleshooting](docs/troubleshooting.md) ou pesquise a tecnologia indicada.

## Estado atual do MVP

O ambiente principal possui quatro serviços Spring:

- `discovery`: registro dos serviços com Eureka;
- `gateway`: porta de entrada HTTP;
- `cadastral`: usuários, autenticação e imóveis;
- `transacional`: operações transacionais do domínio.

RabbitMQ é usado para comunicação entre serviços. PostgreSQL é o banco compartilhado do MVP, com os schemas `cadastral` e `transacional`. As imagens dos imóveis ficam em armazenamento local: no desenvolvimento, em `.local-data/uploads`; na EC2, em `/opt/imovato/data/uploads`.

Este é um MVP educacional. Ele ainda não substitui uma arquitetura de produção: há uma única EC2, o Gateway é publicado diretamente, as imagens não usam S3 e as credenciais devem ser tratadas com cuidado.

## Início rápido local

Pré-requisitos: Docker Desktop (Windows/macOS) ou Docker Engine + Compose plugin (Linux), Git e pelo menos 4 GB de memória disponíveis para o Docker.

```bash
git clone https://github.com/Imovato/backend.git
cd backend
git switch feat/aws-gambiarra
cp .env.local.example .env.local
docker compose --env-file .env.local -f docker-compose.local.yml up -d --build
curl http://localhost:8080/cadastral/accommodations
```

O tutorial completo, incluindo logs, seed, parada e limpeza, está em [docs/local-development.md](docs/local-development.md).

## API e portas

Durante o desenvolvimento, use o Gateway em `http://localhost:8080`. Não é necessário acessar cada serviço diretamente. O Eureka fica em `http://localhost:8761` e o painel do RabbitMQ em `http://localhost:15672`.

O endpoint de listagem de imóveis é:

```bash
curl http://localhost:8080/cadastral/accommodations
```

Para criar os dados fictícios de demonstração:

```bash
BASE_URL=http://localhost bash deploy/seed-demo-data.sh
```

Veja os usuários de demonstração e as regras do seed em [docs/data-and-seeding.md](docs/data-and-seeding.md).

## Como contribuir

Leia a arquitetura antes de alterar contratos entre serviços. Faça mudanças pequenas, rode a validação local e descreva no Pull Request:

- o problema resolvido;
- como testar;
- alterações de banco, filas ou variáveis de ambiente;
- limitações conhecidas.

Nunca publique `.env`, senhas, tokens JWT ou dados reais. Use os arquivos `.example` como modelo.

## Licença e responsabilidade

O projeto é utilizado para fins educacionais e de prototipação. Endereços, usuários e imóveis criados pelo seed são fictícios e não devem ser tratados como ofertas reais de aluguel.
