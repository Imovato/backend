# Especificação técnica

PRD: [`prd.md`](./prd.md) · Análise de apoio: [`docs/analise-migracao-cadastral-para-transacional.md`](../../docs/analise-migracao-cadastral-para-transacional.md)

## Resumo

O `transacional` absorve usuários, autenticação, acomodações e imagens do `cadastral`, passando a ser o único serviço de negócio e o dono do banco PostgreSQL. As entidades `Accommodation` e `User`, hoje projeções mínimas alimentadas por RabbitMQ, são ampliadas para o modelo completo. As classes que existiam só para sincronizar os dois serviços (`AccommodationClient`, `AccommodationStatusSender`, `AccommodationReceiver`, `UserReceiver`, `RabbitConfig`) são removidas. O status da acomodação passa a mudar na mesma transação da reserva, protegido por lock pessimista.

O código portado mantém a convenção atual do `transacional` (inglês, pacotes `resources`/`entities`/`service/impl`), conforme decisão registrada em "Principais decisões". Os caminhos, métodos, permissões, códigos de status e nomes de campos JSON do `cadastral` são preservados. O schema passa a ser versionado por Flyway, com `ddl-auto: validate`. A migração de dados do MongoDB é um utilitário de execução única, fora da aplicação, executado em ensaio antes da virada.

## Arquitetura do sistema

### Visão dos componentes

**Novos (portados do `cadastral`)**

| Componente | Pacote (`com.example.rent`) | Função |
|---|---|---|
| `AuthResource` | `resources` | `POST /auth` |
| `UserResource` | `resources` | CRUD de usuários |
| `AccommodationResource` | `resources` | CRUD, busca e consulta de acomodações |
| `ImageResource` | `resources` | `POST /images` |
| `UserServiceImpl` (ampliado) | `service/impl` | Regras de usuário (existe, hoje só `findById`) |
| `AccommodationServiceImpl` (ampliado) | `service/impl` | Regras de acomodação, busca, soft delete |
| `ImageService` | `service` | Upload no Cloudinary |
| `AccommodationSpecs` | `repository/specification` | Filtros da busca como `Specification<Accommodation>` |
| `AccommodationFormParser` | `utils` | Converte o campo multipart `dados` em DTO (compartilhado por POST e PUT) |
| `AccommodationMapper`, `UserMapper` | `mapper` | Entidade ↔ DTO (MapStruct, já usado no cadastral) |
| `ValidationsSignup` + 4 validações | `validations/signup` | username, email, CPF únicos; bloqueio de administrador |
| `ValidationsRegisterAccommodation` + 1 validação | `validations/accommodation` | Casa duplicada por CEP e número |
| `UserDetailsServiceImpl` | `config/security` | Carrega usuário por email |
| `CloudinaryConfig` | `config` | Bean `Cloudinary` |
| `AdminSeedRunner` | `config` | Cria os 4 administradores se ausentes (substitui `MongoScriptInitializer`) |
| Migrations Flyway | `resources/db/migration` | Schema versionado |
| Utilitário de migração Mongo → Postgres | módulo/pasta `tools/migracao-mongo` (fora do JAR da aplicação) | Carga única de dados |

**Modificados**

| Componente | Mudança |
|---|---|
| `Accommodation`, `User` (`entities`) | Ampliados com os campos do cadastral; `price` passa a `BigDecimal` |
| `BookingServiceImpl` / `InviteServiceImpl` | Sem `AccommodationClient` nem `AccommodationStatusSender`; lock pessimista; status na transação |
| `CancelamentoReservaScheduler` | Passa a ser ativado e a liberar a acomodação |
| `JwtProvider` | Ganha `generateJwtToken` |
| `UserDatailsImpl` | Ganha construtor a partir de `User` (com senha e username) |
| `SecurityConfig` | Rotas públicas, `AuthenticationManager`, provider por `UserDetailsServiceImpl` |
| `RestExceptionHandler` | Handlers para as exceções portadas |
| `BookingMapper`, `ReservedPropertyDto` | Usam `AccommodationDto` (entidade → DTO) no lugar de `AccommodationDetailsDto` |
| `pom.xml` | Adiciona Flyway, Cloudinary, MapStruct, JaCoCo `check`; remove `spring-boot-starter-amqp` ao final |
| `application*.yml` | Remove Rabbit e `external.accommodation`; adiciona `ead.auth.jwtExpirationMs`, multipart, Cloudinary, Flyway |
| `docker-compose.yml` (raiz) | Remove `cadastral`, `mongo`, volumes e `CADASTRAL_URL`; adiciona variáveis do transacional |

**Removidos:** `AccommodationClient`, `RestClientConfig` (se sem outro uso), `AccommodationStatusSender`, `AccommodationReceiver`, `UserReceiver`, `RabbitConfig`, `AccommodationDto`/`UserDto`/`AccommodationStatusUpdateDto` (mensagens), `AccommodationDetailsDto` (substituído), `AccommodationService.changeStatusForRented` se sem uso.

**Fluxo de dados**

```text
Front ─HTTP─► Resource ─► Service ─► Repository ─► PostgreSQL
                              │
                              └─► ImageService ─► Cloudinary
Reserva:  createBooking (@Transactional)
            └─ accommodationRepository.buscarParaReserva(id)  [FOR UPDATE]
            └─ valida status/capacidade ─► grava Booking ─► accommodation.status = BOOKING
```

## Design de implementação

### Principais interfaces

```text
AccommodationService
  save(accommodation, images) -> Accommodation
  update(id, dados, images) -> Accommodation
  findByFilters(filtro) -> List<Accommodation>
  delete(id) -> void                         // soft delete: status = UNAVAILABLE
  validateAuthorizationUser(accommodation)   // dono ou ADMIN, senão SecurityException

UserService
  save(user) -> User
  findById(id) -> Optional<User>             // lança ResourceNotFoundException se ausente
  isOwnerOrAdmin(user) -> void               // senão AccessDeniedException

AccommodationRepository extends JpaRepository<Accommodation,String>, JpaSpecificationExecutor<Accommodation>
  @Lock(PESSIMISTIC_WRITE) findByIdForUpdate(id) -> Optional<Accommodation>
  existsByZipCodeAndStreetNumber(zipCode, number) -> boolean
```

### Modelos de dados

#### `accommodation` — tabela (ampliada)

| Coluna | Tipo | Nulo | Observação |
|---|---|---|---|
| `id` | `varchar(36)` PK | não | Preserva o ObjectId do Mongo; novos ids são UUID |
| `title` | `varchar(255)` | não | |
| `description` | `text` | não | |
| `price` | `numeric(12,2)` | não | Era `double precision` |
| `status` | `varchar(20)` | não | `AVAILABLE`, `BOOKING`, `RENTED`, `UNAVAILABLE` |
| `max_occupancy` | `integer` | não | Campo Java `guestCapacity` mapeado via `@Column(name)`, para não alterar o código de reservas |
| `room_count`, `bathroom_count`, `street_number` | `integer` | não | |
| `allows_pets`, `allows_children`, `is_shared_hosting`, `is_authorized_announcement` | `boolean` | não | Padrão `false` |
| `type` | `varchar(20)` | não | `APARTMENT`, `HOUSE` |
| `city`, `state`, `neighborhood`, `address`, `zip_code` | `varchar` | `neighborhood`/`address`/`zip_code` podem ser nulos | |
| `image_count` | `integer` | não | Padrão 0 |
| `host_id` | `varchar(36)` FK → `users.id` | não | |
| `version` | `bigint` | não | Reservado; o lock é pessimista, mas a coluna evita recriar a tabela se a decisão mudar |

**Tabela `accommodation_images`:** `accommodation_id` (FK), `position` (`integer`), `url` (`text`); PK (`accommodation_id`, `position`).

**Índices:** `idx_accommodation_search (status, city, state, type)`, `idx_accommodation_price (price)`, `uq_house_address` único parcial em (`zip_code`, `street_number`) `WHERE type = 'HOUSE'`.

#### `users` — tabela (ampliada)

| Coluna | Tipo | Nulo | Observação |
|---|---|---|---|
| `id` | `varchar(36)` PK | não | Preserva ids e `admin-1..4` |
| `user_name` | `varchar(100)` único | não | |
| `email` | `varchar(255)` único | não | |
| `cpf` | `varchar(14)` único | sim | Administradores do seed não têm CPF; único ignora nulos |
| `name` | `varchar(255)` | sim | Idem |
| `password` | `varchar(100)` | não | Hash BCrypt, copiado sem alterar |
| `user_type` | `varchar(30)` | não | Já existe; `ROLE_HOST`, `ROLE_GUEST`, `ROLE_ADMINISTRATOR` |
| `stats` | `varchar(20)` | não | `AVAILABLE`, `UNAVAILABLE` |
| `creation_date`, `last_update_date` | `timestamp` | sim | UTC |

A tabela de roles e o `@DBRef` deixam de existir: a authority é `user_type`. O token carrega o claim `roles` com esse valor.

```sql
CREATE UNIQUE INDEX uq_house_address
  ON accommodation (zip_code, street_number) WHERE type = 'HOUSE';
```

#### `AccommodationDto` — resposta de acomodação (contrato inalterado)

| Campo | Tipo | Obrigatório | Descrição |
|---|---|---|---|
| `id` | `String` | sim | |
| `title`, `description`, `city`, `state` | `String` | sim | |
| `neighborhood`, `address` | `String` | não | |
| `codAddress` | `String` | não | Coluna `zip_code` |
| `price` | `BigDecimal` | sim | |
| `streetNumber` | `int` | sim | |
| `imageQuantity` | `Integer` | sim | |
| `accommodationType` | `APARTMENT`\|`HOUSE` | sim | Coluna `type` |
| `maxOccupancy`, `roomCount`, `bathroomCount` | `Integer` | sim | |
| `allowsPets`, `isSharedHosting` | `Boolean` | sim | |
| `imagesUrls` | `List<String>` | não | |

```text
{
  "id": "68826b3f16ab226cd91043bc",
  "title": "Apartamento moderno no centro",
  "neighborhood": "Centro Histórico",
  "codAddress": "90010-000",
  "city": "Porto Alegre",
  "description": "Apartamento bem iluminado, com 3 quartos e cozinha equipada.",
  "address": "Rua dos Andradas",
  "state": "RS",
  "price": 2500.00,
  "streetNumber": 123,
  "imageQuantity": 3,
  "accommodationType": "APARTMENT",
  "maxOccupancy": 4,
  "roomCount": 2,
  "bathroomCount": 1,
  "allowsPets": true,
  "isSharedHosting": false,
  "imagesUrls": ["https://res.cloudinary.com/.../1.jpg"]
}
```

> O contrato não expõe `hostId` nem `stats`. Isso se mantém.

`AccommodationRequestDto` (corpo do campo `dados`) tem os mesmos campos, sem `id`.

#### `UserDto` — entrada de cadastro e atualização

| Campo | Tipo | Obrigatório | Descrição |
|---|---|---|---|
| `email`, `name`, `userName`, `cpf`, `password` | `String` | sim | |
| `type` | `ROLE_HOST`\|`ROLE_GUEST`\|`ROLE_ADMINISTRATOR` | sim | Administrador é rejeitado no cadastro |
| `role`, `phone`, `address` | `String` | não | Aceitos e ignorados (parity com o cadastral) |

```text
{
  "email": "ana@exemplo.com", "name": "Ana Souza", "userName": "ana.souza",
  "cpf": "123.456.789-09", "password": "senha-segura", "role": "GUEST", "type": "ROLE_GUEST"
}
```

#### `LoginDto`, `JwtDto`

```text
POST /auth   { "email": "ana@exemplo.com", "password": "senha-segura" }
200          { "token": "eyJhbGciOiJIUzUxMiJ9...", "userId": "68826b3f...", "type": "Bearer" }
```

#### Token JWT (compatibilidade obrigatória)

| Item | Valor |
|---|---|
| Algoritmo | HS512, `signWith(SignatureAlgorithm.HS512, jwtSecret)` com a **string** do segredo, exatamente como o cadastral (jjwt 0.9.1, mesma versão nos dois) |
| `sub` | id do usuário |
| Claim `roles` | authority única (ex.: `ROLE_GUEST`) |
| Expiração | `ead.auth.jwtExpirationMs` = 14400000 |
| Segredo | `JWT_SECRET`, o mesmo do cadastral |

#### `ErrorResponse` — envelope de erro (contrato do cadastral)

| Campo | Tipo | Descrição |
|---|---|---|
| `message` | `String` | Mensagem em português |
| `timestamp` | `LocalDateTime` | Momento do erro |

```text
{ "message": "Acomodação não encontrada para o ID fornecido.", "timestamp": "2026-12-01T10:15:30" }
```

### Endpoints da API

#### Visão geral

| Método | Rota | Perfis | Descrição |
|---|---|---|---|
| POST | `/auth` | público | Login |
| POST | `/users` | público | Cadastro |
| GET | `/users` | ADMIN | Lista paginada |
| GET | `/users/email/{email}` | ADMIN, HOST, GUEST | Busca por email |
| GET | `/users/{id}` | ADMIN, HOST, GUEST | Busca por id (dono ou ADMIN) |
| PUT | `/users/{id}` | ADMIN, HOST, GUEST | Atualiza (dono ou ADMIN) |
| DELETE | `/users/{id}` | ADMIN, HOST, GUEST | Soft delete (dono ou ADMIN) |
| POST | `/accommodations` | ADMIN, HOST | Cria (multipart) |
| PUT | `/accommodations/{id}` | ADMIN, HOST | Atualiza (dono ou ADMIN) |
| DELETE | `/accommodations/{id}` | ADMIN, HOST | Soft delete (dono ou ADMIN) |
| GET | `/accommodations` | público | Lista todas |
| GET | `/accommodations/{id}` | público | Detalhe |
| GET | `/accommodations/search` | público | Busca com filtros |
| POST | `/images` | autenticado | Upload de imagens |

O endpoint `GET /accommodations/images/{id}/{filename}` **não** é migrado (ver PRD, fora do escopo).

Todos os caminhos, perfis e corpos acima são idênticos aos do cadastral e foram congelados nos testes de contrato (TI-01 a TI-12). Abaixo estão os comportamentos que exigem especificação.

---

#### `POST /auth`

| Status | Corpo | Quando |
|---|---|---|
| `200` | `JwtDto` | Email e senha corretos |
| `401` | vazio | Qualquer falha de autenticação ou exceção inesperada (usuário `UNAVAILABLE` autentica normalmente, como no cadastral) |

> O corpo do 401 é vazio, como no cadastral. A falha é registrada com `log`, sem `System.out`.

---

#### `POST /users`

| Status | Corpo | Quando |
|---|---|---|
| `201` | vazio | Cadastro válido |
| `400` | `ErrorResponse` | Username, email ou CPF já cadastrado; tipo administrador |

Mensagens preservadas: `Username is already taken!`, `Email is already registered!`, `CPF is already registered!`, `Não é permitido criar usuários com perfil ADMINISTRATOR.`.
O serviço grava `password` com BCrypt, `stats = AVAILABLE`, `creation_date` e `last_update_date` em UTC.

> **Desvio do cadastral:** hoje `ValidateRegisterException` não tem tratador e, como o redirecionamento para `/error` é protegido, a resposta é **401 sem corpo útil** (medido no baseline da tarefa 1.0). O transacional passa a responder 400 com `ErrorResponse`. É um desvio de status, não de mensagem. Ver "Principais decisões".

---

#### `GET /users`, `GET|PUT|DELETE /users/{id}`, `GET /users/email/{email}`

| Status | Corpo | Quando |
|---|---|---|
| `200` | `User` / `Page<User>` / texto `"Usuário deletado!"` | Sucesso |
| `403` | texto `Você não pode executar essa ação` | `PUT` com `type` diferente do atual |
| `401` | vazio | Não é dono nem ADMIN (`AccessDeniedException` de `@PreAuthorize`/serviço; o cadastral responde 401, e não 403, pelo mesmo motivo) |
| `404` | texto `Usuário não encontrado para esse email!` (por email) ou `ErrorResponse` (por id) | Usuário inexistente |

> A resposta mantém o formato atual, que devolve a entidade com o hash de senha. Isso é consequência da decisão do PRD de migrar sem correções de segurança e fica registrado como risco R1.
> `GET /users` mantém paginação default `size=3`.

---

#### `POST /accommodations` e `PUT /accommodations/{id}`

**Corpo (multipart):** `dados` (JSON como string, com aspas e escapes toleráveis, como hoje) e `images` (`PUT`: opcional).

| Status | Corpo | Quando |
|---|---|---|
| `201` + `Location: /accommodations/{id}` | `AccommodationDto` | Criada |
| `200` | `AccommodationDto` | Atualizada |
| `400` | `ErrorResponse` | Casa duplicada (mesmo CEP e número) ou falha ao atualizar |
| `403` | `ErrorResponse` | Não é dono nem ADMIN (`SecurityException`, desvio D8; hoje 401) |
| `404` | `ErrorResponse` | `Acomodação não encontrada para o ID fornecido. Atualização não realizada.` |

`accommodationType` é convertido para maiúsculas antes da desserialização. `hostId` = usuário autenticado, `status = AVAILABLE`. O limite multipart é 10MB.

> **Atualização sem `images`:** o cadastral apaga a lista de imagens ao editar sem enviar arquivos (`setImagesUrls(lista vazia)`). O transacional **mantém** as imagens existentes. Desvio justificado em "Principais decisões".

---

#### `DELETE /accommodations/{id}`

`204` sem corpo. `404 ErrorResponse` com `Acomodação não encontrada para o ID fornecido. Exclusão não realizada.`. Soft delete: `status = UNAVAILABLE`.

---

#### `GET /accommodations`, `GET /accommodations/{id}`

`GET /accommodations` devolve todas, **inclusive** `UNAVAILABLE`, como hoje. `200 []` quando vazio. `GET /{id}` devolve `404 ErrorResponse` com `Acomodação não encontrada para o ID fornecido.`.

---

#### `GET /accommodations/search`

**Parâmetros de consulta (todos opcionais)**

| Parâmetro | Tipo | Regras |
|---|---|---|
| `city`, `state`, `neighborhood` | `String` | Igualdade exata, ignorado se em branco |
| `priceMin`, `priceMax` | `BigDecimal` | `price >= priceMin` e `price <= priceMax` |
| `price` | `BigDecimal` | Alias legado: usado como `priceMax` se `priceMax` ausente |
| `accommodationType` | `String` | Maiúsculas; valor inválido devolve `200 []` |
| `maxOccupancyMin` | `Integer` | `max_occupancy >= valor` |
| `allowsPets`, `allowsChildren`, `isSharedHosting` | `Boolean` | Igualdade |

Sempre aplica `status = AVAILABLE`. Quando há filtro de preço, acomodações sem preço são excluídas (preço é `NOT NULL`, então o caso deixa de existir no banco, e o teste de regressão se mantém no nível da `Specification`). A ordenação é por `id`, para resultado estável.

| Status | Corpo | Quando |
|---|---|---|
| `200` | `List<AccommodationDto>` | Sempre, inclusive vazia |

```http
GET /accommodations/search?city=Porto%20Alegre&priceMax=3000&accommodationType=apartment
```

```text
[ { "id": "68826b3f16ab226cd91043bc", "city": "Porto Alegre", "price": 2500.00, "accommodationType": "APARTMENT" } ]
```

---

#### `POST /images`

`200 List<String>` com as URLs do Cloudinary (pasta `imovato/accommodations`). Lista vazia ou nula: `IllegalArgumentException("Envie ao menos uma imagem.")`, que passa a responder `400 ErrorResponse`. Falha do Cloudinary: `RuntimeException`, sem tratador, como hoje (401 pelo redirecionamento para `/error`).

### Tratamento de erros

`RestExceptionHandler` ganha:

| Exceção | HTTP | Corpo |
|---|---|---|
| `ValidateRegisterException` | 400 | `ErrorResponse` |
| `ResourceNotFoundException` | 404 | `ErrorResponse` |
| `SecurityException` (acesso de acomodação alheia) | 403 | `ErrorResponse` |
| `IllegalArgumentException` (upload) | 400 | `ErrorResponse` |

`AccessDeniedException` continua tratado pelo Spring Security (403). Os handlers existentes do transacional (`Invite*`, `BadRequest`, validação) não mudam.

### Regras de reserva alteradas

| Regra | Hoje | Depois |
|---|---|---|
| Buscar acomodação na reserva | `findById` + fallback HTTP para capacidade | `findByIdForUpdate` (lock); capacidade vem da coluna |
| Criar reserva | Grava, publica `UNAVAILABLE` por fila | Grava e define `BOOKING` na mesma `@Transactional` |
| Cancelar reserva | Publica `AVAILABLE`; o status local da acomodação **não** muda | Define `AVAILABLE` na mesma `@Transactional` |
| Pagamento/check-in | `RENTED` (já local) | Sem mudança |
| Detalhes da acomodação em `getReservedPropertiesByUser` e convites | `AccommodationClient`, `null` se falhar | Mapper a partir da entidade; acomodação inexistente gera `404` explícito |
| `isColiving` | `isSharedHosting` ou tipo `"COLIVING"` | Só `isSharedHosting` (o enum não tem `COLIVING`) |
| Agendador | `@Scheduled` sem gatilho e sem `@EnableScheduling` (**não executa**) | `@EnableScheduling`; `@Scheduled(fixedDelayString = "${reserva.cancelamento.intervalo-ms:60000}")`; cancela e define `AVAILABLE`; `@Transactional`; `log.info` no lugar de `System.out` |

## Pontos de integração

| Integração | Uso | Autenticação | Falha |
|---|---|---|---|
| Cloudinary | Upload de imagens | `CLOUDINARY_URL` (variável de ambiente) | `RuntimeException` sem tratador, como hoje; sem retry |
| PostgreSQL | Persistência | `DB_URL`, `DB_USER`, `DB_PASSWORD` | Sobe com falha explícita |

Deixam de existir: RabbitMQ entre os serviços e a chamada HTTP `transacional → cadastral`. O RabbitMQ sai do `docker-compose.yml` e do `pom.xml` quando nenhum outro uso restar (verificação na fase 4).

**Variáveis de ambiente novas no `transacional`:** `CLOUDINARY_URL`, `ADMIN1..4_USERNAME/PASSWORD/EMAIL`, `JWT_EXPIRATION_MS` (padrão 14400000), `RESERVA_CANCELAMENTO_INTERVALO_MS`. Documentar em `.env.example` (exigido pelas rules).

## Abordagem de testes

Cobertura mínima de 80% de linhas (JaCoCo) verificada em `mvn verify`, com regra `check` a ser adicionada ao `pom.xml` (hoje só existe `report`). Testes em `src/test/java`, espelhando o pacote, nomes de método em português descrevendo o comportamento (`deveLancarExcecaoQuandoUsuarioNaoExiste`), um conceito por teste, Mockito só para o que é externo (Cloudinary) e repositórios nos testes unitários de serviço.

Os testes portados do `cadastral` entram no pacote equivalente do `transacional`, adaptados de Mongo para JPA.

### Testes de unidade

| ID | Nome do caso de teste | Critérios de aceitação | Resultado esperado |
|----|-----------------------|------------------------|--------------------|
| TU-01 | `deveGerarTokenComSubjectIRolesEExpiracaoDe4Horas` | CA-01 | Token com `sub`, `roles` e `exp` = emissão + 14400000 |
| TU-02 | `deveAceitarTokenGeradoPeloCadastral` | CA-02 | `validateToken` verdadeiro para token HS512 fixo gerado com o mesmo segredo (fixture) |
| TU-03 | `deveRejeitarTokenExpiradoOuComAssinaturaInvalida` | CA-02 | `validateToken` falso |
| TU-04 | `deveLancarExcecaoQuandoEmailJaCadastrado`, `...CpfJaCadastrado`, `...UsernameEmUso` | CA-03 | `ValidateRegisterException` com a mensagem original |
| TU-05 | `deveLancarExcecaoQuandoTipoForAdministrador` | CA-03 | `ValidateRegisterException` |
| TU-06 | `deveSalvarUsuarioComSenhaCriptografadaEStatusDisponivel` | CA-04 | Hash BCrypt, `stats=AVAILABLE`, datas UTC |
| TU-07 | `devePermitirDonoOuAdministradorENegarOutroUsuario` | CA-05 | `AccessDeniedException` para terceiros |
| TU-08 | `deveNegarAtualizacaoQuandoTipoForAlterado` | CA-06 | Resposta 403 no controlador |
| TU-09 | `deveDesativarUsuarioSemRemoverRegistro` | CA-05 | `stats=UNAVAILABLE`, registro mantido |
| TU-10 | `deveCriarAcomodacaoDisponivelComAnfitriaoLogado` | CA-07 | `hostId` do token, `status=AVAILABLE` |
| TU-11 | `deveRejeitarCasaComMesmoCepENumero`, `devePermitirApartamentoNoMesmoEndereco` | CA-08 | `ValidateRegisterException` só para `HOUSE` |
| TU-12 | `deveNegarEdicaoDeAcomodacaoDeOutroAnfitriao`, `devePermitirAdministrador` | CA-09 | `SecurityException` / sucesso |
| TU-13 | `deveManterImagensQuandoAtualizacaoNaoEnviarArquivos` | CA-07, CA-09 | Lista de imagens preservada |
| TU-14 | `deveConverterTipoDeAcomodacaoParaMaiusculas`, `deveTratarJsonComAspasEEscapes` | CA-07 | DTO correto a partir de `dados` |
| TU-15 | `deveFiltrarPorPrecoMinimoEMaximoInclusive` e demais filtros (porta de `AccommodationServiceFilterTest` / `AccommodationRepositoryFilterTest`) | CA-10 | Só os itens esperados |
| TU-16 | `deveUsarParametroPriceComoPrecoMaximo`, `deveRetornarListaVaziaParaTipoInvalido` | CA-10 | Alias aplicado; `[]` |
| TU-17 | `deveMarcarReservaComoBookingNaMesmaTransacao` | CA-11 | `accommodation.status=BOOKING` |
| TU-18 | `deveLiberarAcomodacaoAoCancelarReserva` | CA-11 | `AVAILABLE` |
| TU-19 | `deveLiberarAcomodacaoEmReservasExpiradasNoAgendador` | CA-11 | Reserva `CANCELED`, acomodação `AVAILABLE`, só as vencidas |
| TU-20 | `deveRecusarReservaDeAcomodacaoEmBookingOuRented` | CA-12 | `RuntimeException` de indisponibilidade |
| TU-21 | `deveLancarNaoEncontradoQuandoAcomodacaoDaReservaNaoExistir` | CA-14 | Erro explícito 404 |
| TU-22 | Testes existentes do transacional (`BookingServiceImplInviteTest`, `BookingServiceImplGuestCountTest`, `RentServiceImplTest`, `RentControllerTest`) adaptados à remoção do `AccommodationClient` | CA-13 | Mesmos resultados de antes |
| TU-23 | `deveCriarAdministradoresQuandoNaoExistirem`, `naoDeveDuplicarNaSegundaExecucao`, `deveFalharQuandoVariavelAusente` | CA-15 | Idempotente; falha clara |
| TU-24 | `deveMapearEntidadeParaDtoSemHostIdENemStats` (`AccommodationMapper`) | CA-18 | Campos exatos do contrato |

### Testes de integração

Usam PostgreSQL real via Testcontainers (a imagem `postgres:16-alpine` já é a do `docker-compose.yml`), com Flyway aplicando as migrations. Exigem Docker no ambiente de CI e local. Suíte executada com `mvn verify`; classes com sufixo `IntegracaoTeste`.

| ID | Nome do caso de teste | Critérios de aceitação | Resultado esperado |
|----|-----------------------|------------------------|--------------------|
| TI-01 | `loginRetorna200ComTokenEId` / `401PorSenhaErrada` | CA-01 | Contrato de `/auth` |
| TI-02 | `tokenEmitidoPeloCadastralAutenticaEmEndpointProtegido` | CA-02 | 200 com fixture de token |
| TI-03 | `cadastroRetorna201SemCorpoELoginFunciona` | CA-04 | 201 e login |
| TI-04 | `cadastroDuplicadoRetorna400ComMensagem` | CA-03 | Mensagens preservadas |
| TI-05 | `permissoesDeUsuarioPorPerfil` | CA-05, CA-06 | 403 para lista de hóspede e para terceiros |
| TI-06 | `criarAcomodacaoRetorna201ComLocation` (Cloudinary mockado) | CA-07 | Corpo e `Location` |
| TI-07 | `indiceUnicoImpedeCasaDuplicada` | CA-08 | Violação do índice parcial |
| TI-08 | `edicaoEExclusaoRespeitamDono` | CA-09 | 403/204 |
| TI-09 | `buscaCombinandoTodosOsFiltros` | CA-10 | Resultado e `status=AVAILABLE` |
| TI-10 | `reservaRemoveDaBuscaECancelamentoDevolve` | CA-11 | Busca reflete o status imediatamente |
| TI-11 | `duasReservasSimultaneasApenasUmaAceita` (duas threads, `CountDownLatch`) | CA-12 | Uma `201`, outra recusada |
| TI-12 | `fluxoReservarPagarCheckinCancelar` e `fluxoConviteConvidarResponder` | CA-13 | Mesmos resultados |
| TI-13 | `semAcomodacaoRetorna404NosConvites` | CA-14 | 404 explícito |
| TI-14 | `seedCriaAdministradoresENaoDuplica` | CA-15 | Idempotência no banco |
| TI-15 | `flywayAplicaDoZeroEApartirDoSchemaAtual` | CA-19 | Schema válido (`ddl-auto: validate`) nos dois caminhos |
| TI-16 | `aplicacaoSobeSemRabbitNemMongo` | CA-19 | Contexto carrega sem esses serviços |

### Testes E2E

Verificação de paridade em ambiente de ensaio, **não** automatizada na pipeline.

| ID | Nome do caso de teste | Critérios de aceitação | Resultado esperado |
|----|-----------------------|------------------------|--------------------|
| E2E-01 | `contratoDosEndpointsContraCadastralEContraTransacional` | CA-18 | A mesma coleção (OpenAPI do cadastral congelado, executada por script) passa nos dois serviços |
| E2E-02 | `migracaoEmCopiaDosDadosReais` | CA-16, CA-17 | Contagens batem, FKs válidas, login de cada perfil, relatório de divergências zerado |
| E2E-03 | `rollbackParaCadastral` | CA-20 | Cadastral e Mongo sobem inalterados e atendem a coleção de E2E-01 |

## Sequenciamento do desenvolvimento

### Ordem de construção

1. **Contrato congelado (fase 0).** Exportar o OpenAPI do cadastral e escrever a coleção de contrato (E2E-01). Sem isso não há como provar paridade.
2. **Flyway e schema.** Gerar o `V1__baseline.sql` a partir do schema atual do transacional (`pg_dump --schema-only`), usar `baseline-on-migrate` em bancos existentes e `V2__cadastral.sql` com as ampliações. `ddl-auto: validate`. Bloqueia todo o resto.
3. **Entidades e repositórios ampliados**, enums unificados, `price` para `BigDecimal` (revisar `BookingMapper` e cálculo de `shareAmount` dos convites).
4. **Segurança e usuários:** `JwtProvider.generateJwtToken`, `UserDetailsServiceImpl`, `AuthResource`, `UserResource`, validações, `AdminSeedRunner`, regras públicas no `SecurityConfig`. TU-01 a TU-09, TI-01 a TI-05.
5. **Acomodações e imagens:** `AccommodationResource`, `AccommodationFormParser`, `AccommodationSpecs`, `ImageService`, `CloudinaryConfig`, `ValidationsRegisterAccommodation`. TU-10 a TU-16, TI-06 a TI-09.
6. **Reservas sem fila:** remover `AccommodationClient`, sender e receivers; lock; status na transação; scheduler. TU-17 a TU-22, TI-10 a TI-13. Só aqui remover `spring-boot-starter-amqp`.
7. **Utilitário de migração de dados** e ensaio em cópia (E2E-02).
8. **Infra:** `docker-compose.yml`, `.env.example`, gateway (conforme resposta da questão aberta), README raiz.
9. **Virada e limpeza** (E2E-03 ensaiado antes). Remoção do `cadastral` só depois de um ciclo de release.

### Dependências técnicas

- Docker disponível em CI e local (Testcontainers).
- Acesso de leitura ao Mongo de produção e escrita ao Postgres de ensaio.
- `CLOUDINARY_URL` e variáveis dos administradores no ambiente do transacional.
- Confirmação de como o front resolve a URL dos serviços (premissa do PRD).

## Monitoramento e observabilidade

- `spring-boot-starter-actuator` foi adicionado na tarefa 9.0 (só havia a configuração `management.*`, sem o starter): `GET /actuator/health` é público; `info` e `metrics` exigem autenticação.
- Logs com `@Log4j2`/SLF4J, sem `System.out`:
  - `INFO` — usuário criado (username), reserva criada/cancelada (id), cancelamentos do agendador (quantidade por execução).
  - `WARN` — falha de login (email, sem senha), tentativa de criar administrador, token inválido.
  - `ERROR` — falha no Cloudinary, exceção não tratada.
- Nunca registrar senha, hash, CPF ou token.
- Métrica simples: contador de reservas recusadas por indisponibilidade (detecta disputa de lock) e de cancelamentos do agendador, via Micrometer.

## Considerações técnicas

### Principais decisões

| # | Decisão | Justificativa | Alternativa descartada |
|---|---|---|---|
| D1 | Manter a convenção atual do transacional no código portado | Decisão do usuário; mantém consistência com o código existente e com o contrato JSON | Seguir as rules em código novo; refatorar tudo |
| D2 | Lock pessimista (`SELECT FOR UPDATE`) na reserva | Resultado determinístico, implementação simples, volume baixo | `@Version` otimista (exige retentativa no cliente) |
| D3 | Manter status único com 4 valores, soft delete = `UNAVAILABLE` | Decisão do usuário; comportamento idêntico ao atual | Flag `ativo` separada |
| D4 | Ativar o agendador e liberar a acomodação | Decisão do usuário; sem isso reservas expiradas ficam travadas | Manter inativo |
| D5 | Banco único PostgreSQL com Flyway; roles derivadas de `user_type` | Elimina tabela e `@DBRef` sem alterar o que o usuário observa | Manter coleção `role` como tabela |
| D6 | Novos ids de acomodação em UUID, ids antigos preservados | Remove dependência do `org.bson` | Gerar ObjectId |
| D7 | Atualização sem `images` preserva as imagens existentes | O cadastral apaga a lista, o que contradiz "imagens opcionais" e perde dados | Reproduzir a perda |
| D8 | `ValidateRegisterException` → 400, `ResourceNotFoundException` → 404, `SecurityException` → 403 | Hoje respondem 401 por falta de tratador (medido no baseline); mensagens preservadas | Reproduzir o 401 |
| D9 | `POST /images` não aceita lista vazia (400) | Mantém a regra existente com status correto | Idem D8 |
| D10 | Utilitário de migração fora da aplicação, em Java (`tools/migracao-mongo`), com as restrições `NOT NULL` como comando e não como migration `V3` | Executa uma vez; não deve estar em produção; uma `V3` automática falharia em bancos com nulos | `CommandLineRunner` no app; `V3` do Flyway |
| D13 | Só acomodação `AVAILABLE` pode ser reservada; o cancelamento só libera acomodação `BOOKING` ou `RENTED`, e é idempotente | Fecha o buraco que permitia reservar um anúncio desativado e evita reativar um anúncio desativado ou liberar uma acomodação já reservada por outra pessoa (mitiga R2 neste caminho) | Manter a regra antiga (só recusar `BOOKING`/`RENTED`) |
| D12 | `PUT /users/{id}` criptografa a senha recebida | No cadastral a senha chega em texto puro à coluna e o usuário perde o login | Reproduzir o comportamento |
| D11 | A validação de casa duplicada ignora o próprio id e só reavalia na edição se o endereço mudou | No cadastral ela encontra a própria casa e **toda edição de casa falha** (medido no baseline); a regra do cadastral também conta apartamentos no mesmo CEP e número, então ignorar só o próprio id ainda bloquearia a edição de uma casa que divide o endereço com um apartamento | Reproduzir a falha |

D7, D8, D11, D12 e D13 são **desvios deliberados de comportamento** em relação ao cadastral. O PRD pede paridade de contrato, então ambos exigem aceite explícito antes da virada, e os testes de contrato (E2E-01) devem registrá-los como diferenças esperadas.

### Riscos conhecidos

| ID | Risco | Mitigação |
|---|---|---|
| R1 | A API continua devolvendo o hash de senha e permite consulta por email sem checar posse (fora do escopo por decisão do PRD) | Registrado; tratar em trabalho separado antes de qualquer abertura pública |
| R2 | Cancelar reserva volta o status para `AVAILABLE` e reativa anúncio desativado pelo anfitrião (D3) | Registrado; a flag `ativo` é o caminho de correção posterior e o campo `version` já está reservado para evoluções |
| R3 | Schema real do transacional pode divergir do que o JPA gerou (criado por `ddl-auto: update`) | `pg_dump` do ambiente real para o `V1`; TI-15 valida os dois caminhos |
| R4 | Unicidade de `email`, `username` e `cpf` pode falhar na carga se a base tiver duplicatas | O utilitário detecta duplicidade antes de gravar e aborta sem escrever nada; decisão caso a caso |
| R5 | Cópias de usuário já existentes no transacional têm só nome e email | `UPSERT` por id, com Mongo como fonte; divergências viram relatório (CA-17) |
| R6 | Ativar o agendador cancela imediatamente reservas vencidas acumuladas | Fazer dry-run em ensaio e ativar na virada; intervalo configurável |
| R7 | `jjwt 0.9.1` (antigo) e segredo como string | Manter para compatibilidade; atualização de biblioteca fica fora do escopo |
| R8 | Testcontainers exige Docker na CI | Dependência explícita; fallback é rodar TI em ambiente com Docker |
| R9 | Mais de uma instância do transacional executaria o agendador em duplicidade | Hoje há uma instância; avaliar lock distribuído se escalar |
| R10 | Perda de escritas pós-virada em caso de rollback | Aceito no PRD |
| R12 | Usuários que editaram o perfil no cadastral têm senha em texto puro e já não conseguem entrar | O utilitário migra o valor e avisa por usuário (só o id); definir com o produto uma redefinição de senha |
| R11 | Usuário desativado (soft delete) continua autenticando e usando o token, como no cadastral | Paridade mantida; tratar junto das correções de segurança fora do escopo (R1) |

### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` (raiz e do `transacional`) e as quatro rules em `transacional/.claude/rules/`: `code-standards.md`, `best-practices-java.md`, `test-standards.md` e `project-structure.md`. Observações:

- **Os caminhos citados pelo `AGENTS.md` não existem.** Ele aponta `.agents/rules/*` e nomes como `java.md` e `tests.md`; as rules reais estão em `.claude/rules/` com outros nomes. Tratei as quatro rules acima como as vigentes.
- **O `AGENTS.md` descreve um projeto Gradle** (`./gradlew check`, `build.gradle`, pacote `br.com.empresa.projeto`). O projeto é **Maven** (`mvn verify`) e o pacote é `com.example.rent`. Os comandos desta spec usam Maven.
- **Divergências deliberadas da convenção** (decisão D1): identificadores em inglês, pacotes `resources`/`entities` no lugar de `controller`/`model`, `BookingServiceImpl` com 480 linhas e comentários existentes. O código portado segue o estilo do `transacional`, não o das rules. Itens das rules que continuam aplicáveis ao código novo: sem comentários, cláusulas de guarda, no máximo três parâmetros, métodos curtos (≤30 linhas), constantes para mensagens, imutabilidade, `Optional` só em retorno, logs sem dados sensíveis, segredos em variáveis de ambiente.
- **Testes:** cobertura ≥80%, nomes em português com prefixo de comportamento, Mockito só onde necessário, `mvn verify` como validação final. Sufixo `Teste` para unitários e `IntegracaoTeste` para integração.
- **Segredos:** nada em `application*.yml`; documentar em `.env.example`.

### Conformidade com skills

O projeto não tem `.agents/skills`. As skills em `.claude/skills/` são do fluxo (`criar-prd`, `criar-tech-spec`, `criar-tasks`, `executar-task`, `executar-review`, `executar-qa`) e não impõem restrições técnicas a esta especificação. Próxima etapa: `criar-tasks`.

### Arquivos relevantes e dependentes

**Origem (`cadastral/src/main/java/com/unipampa/crud`):** `resources/*`, `service/impl/*`, `service/ImageService.java`, `validations/**`, `dto/*`, `entities/*`, `enums/*`, `mappers/*`, `exceptions/*`, `config/security/*`, `config/CloudinaryConfig.java`, `config/MongoScriptInitializer.java`, `repository/impl/AccommodationRepositoryImpl.java`, `src/test/**`.

**Destino (`transacional/src/main/java/com/example/rent`):** `entities/Accommodation.java`, `entities/User.java`, `enums/*`, `repository/AccommodationRepository.java`, `repository/UserRepository.java`, `service/impl/BookingServiceImpl.java` (inclui `InviteServiceImpl`), `service/impl/RentServiceImpl.java`, `service/impl/AccommodationServiceImpl.java`, `service/impl/UserServiceImpl.java`, `scheduler/CancelamentoReservaScheduler.java`, `config/security/*`, `handler/RestExceptionHandler.java`, `mapper/BookingMapper.java`, `dto/ReservedPropertyDto.java`, `dto/AccommodationDetailsDto.java`, `client/AccommodationClient.java`, `sender/AccommodationStatusSender.java`, `receiver/*`, `config/RabbitConfig.java`, `config/RestClientConfig.java`, `TransacionalApplication.java`.

**Configuração e infra:** `transacional/pom.xml`, `transacional/src/main/resources/application*.yml`, `docker-compose.yml`, `.env`, `.env.example` (novo), `gateway/src/main/resources/application*.yml`, `README.md` (raiz).

**Testes existentes impactados:** `BookingServiceImplInviteTest`, `BookingServiceImplGuestCountTest`, `RentServiceImplTest`, `RentControllerTest`, `AccommodationServiceImplTest`, `UserServiceImplTest`.
