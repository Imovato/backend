<p align="center">
  <h1 align="center">🏠 Imovato</h1>
</p>

Back-end do Imovato, uma plataforma de aluguel de imóveis, com Spring Boot 3 e Java 21.

# Arquitetura

O sistema é um **serviço de negócio único, o `transacional`**, mais dois serviços de infraestrutura:

| Serviço | Papel | Porta local |
|---|---|---|
| `transacional` | API de negócio: autenticação (JWT), usuários, acomodações e imagens, reservas, convites para dividir o aluguel, check-in e cancelamento automático de reservas sem pagamento. Banco: PostgreSQL | `5858` (e `5757`, porta antiga do `cadastral`, durante a transição) |
| `gateway` | Ponto de entrada opcional, com rotas automáticas por nome de serviço no Eureka | `5959` |
| `discovery` | Registro de serviços (Eureka) | `8761` |
| `cadastral` | **Serviço em desativação.** Seus endpoints e regras foram migrados para o `transacional`. Segue no repositório, parado, para uma eventual reversão | `5757` (somente no perfil `rollback`) |

A migração do `cadastral` para o `transacional` está documentada em [`transacional/tasks/prd-migracao-cadastral-para-transacional/`](transacional/tasks/prd-migracao-cadastral-para-transacional/) (PRD, TechSpec e tarefas), com análise de apoio em [`transacional/docs/`](transacional/docs/). O procedimento da virada e da reversão está em [`transacional/docs/plano-de-virada-e-reversao.md`](transacional/docs/plano-de-virada-e-reversao.md).

# Execução local

Pré-requisito: Docker. Para rodar os testes e compilar fora do Docker, **JDK 21** (o Lombok usado não compila com JDK 25).

```bash
cp .env.example .env      # preencha os administradores iniciais; os demais valores têm padrão de desenvolvimento
docker compose up -d --build
```

Sobem o PostgreSQL e o `transacional`. O schema é criado e versionado pelo Flyway, e os administradores do `.env` são criados na primeira inicialização.

| Item | Endereço |
|---|---|
| API | http://localhost:5858 (também http://localhost:5757) |
| Documentação da API (Swagger) | http://localhost:5858/swagger-ui.html |
| PostgreSQL | `localhost:5432`, banco `transacional`, usuário e senha `imovato` |

Variáveis de ambiente do `transacional` (todas documentadas em [`.env.example`](.env.example)):

| Variável | Para quê |
|---|---|
| `ADMIN1..4_USERNAME`, `_PASSWORD`, `_EMAIL` | Administradores criados se ainda não existirem. Um administrador com variáveis parciais impede a subida; sem nenhuma variável, é ignorado |
| `JWT_SECRET`, `JWT_EXPIRATION_MS` | Segredo e validade (padrão 4 h) dos tokens. Usar o mesmo segredo do `cadastral` mantém válidos os tokens já emitidos |
| `CLOUDINARY_URL` | Upload de imagens. O padrão é um placeholder: o app sobe, mas o envio de imagens só funciona com a URL real |
| `RESERVA_CANCELAMENTO_HABILITADO`, `..._INTERVALO_MS`, `..._ATRASO_INICIAL_MS` | Agendador que cancela reservas sem pagamento e libera a acomodação |

# Reversão (perfil `rollback`)

`cadastral`, MongoDB e RabbitMQ não sobem por padrão. Para recolocá-los:

```bash
docker compose stop transacional
docker compose --profile rollback up -d mongo rabbitmq cadastral
```

O volume `mongo-data` é preservado. Detalhes, critérios e limites (escritas feitas depois da virada não voltam sozinhas) no plano de virada.

# Testes

```bash
cd transacional && mvn verify                         # unidade e integração (Testcontainers: exige Docker); cobertura mínima de 80%
cd transacional/tools/migracao-mongo && mvn verify    # utilitário de migração
```

Paridade de contrato entre os serviços: [`transacional/tools/contrato/`](transacional/tools/contrato/) (coleção executável, baseline do `cadastral` e [comparativo](transacional/tools/contrato/comparativo.md)).

# Migração de dados

[`transacional/tools/migracao-mongo/`](transacional/tools/migracao-mongo/) é o utilitário de execução única que copia usuários e acomodações do MongoDB para o PostgreSQL (simulação, carga, verificação e restrições). O README dele traz o procedimento.

# Tecnologias

| Tecnologia | Versão |
|---|---|
| Java | 21 |
| Spring Boot | 3.4.2 |
| PostgreSQL | 16 |
| Flyway | gerenciado pelo Spring Boot |
| Spring Security + JWT (jjwt) | 0.9.1 |
| Cloudinary | upload de imagens |
| Netflix Eureka / Spring Cloud Gateway | `discovery` e `gateway` |
| MongoDB 7, RabbitMQ 3.13 | apenas no perfil `rollback` e como origem da migração |

# Front-End

O front-end está em outro repositório: **[GitHub](https://github.com/RP-IV-GP2/front-web)**. Ele chama os serviços diretamente pelas portas acima; durante a transição a porta `5757` continua respondendo.
