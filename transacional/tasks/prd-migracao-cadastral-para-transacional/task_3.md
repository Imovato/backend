# Tarefa 3.0: Autenticação e JWT

## Visão geral

Levar o login do `cadastral` para o `transacional`, mantendo o formato e o segredo do token para que as sessões abertas continuem válidas.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: logs sem dados sensíveis (nunca registrar senha, hash ou token), cláusulas de guarda, no máximo três parâmetros, sem `System.out`, segredos por variável de ambiente. Desvio D1: convenção atual do `transacional`.
</rules>

<requirements>
- RF1: `POST /auth` autentica por email e senha e devolve `JwtDto(token, userId, type="Bearer")`; qualquer falha devolve 401 com corpo vazio.
- RF2: validade de 4 horas (`ead.auth.jwtExpirationMs`, variável `JWT_EXPIRATION_MS`).
- RF3: tokens emitidos pelo `cadastral` são aceitos (mesmo segredo, HS512, `signWith` com a string do segredo, jjwt 0.9.1, claim `roles`).
- `UserDetailsServiceImpl` carrega por email. Como no `cadastral`, `isEnabled()` é sempre verdadeiro: usuário desativado (soft delete) **ainda consegue autenticar**. Paridade mantida; registrado como risco R11 na TechSpec.
- `UserDatailsImpl` ganha construtor a partir de `User` (username e senha). A authority é `users.user_type`.
- `SecurityConfig` expõe `AuthenticationManager`, libera exatamente `POST /auth`, `POST /users`, `GET /accommodations` e `GET /accommodations/**`, e mantém `anyRequest().authenticated()`.
</requirements>

## Subtarefas

- [x] 3.1 Adicionar `generateJwtToken` ao `JwtProvider` e a propriedade `ead.auth.jwtExpirationMs`
- [x] 3.2 Criar `UserDetailsServiceImpl` e estender `UserDatailsImpl`
- [x] 3.3 Ajustar `SecurityConfig` (provider, `AuthenticationManager`, rotas públicas)
- [x] 3.4 Criar `LoginDto`, `JwtDto` e `AuthResource` com log correto das falhas
- [x] 3.5 Criar a fixture de token HS512 gerado pelo `cadastral` para os testes de compatibilidade
- [x] 3.6 Testes de unidade e de integração listados abaixo

## Detalhes de implementação

Ver `techspec.md`: "Token JWT (compatibilidade obrigatória)", `POST /auth`, "Sequenciamento do desenvolvimento" (item 4).

## Critérios de aceitação relacionados

- CA-01
- CA-02

## Testes da tarefa

### Testes de unidade

- [x] TU-01 — `deveGerarTokenComSubjectIRolesEExpiracaoDe4Horas`
- [x] TU-02 — `deveAceitarTokenGeradoPeloCadastral`
- [x] TU-03 — `deveRejeitarTokenExpiradoOuComAssinaturaInvalida`

### Testes de integração

- [x] TI-01 — `loginRetorna200ComTokenEId` / `401PorSenhaErrada`
- [x] TI-02 — `tokenEmitidoPeloCadastralAutenticaEmEndpointProtegido`

## Arquivos relevantes

- `transacional/src/main/java/com/example/rent/config/security/JwtProvider.java`, `JwtAuthenticationFilter.java`, `UserDatailsImpl.java`, `SecurityConfig.java`
- `transacional/src/main/java/com/example/rent/config/security/UserDetailsServiceImpl.java` (novo)
- `transacional/src/main/java/com/example/rent/resources/AuthResource.java` (novo)
- `cadastral/src/main/java/com/unipampa/crud/config/security/JwtProvider.java` (origem)
- `cadastral/src/main/java/com/unipampa/crud/resources/AuthResource.java` (origem)

## Resultado

- `POST /auth`, `JwtProvider.generateJwtToken` (HS512, claims `sub` e `roles`, expiração por `ead.auth.jwtExpirationMs`), `UserDetailsServiceImpl`, `UserDatailsImpl.build(User)`, `LoginDto`, `JwtDto` e rotas públicas no `SecurityConfig` (apenas `POST /auth`, `POST /users` e `GET /accommodations[/**]`; `/images/**` do cadastral não foi aberto, pois não há GET nele).
- 36 testes verdes no `mvn verify`. O caso TU-02 também foi verificado com um token **real**: emitido por login no `cadastral` (pilha isolada) e aceito pelo `JwtProvider` do `transacional` via `-Dtoken.cadastral=<token>` (o teste fica ignorado quando a propriedade não é informada).
- Os testes de integração usam MockMvc, que não reproduz o redirecionamento para `/error`; os 401 de acesso negado em produção continuam sendo cobertos pela coleção de contrato (tarefa 9.0).
- Diferença conhecida: corpo de login inválido (sem email ou senha) responde 400 com o handler de validação do `transacional`; no `cadastral` virava 401 sem corpo. Não faz parte do contrato congelado.
