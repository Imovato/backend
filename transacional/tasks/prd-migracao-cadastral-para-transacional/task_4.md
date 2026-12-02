# Tarefa 4.0: Usuários e seed de administradores

## Visão geral

Portar o cadastro e a gestão de usuários, as validações de unicidade, o tratamento de erros dessas regras e a criação idempotente dos administradores iniciais.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: sem comentários, cláusulas de guarda, constantes para mensagens, `Optional` só em retorno, logs sem CPF/senha, testes com nomes `deve...` em português, Mockito só para o que é externo. Desvio D1: convenção atual do `transacional`; mensagens de validação do `cadastral` preservadas em inglês.
</rules>

<requirements>
- RF4: `POST /users` público; rejeita username, email e CPF já usados e rejeita `ROLE_ADMINISTRATOR`; grava BCrypt, `stats=AVAILABLE` e datas em UTC; responde 201 sem corpo.
- RF5: `GET /users` paginado (`size=3`), só administrador.
- RF6: `GET /users/{id}` e `GET /users/email/{email}` para perfis autenticados; por id, só dono ou administrador.
- RF7: `PUT /users/{id}` sem troca de `type`; só dono ou administrador; atualização parcial por MapStruct.
- RF8: `DELETE /users/{id}` é soft delete (`stats=UNAVAILABLE`); só dono ou administrador.
- RF9: `AdminSeedRunner` cria os 4 administradores de `ADMIN1..4_*` somente se ausentes por email, é idempotente e falha com mensagem clara se faltar variável.
- `RestExceptionHandler` ganha `ValidateRegisterException` (400), `ResourceNotFoundException` (404) e `SecurityException` (403), com `ErrorResponse(message, timestamp)` (desvio D8).
- A entidade `User` do transacional tem `@JsonIgnore` em `password`, `cpf` e `userName` (ela é serializada dentro de `Booking`). As respostas de `/users` devem usar um DTO próprio (`UserResponseDto`) com o formato do cadastral: `id`, `userName`, `password`, `cpf`, `email`, `name`, `type`, `stats`, `creationDate`, `lastUpdateDate`.
- Comportamento atual mantido: respostas de usuário continuam devolvendo a entidade, incluindo o hash (risco R1, fora do escopo por decisão do PRD).
</requirements>

## Subtarefas

- [x] 4.1 Criar `ErrorResponse`, `ValidateRegisterException`, `ResourceNotFoundException` e os handlers
- [x] 4.2 Criar `ValidationsSignup` e as quatro validações (`ValidateUserName`, `ValidateEmail`, `ValidateCpf`, `ValidateRoleAdministrator`)
- [x] 4.3 Ampliar `UserService`/`UserServiceImpl` (save, delete lógico, existências, `isOwnerOrAdmin`, paginação)
- [x] 4.4 Criar `UserDto`, `UserMapper` (MapStruct) e `UserResource`
- [x] 4.5 Criar `AdminSeedRunner` e documentar as variáveis em `.env.example`
- [x] 4.6 Portar e adaptar `ValidateCpfTest`, `ValidateEmailTest`, `ValidateUserNameTest`, `UserServiceImplTest`, `UserResourceTest`
- [x] 4.7 Testes de integração listados abaixo

## Detalhes de implementação

Ver `techspec.md`: `UserDto`, "Endpoints da API" (`POST /users`, `GET|PUT|DELETE /users/...`), "Tratamento de erros", D5 e D8, riscos R1 e R4.

## Critérios de aceitação relacionados

- CA-03
- CA-04
- CA-05
- CA-06
- CA-15

## Testes da tarefa

### Testes de unidade

- [x] TU-04 — `deveLancarExcecaoQuandoEmailJaCadastrado`, `...CpfJaCadastrado`, `...UsernameEmUso`
- [x] TU-05 — `deveLancarExcecaoQuandoTipoForAdministrador`
- [x] TU-06 — `deveSalvarUsuarioComSenhaCriptografadaEStatusDisponivel`
- [x] TU-07 — `devePermitirDonoOuAdministradorENegarOutroUsuario`
- [x] TU-08 — `deveNegarAtualizacaoQuandoTipoForAlterado`
- [x] TU-09 — `deveDesativarUsuarioSemRemoverRegistro`
- [x] TU-23 — `deveCriarAdministradoresQuandoNaoExistirem`, `naoDeveDuplicarNaSegundaExecucao`, `deveFalharQuandoVariavelAusente`

### Testes de integração

- [x] TI-03 — `cadastroRetorna201SemCorpoELoginFunciona`
- [x] TI-04 — `cadastroDuplicadoRetorna400ComMensagem`
- [x] TI-05 — `permissoesDeUsuarioPorPerfil`
- [x] TI-14 — `seedCriaAdministradoresENaoDuplica`

## Arquivos relevantes

- `transacional/src/main/java/com/example/rent/resources/UserResource.java` (novo)
- `transacional/src/main/java/com/example/rent/service/impl/UserServiceImpl.java`, `service/UserService.java`
- `transacional/src/main/java/com/example/rent/validations/signup/*` (novo)
- `transacional/src/main/java/com/example/rent/mapper/UserMapper.java` (novo)
- `transacional/src/main/java/com/example/rent/config/AdminSeedRunner.java` (novo)
- `transacional/src/main/java/com/example/rent/handler/RestExceptionHandler.java`
- `cadastral/src/main/java/com/unipampa/crud/resources/UserResource.java`, `service/impl/UserServiceImpl.java`, `validations/impl/*`, `config/MongoScriptInitializer.java` (origem)
- `cadastral/src/test/java/com/unipampa/crud/validations/*`, `service/impl/UserServiceImplTest.java`, `resources/UserResourceTest.java` (origem dos testes)

## Resultado

- `UserResource` (6 endpoints), `UserService` ampliado (`register`, `update`, `softDelete`, `findByIdOrThrow`, `isOwnerOrAdmin`), 4 validações em `validations/signup` (ordem fixa por `@Order`: administrador, username, email, CPF), `UserMapper`, `UserRequestDto`, `UserResponseDto`, `ErrorResponse`, exceções e handlers 400/404/403, `AdminSeedRunner` e `.env.example`.
- `mvn verify`: 74 testes verdes (1 ignorado, o do token real da tarefa 3.0). A subida real do `transacional` criou os 4 administradores do `.env`, e a coleção de contrato contra ele passou nas 22 verificações de `/auth` e `/users` (as demais falham porque dependem das tarefas 5.0 e 6.0).
- Decisões e desvios (nomes em inglês conforme D1):
  - `UserDto` já existia como DTO de mensagem do RabbitMQ, então os novos se chamam `UserRequestDto` e `UserResponseDto`.
  - **D12:** `PUT /users/{id}` com `password` agora grava o **hash BCrypt**. No `cadastral` o MapStruct copiava a senha em texto puro para a coluna, o que impedia o login seguinte do usuário.
  - O mapeamento é feito à mão (`UserMapper`), sem MapStruct: são 4 campos e evita adicionar o processador de anotações.
  - As validações usam `UserRepository` e não `UserService`, para não criar dependência circular com `register`.
  - `ValidateRoleAdministrator` roda primeiro; a ordem entre as outras no `cadastral` não era definida.
  - Logs deixaram de registrar o CPF.
  - **Seed:** administrador com variáveis totalmente ausentes é ignorado com aviso (para o app e os testes subirem sem `.env`); configuração parcial falha com os nomes das variáveis que faltam. A checagem de existência é por id (`admin-N`) ou email.
  - A resposta de usuário não inclui o campo `roles` do `cadastral` (a tabela de roles deixou de existir).
  - O `isOwnerOrAdmin`, o 401 de acesso negado e a falta de checagem de posse em `GET /users/email/{email}` seguem iguais ao `cadastral` (R1 e R11).
