# PRD — Migração do `cadastral` para o `transacional`

| | |
|---|---|
| **Status** | Rascunho para revisão |
| **Data** | 2026-12-01 |
| **Projetos afetados** | `cadastral`, `transacional`, `gateway`, `docker-compose.yml` |
| **Resultado esperado** | Um único serviço (`transacional`) com todos os endpoints e regras de negócio; `cadastral` desativado |

---

## 1. Contexto

O backend Imovato hoje roda dois serviços de negócio, ambos Spring Boot 3.4.2 / Java 21:

| | `cadastral` | `transacional` |
|---|---|---|
| Responsabilidade | Usuários, autenticação (JWT), acomodações, upload de imagens | Reservas (bookings), convites para dividir aluguel, check-in/rent, cancelamento agendado |
| Banco | MongoDB | PostgreSQL (JPA/Hibernate) |
| Pacote base | `com.unipampa.crud` | `com.example.rent` |
| Porta local | 5757 | 5858 |

Os dois serviços se acoplam de três formas, e é esse acoplamento que motiva a migração:

1. **Cópia de dados via RabbitMQ.** O `cadastral` publica `Accommodation` e `User` em exchanges fanout (`crud.fanout.register-accommodations`, `crud.fanout.register-users`). O `transacional` consome e mantém uma cópia reduzida (`Accommodation`: id, price, status, guestCapacity; `User`: id, name, email, type, stats).
2. **Chamada HTTP síncrona.** O `AccommodationClient` do `transacional` chama `GET {CADASTRAL_URL}/accommodations/{id}` repassando o header `Authorization`. Se falhar, ele engole a exceção e retorna `null`.
3. **Mudança de status no sentido inverso.** Ao reservar/cancelar, o `transacional` publica `AccommodationStatusUpdateDto` na mesma exchange de acomodações, e o `AccommodationStatusReceiver` do `cadastral` atualiza o `stats` no Mongo.

Além disso, ambos compartilham o `JWT_SECRET` e duplicam as classes de segurança (`JwtProvider`, `JwtAuthenticationFilter`, `SecurityUtil`, `UserDatailsImpl`).

## 2. Problema

- **Consistência eventual sem garantia.** Status de acomodação e dados de usuário vivem em dois bancos sincronizados por mensagens. Uma mensagem perdida ou fora de ordem deixa uma acomodação "disponível" para busca enquanto está reservada.
- **Falha silenciosa.** `AccommodationClient` devolve `null` quando o `cadastral` está fora; as regras de reserva e de convite dependem desse retorno.
- **Transação distribuída inexistente.** Criar reserva + mudar status da acomodação não é atômico.
- **Duplicação.** Dois conjuntos de entidades, enums (`UserType`, `UserStats`, `StatusAccommodation` vs `AccommodationStats`), DTOs e código de segurança para manter em sincronia.
- **Custo operacional.** Dois deploys, dois bancos, configuração de filas e um segredo compartilhado, para um sistema de escala pequena.

## 3. Objetivos

1. Mover **todos** os endpoints e regras de negócio do `cadastral` para o `transacional`, mantendo o contrato HTTP (paths, métodos, payloads e códigos de status) para que o front-end não precise mudar.
2. Eliminar a sincronização por RabbitMQ e a chamada HTTP entre os dois serviços; reserva e mudança de status passam a ser uma única transação.
3. Unificar a persistência em PostgreSQL, com migração dos dados existentes do MongoDB sem perder IDs, senhas ou relacionamentos.
4. Manter os tokens JWT já emitidos válidos durante e após a virada.
5. Desativar o `cadastral` ao final, sem janela de indisponibilidade perceptível.

## 4. Fora de escopo

- Novas funcionalidades ou mudanças de contrato da API (exceto as correções de segurança da seção 8).
- Migrar o front-end.
- Trocar o provedor de imagens (Cloudinary continua).
- Introduzir o `discovery`/`gateway` como requisito: o `gateway` só ganha ajuste de rota, se estiver em uso.
- Refatoração ampla das regras de reserva já existentes no `transacional`.

## 5. Inventário do que será migrado

### 5.1 Endpoints (todos preservados)

| Método | Path | Auth | Regra / observação |
|---|---|---|---|
| POST | `/auth` | pública | Autentica por **email** + senha, devolve `JwtDTO(token, userId)`; 401 em qualquer falha |
| POST | `/users` | pública | Cadastro. Validações em cadeia: username único, email único, CPF único, **proíbe `ROLE_ADMINISTRATOR`**. Senha com BCrypt, `stats=AVAILABLE`, datas em UTC. Retorna 201 sem corpo |
| GET | `/users` | ADMIN | Paginado (default size=3) |
| GET | `/users/email/{email}` | ADMIN/HOST/GUEST | 404 se não existir |
| GET | `/users/{id}` | ADMIN/HOST/GUEST | Só o próprio usuário ou ADMIN (`isOwnerOrAdmin`) |
| PUT | `/users/{id}` | ADMIN/HOST/GUEST | Não permite trocar o `type`; só dono ou ADMIN |
| DELETE | `/users/{id}` | ADMIN/HOST/GUEST | **Soft delete** (`stats=UNAVAILABLE`); só dono ou ADMIN |
| POST | `/accommodations` | ADMIN/HOST | Multipart: `dados` (JSON em string) + `images`. Valida duplicidade de CEP+número para `HOUSE`. `hostId` = usuário logado, `stats=AVAILABLE`. 201 + `Location` |
| PUT | `/accommodations/{id}` | ADMIN/HOST | Só dono ou ADMIN; `images` opcional; 404/400 com `ErrorResponse` |
| DELETE | `/accommodations/{id}` | ADMIN/HOST | **Soft delete** (`stats=UNAVAILABLE`); só dono ou ADMIN; 204 |
| GET | `/accommodations` | pública | Lista todas |
| GET | `/accommodations/{id}` | pública | 404 com `ErrorResponse` |
| GET | `/accommodations/search` | pública | Filtros opcionais: city, state, neighborhood, priceMin, priceMax, `price` (alias legado de priceMax), accommodationType (inválido → lista vazia), maxOccupancyMin, allowsPets, allowsChildren, isSharedHosting. **Só retorna `AVAILABLE`** |
| GET | `/accommodations/images/{id}/{filename}` | pública | Serve arquivo do disco local (ver 8.4) |
| POST | `/images` | autenticada | Upload de arquivos para o Cloudinary, devolve lista de URLs |

### 5.2 Regras de negócio e componentes

- **Validações de cadastro** (`ValidationsSignup`): `ValidateUserName`, `ValidateEmail`, `ValidateCpf`, `ValidateRoleAdministrator`.
- **Validação de acomodação** (`ValidationsRegisterAccommodation`): `ValidateAccommodationRegistered`.
- **Autorização por posse:** `validateAuthorizationUser` (acomodação, `hostId` == usuário logado ou ADMIN) e `isOwnerOrAdmin` (usuário).
- **Soft delete** de usuário e acomodação, com publicação do novo estado para o outro serviço (a publicação deixa de existir após a migração).
- **Normalização do `accommodationType`** vindo do multipart (trim, remoção de aspas/escapes, upper-case).
- **Seed de administradores e roles** (`MongoScriptInitializer`): 3 roles e 4 admins vindos das variáveis `ADMIN1..4_USERNAME/PASSWORD/EMAIL`, executado só se a coleção estiver vazia.
- **Segurança:** `SecurityConfig` (rotas públicas: swagger, `POST /users/**`, `POST /auth/**`, `GET /accommodations/**`, `GET /images/**`), `UserDetailsServiceImpl` (carrega por email), emissão de JWT com expiração de 4h (`jwtExpirationMs: 14400000`).
- **Upload:** `ImageService` → Cloudinary, pasta `imovato/accommodations`; limite multipart de 10MB.
- **Tratamento de erros:** `ErrorResponse`, `ValidateRegisterException`, `ResourceNotFoundException`.
- **Testes existentes** (11 classes) que devem ser portados: filtros de repositório/serviço, `AccommodationResourceTest`, `UserResourceTest`, `UserServiceImplTest`, validações de CPF/email/username/acomodação, `FileUploadUtilTest`.

### 5.3 O que é descartado (não migra)

- `AccommodationSender`, `UserSender`, `AccommodationStatusReceiver`, `RabbitAccommodationStatusConfig` e as filas `crud.register-*` / `crud.update-accommodations.queue`.
- Do lado `transacional`: `AccommodationReceiver`, `UserReceiver`, `AccommodationStatusSender`, `AccommodationClient`, `RestClientConfig` (se só servir a esse cliente) e o `spring-boot-starter-amqp`, **se** nenhum outro uso de fila restar.
- Código morto no `AccommodationServiceImpl`: `buildPathForImages`, `getOrResetImageDirectory`, `validateImages`, `salvarArquivos` (gravação em disco, já substituída pelo Cloudinary).
- Dependências Mongo e a classe `MongoScriptInitializer` (substituída, ver 6.4).

## 6. Solução proposta

### 6.1 Arquitetura alvo

```
Front ──► (gateway) ──► transacional ──► PostgreSQL
                            │
                            └──► Cloudinary
```

O `transacional` passa a ser o dono de `users`, `accommodations`, `bookings`, `booking_invites`, `guest_bookings` e `rents`. Reservas referenciam acomodações e usuários por chave estrangeira real.

### 6.2 Modelo de dados

As entidades `Accommodation` e `User` do `transacional` hoje são projeções mínimas. Elas serão **ampliadas** (não duplicadas) com os campos do `cadastral`:

**`accommodation`** — `id` (String, mantém o ObjectId do Mongo), title, description, `price` (**BigDecimal**; hoje `Double` no transacional), room_count, bathroom_count, allows_pets, allows_children, is_shared_hosting, is_authorized_announcement, `type` (APARTMENT/HOUSE), city, neighborhood, street_number, zip_code, address, state, image_count, `max_occupancy` (substitui `guestCapacity`), `host_id` (FK → users), `status`/`stats` (AVAILABLE/UNAVAILABLE), `images_urls` (tabela `accommodation_images`, ordenada).
Índice único parcial em (`zip_code`, `street_number`) para `type = 'HOUSE'` (reforça a regra hoje só validada em código) e índices em `city`, `state`, `status`, `price` para a busca.

**`users`** — `id`, `user_name` (único), `email` (único), `cpf` (único), `name`, `password` (hash BCrypt), `type`, `stats`, `creation_date`, `last_update_date`.

**Roles:** a coleção `role` e o `@DBRef` desaparecem. A authority passa a ser derivada de `users.type` (`ROLE_HOST`, `ROLE_GUEST`, `ROLE_ADMINISTRATOR`). Isso elimina a tabela e o `RoleService`, e o comportamento observável é o mesmo, já que hoje a role é sempre a do `type`. *(Decisão a confirmar — questão 1 da seção 11.)*

**Unificação de enums:** `AccommodationStats` + `StatusAccommodation` → um só (`AccommodationStatus`); `UserStats` e `UserType` duplicados → um de cada. Cuidado: o `cadastral` serializa `stats`, o `transacional` usa `status`. O JSON de resposta de `/accommodations` deve continuar com o nome de campo atual (`stats`), garantido por teste de contrato.

**Migração de schema:** adotar **Flyway** (hoje `ddl-auto: update`, inadequado para uma migração com dados). Scripts versionados `V1__...` criam o schema novo e ajustam as tabelas existentes.

### 6.3 Reservas passam a ser transacionais de verdade

- `BookingServiceImpl` busca a acomodação no próprio banco (`AccommodationRepository`) no lugar de `AccommodationClient` (linhas ~120, 273, 283 e 422 do arquivo atual, incluindo o `InviteServiceImpl`).
- A mudança de status ao reservar/cancelar (linhas ~99 e ~185) vira `accommodation.setStatus(...)` dentro da mesma `@Transactional` da reserva. Remove a publicação em fila.
- O `CancelamentoReservaScheduler` continua igual, mas passa a liberar a acomodação na mesma transação do cancelamento.
- **Atenção a concorrência:** como o status agora é decidido no mesmo banco, usar `SELECT ... FOR UPDATE` (lock pessimista) ou `@Version` na acomodação para impedir duas reservas simultâneas da mesma acomodação. Hoje essa corrida existe mas é mascarada pela latência das filas.
- Onde o código atual trata `details == null` (cadastral fora do ar), passa a ser `NotFound` explícito; não existe mais "serviço indisponível".

### 6.4 Autenticação e autorização

- Portar `AuthResource`, `UserDetailsServiceImpl` e `AuthenticationManager` para o `transacional`. O `JwtProvider`/`JwtAuthenticationFilter`/`SecurityUtil` já existem lá; **consolidar** em uma única versão (comparar as duas antes: claims, issuer, expiração, como o userId é lido).
- **Mesmo `JWT_SECRET` e mesmos claims**, para que tokens emitidos pelo `cadastral` antes da virada continuem válidos no `transacional`.
- Regras públicas do `SecurityConfig` do `transacional` passam a incluir as do `cadastral` (item 5.2). Hoje o `transacional` usa `anyRequest().authenticated()`; é preciso abrir exatamente `POST /users`, `POST /auth` e `GET /accommodations/**`, nada além.
- Padronizar as expressões `@PreAuthorize`: o `transacional` mistura `'GUEST'`, `'HOST'` e `'ROLE_GUEST'`. Funciona por causa do tratamento do prefixo `ROLE_` do Spring Security, mas deve ser uniformizado e coberto por teste por perfil.
- `BCryptPasswordEncoder` já existe nos dois; os hashes migram como estão.

### 6.5 Seed de dados

Substituir `MongoScriptInitializer` por um `ApplicationRunner` idempotente (ou migration Flyway repetível) que cria os 4 administradores a partir de `ADMIN1..4_*` **somente se não existirem** (por email) e **falha com mensagem clara** se a variável estiver ausente. Hoje, se a variável faltar, `passwordEncoder.encode(null)` quebra no meio da inicialização.

### 6.6 Imagens

- `ImageService` e `CloudinaryConfig` migram sem mudança; `CLOUDINARY_URL` passa a ser variável do `transacional`.
- Aumentar `spring.servlet.multipart` no `transacional` para o mesmo limite do `cadastral` (10MB por arquivo/requisição).
- As URLs já gravadas em `imagesUrls` são do Cloudinary e não mudam.

### 6.7 Gateway e docker-compose

- `docker-compose.yml`: remover os serviços `cadastral` e `mongo` (e os volumes `mongo-data` e `uploads-data`); o `transacional` herda `env_file: ./.env` (admins), `CLOUDINARY_URL` e remove `CADASTRAL_URL`. Manter o RabbitMQ só se restar algum uso.
- `gateway`: rotas que apontavam para o `cadastral` passam para o `transacional`. Nesta análise não encontrei referência a `cadastral` nos `application*.yml` do gateway, então é preciso confirmar como o front chega nos serviços hoje (questão 4).
- **Durante a transição**, manter o path `5757` apontando para o `transacional` por um período (ou configurar proxy) evita mexer no front de uma vez.

## 7. Plano de migração

A estratégia é **portar por camadas, validar por paridade e virar de uma vez**, em vez de manter os dois serviços atendendo em paralelo.

| Fase | Entrega | Critério de pronto |
|---|---|---|
| **0. Preparação** | Congelar contrato: gerar o OpenAPI do `cadastral` (springdoc já presente) e guardá-lo. Escrever testes de contrato (path, status, formato de JSON) para cada endpoint da seção 5.1 | Testes de contrato passam contra o `cadastral` atual |
| **1. Schema** | Flyway no `transacional`; novas tabelas/colunas; entidades ampliadas; enums unificados | Aplicação sobe vazia; `mvn test` do `transacional` segue verde |
| **2. Usuários e auth** | `AuthResource`, `UserResource`, validações, `UserDetailsService`, seed de admins, regras públicas do `SecurityConfig` | Testes de contrato de `/auth` e `/users` verdes no `transacional`; token do `cadastral` é aceito |
| **3. Acomodações e imagens** | `AccommodationResource`, busca com filtros (JPA Specification ou Criteria), `ImageResource`, validações | Testes de contrato de `/accommodations*` e `/images` verdes |
| **4. Reservas sem fila** | Remover `AccommodationClient`, `AccommodationStatusSender`, receivers; status na mesma transação; lock de concorrência | Fluxo reservar → pagar → check-in → cancelar funciona; teste de concorrência (duas reservas simultâneas) passa |
| **5. Migração de dados** | Script único Mongo → Postgres (ver 7.1), executado primeiro em cópia do banco real | Contagens e amostras conferem (7.1) |
| **6. Virada** | Janela curta: parar escrita no `cadastral`, rodar migração final, subir `transacional`, redirecionar gateway/porta | Smoke test completo em produção |
| **7. Limpeza** | Remover `cadastral`, Mongo e filas; atualizar README raiz e `docker-compose.yml` | Repositório sem referências ao `cadastral` |

### 7.1 Migração de dados (Mongo → Postgres)

1. Exportar `user`, `accommodation` e `role` do Mongo.
2. **Preservar os IDs** (ObjectId como string e `admin-1..4`), pois bookings existentes já referenciam esses ids como texto.
3. Carregar `user` → `users` (hash BCrypt copiado sem alteração; `roles` descartado, derivado de `type`). Atenção: os admins do seed **não têm `type`, `cpf` nem `name`** (só userName, password, email, roles). Definir `type = ROLE_ADMINISTRATOR` e tratar `cpf`/`name` nulos (colunas anuláveis ou valor padrão). Isso quebraria a constraint de `NOT NULL` se for aplicada às cegas.
4. Carregar `accommodation` → `accommodation`, convertendo `price` para `numeric(12,2)` e `imagesUrls` para a tabela filha.
5. **Reconciliar com as cópias que o `transacional` já tem** (tabelas `accommodation`/`users` hoje parciais): fazer `UPSERT` por id, com o Mongo como fonte da verdade para dados cadastrais e o Postgres como fonte da verdade para `status` se houver reserva ativa. Reconciliar divergências existentes antes da virada.
6. **Verificações:** contagem por tabela; soma de `price`; toda `booking.accommodation_id` e `booking.user_id` existente deve ter FK válida; login de 1 usuário de cada perfil com a senha real; busca por filtros retorna os mesmos ids nos dois sistemas.
7. Dados de teste em `uploads/` (já removidos do git) e imagens em disco não são migrados; o único storage vivo é o Cloudinary.

### 7.2 Rollback

- Manter o `cadastral` e o Mongo **intactos e parados** (não removidos) por pelo menos um ciclo de release após a virada.
- Rollback = apontar o gateway de volta ao `cadastral` e restaurar a porta. Escritas feitas no `transacional` após a virada ficam fora do Mongo; por isso a janela de virada deve ser curta e, se houver rollback, é necessário um script inverso (Postgres → Mongo) para usuários/acomodações novos. Decidir se isso vale o custo (questão 5).

## 8. Problemas encontrados no código atual (tratar durante a migração)

Foram vistos durante o levantamento. Os itens 8.1 e 8.2 devem ser corrigidos **na migração**, não depois, porque o portar sem corrigir leva a falha de segurança para o serviço novo.

1. **8.1 Hash de senha exposto na API.** `GET /users`, `GET /users/{id}`, `GET /users/email/{email}` e `PUT /users/{id}` retornam a entidade `User` diretamente, incluindo o campo `password` (o hash). A entidade não tem `@JsonIgnore`. Introduzir `UserResponseDTO` sem senha. Isso é uma mudança de contrato aceita, porque nenhum cliente legítimo deve depender do hash.
2. **8.2 `GET /users/email/{email}` sem checagem de posse.** O `isOwnerOrAdmin` está comentado, então qualquer usuário autenticado consulta o perfil de qualquer outro por email. Aplicar `isOwnerOrAdmin`.
3. **8.3 Erros engolidos.** `AccommodationResource.updateAccommodation` captura `Exception` e devolve sempre 400 com mensagem genérica; `AuthResource` captura `Exception` e devolve 401 e usa `System.out.println` (ver `@Log4j2` já presente). Preservar os códigos de status, mas logar corretamente.
4. **8.4 Endpoint de imagem em disco.** `GET /accommodations/images/{id}/{filename}` monta o caminho com `uploadsDir + id` e `resolve(filename)` sem validar travessia de diretório (`..`). Como o upload agora é 100% Cloudinary, **recomendo não migrar esse endpoint** e confirmar com o front se alguma URL antiga ainda aponta para ele (questão 3).
5. **8.5 `UserResource.updateUser`** chama `user.get()` sem checar `Optional` vazio (a `findById` do service já lança `ResourceNotFoundException`, então na prática é seguro, mas frágil). `deleteUser` não protege contra o usuário apagar a si mesmo vs. admin; manter o comportamento atual.
6. **8.6 `TIPOS_SUPORTADOS`** repete `"image/png"` e não aceita `webp`/`gif`; é código morto (a validação de imagem não é mais chamada). Decidir se a validação de tipo/tamanho/quantidade (3 a 10 imagens) deve ser **reativada** com o Cloudinary, já que o commit `637d150` ("adicionando limite para upload de imagem") sugere intenção de limitar.
7. **8.7 Preço em `Double`** no `transacional` vs `BigDecimal` no `cadastral`. Usar `BigDecimal` no modelo unificado; revisar os cálculos de `shareAmount` dos convites.
8. **8.8 Busca com filtro de preço em memória.** `AccommodationServiceImpl.findByFilters` zera o filtro de preço na query e filtra depois em Java (relacionado ao commit `6bc9121`, "corrigindo filtro de preço máximo"). Com SQL, o filtro de preço volta para a query; manter os testes `AccommodationServiceFilterTest` como regressão (preço nulo é excluído quando há filtro de preço).
9. **8.9 Segredos.** `application-*.yml` e `.env` constam como removidos no `git status` do `cadastral`, e o `docker-compose.yml` tem `JWT_SECRET` e credenciais de desenvolvimento embutidos. Garantir que em produção o segredo vem de variável de ambiente e **rotacionar** qualquer segredo que já tenha sido versionado.

## 9. Requisitos não funcionais

- **Compatibilidade:** mesmos paths, métodos, códigos de status e nomes de campos JSON (exceto remoção do hash de senha).
- **Tokens:** JWT emitido antes da virada continua válido (mesmo segredo e claims). Validade de 4h.
- **Desempenho:** busca `/accommodations/search` com índices; p95 não pior que o atual para o volume atual.
- **Observabilidade:** logs estruturados (substituir `System.out.println`), `health` e `metrics` já expostos pelo `transacional`.
- **Testes:** cobertura dos testes portados + testes de contrato + teste de concorrência de reserva. `mvn test` verde no `transacional` antes de qualquer virada.
- **Reversibilidade:** ver 7.2.

## 10. Riscos

| Risco | Impacto | Mitigação |
|---|---|---|
| Divergência entre Mongo e as cópias no Postgres antes da virada | Dados inconsistentes após migração | Reconciliação na fase 5; congelar escrita na virada |
| Admins do seed sem `cpf`/`name`/`type` | Falha na carga por `NOT NULL` | Tratar na migração (7.1, item 3) |
| Quebra de contrato silenciosa (ex.: `stats` vs `status`) | Front quebra | Testes de contrato da fase 0 |
| Corrida de reservas simultâneas, antes mascarada pelas filas | Reserva dupla | Lock pessimista ou `@Version` + teste de concorrência |
| Cópia da falha de segurança do `cadastral` para o serviço novo | Vazamento de hash/perfil | Itens 8.1 e 8.2 como requisito |
| Migração de dados irreversível | Perda de dados | Cópia do banco real nos ensaios; `cadastral`/Mongo preservados |
| `ddl-auto: update` alterando schema em produção | Estado imprevisível | Flyway antes de qualquer outra coisa |

## 11. Questões em aberto

1. **Roles:** aceitar derivar a authority de `users.type` e remover a tabela de roles? (Recomendado.)
2. **Banco único:** confirmar Postgres como destino final de usuários e acomodações, em vez de manter Mongo para o cadastro (isso contradiria o objetivo de transação única).
3. **`GET /accommodations/images/{id}/{filename}`:** o front ainda usa? Se não, remover.
4. **Gateway/Discovery:** estão em uso em produção? Não achei rota para o `cadastral` nos YAMLs do `gateway`; como o front resolve a URL hoje (porta direta, gateway, outro proxy)?
5. **Rollback:** vale construir o script inverso Postgres → Mongo, ou aceitar rollback só com perda das escritas pós-virada?
6. **Pacote base:** código portado vai para `com.example.rent` (recomendado, evita dois pacotes raiz). Renomear para `com.unipampa...` fica fora de escopo?
7. **Janela de virada:** aceitável uma parada curta (minutos) para congelar escritas, ou é exigido zero downtime (nesse caso, é preciso plano de dupla escrita, bem mais caro)?
8. **Ambiente de produção:** onde o `cadastral` roda hoje (Heroku, pelo histórico do `application-heroku.yml`)? Isso define como fazer a virada e o rollback.

## 12. Critérios de aceite

- [ ] Todos os endpoints da seção 5.1 respondem no `transacional` com o contrato congelado na fase 0 (exceto as correções do item 8.1/8.2).
- [ ] Token JWT emitido pelo `cadastral` autentica no `transacional`.
- [ ] Nenhuma classe do `transacional` depende de `AccommodationClient`, `AccommodationStatusSender`, `AccommodationReceiver` ou `UserReceiver`.
- [ ] Reservar e cancelar alteram o status da acomodação na mesma transação; teste de concorrência impede reserva dupla.
- [ ] Dados migrados conferem com as verificações do item 7.1.
- [ ] Todos os testes portados do `cadastral` e os existentes do `transacional` passam (`mvn test`).
- [ ] `docker compose up` sobe o sistema sem `cadastral` e sem Mongo.
- [ ] README raiz atualizado (hoje descreve oito microsserviços que não refletem o estado real).
- [ ] Senhas/hashes não aparecem em nenhuma resposta da API.
