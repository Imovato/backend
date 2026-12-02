# Tarefa 2.0: Flyway, schema e entidades ampliadas

## Visão geral

Passar o schema do `transacional` para migrations versionadas e ampliar `Accommodation` e `User` para o modelo completo do `cadastral`. Esta tarefa bloqueia todas as demais.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: entidades JPA com `equals`/`hashCode` pelo identificador (`best-practices-java.md`), sem comentários, constantes para valores fixos, segredos por variável de ambiente. Desvio D1: nomes em inglês e pacote `entities`, como no código atual.
</rules>

<requirements>
- Versionar o schema com Flyway e usar `spring.jpa.hibernate.ddl-auto: validate` (RF20, RF21 dependem de schema estável).
- `V1__baseline.sql` gerada a partir do schema real do `transacional` (`pg_dump --schema-only`); `baseline-on-migrate` para bancos já existentes.
- `V2__cadastral.sql` com as colunas e tabelas do modelo ampliado, índices de busca e o índice único parcial de casa por CEP e número.
- `price` passa de `Double` a `BigDecimal` (`numeric(12,2)`); revisar `BookingMapper` e o cálculo de `shareAmount` dos convites.
- `guestCapacity` continua como campo Java, mapeado para a coluna `max_occupancy`.
- Unificar enums duplicados (status de acomodação, `UserType`, `UserStats`).
- `AccommodationRepository` com `JpaSpecificationExecutor`, `findByIdForUpdate` (`PESSIMISTIC_WRITE`) e `existsByZipCodeAndStreetNumber`.
- `UserRepository` com `existsByUserName`, `existsByEmail`, `existsByCpf`, `findUserByEmail`.
</requirements>

## Subtarefas

- [x] 2.1 Adicionar `flyway-core` e `flyway-database-postgresql` ao `pom.xml`; configurar o Flyway em `application*.yml`
- [x] 2.2 Gerar `V1__baseline.sql` do schema real e validar que o Flyway o aceita como baseline
- [x] 2.3 Escrever `V2__cadastral.sql` (colunas, `accommodation_images`, índices, `price` para `numeric`)
- [x] 2.4 Ampliar `entities/Accommodation` e `entities/User`; ajustar enums
- [x] 2.5 Ajustar `BookingMapper`, DTOs e cálculos que usavam `Double`
- [x] 2.6 Acrescentar os métodos de repositório listados nos requisitos
- [x] 2.7 Corrigir os testes existentes impactados (`AccommodationServiceImplTest`, `UserServiceImplTest`, convites e check-in)
- [x] 2.8 Teste de integração do Flyway nos dois caminhos (banco vazio e baseline do schema atual)

## Detalhes de implementação

Ver `techspec.md`: "Modelos de dados" (tabelas `accommodation`, `accommodation_images`, `users`), "Sequenciamento do desenvolvimento" (itens 2 e 3) e riscos R3 e R4.

## Critérios de aceitação relacionados

- CA-19

## Testes da tarefa

### Testes de integração

- [x] TI-15 — `flywayAplicaDoZeroEApartirDoSchemaAtual`

## Arquivos relevantes

- `transacional/pom.xml`
- `transacional/src/main/resources/application.yml`, `application-local.yml`
- `transacional/src/main/resources/db/migration/` (novo)
- `transacional/src/main/java/com/example/rent/entities/Accommodation.java`, `User.java`
- `transacional/src/main/java/com/example/rent/enums/*`
- `transacional/src/main/java/com/example/rent/repository/AccommodationRepository.java`, `UserRepository.java`
- `transacional/src/main/java/com/example/rent/mapper/BookingMapper.java`

## Resultado

- Schema real capturado com `pg_dump` do banco local e reproduzido em `V1__baseline.sql`; `V2__cadastral.sql` faz as ampliações. `ddl-auto` passou a `validate` e o Flyway usa `baseline-on-migrate` com `baseline-version: 1`.
- 10 testes de integração novos (4 de migração, 6 de mapeamento JPA) passam com PostgreSQL real; `mvn verify` completo: 18 testes, cobertura de linhas 27,7% (mínimo do JaCoCo elevado para 0.25).
- O Testcontainers precisou da versão 1.21.4 (a 1.20.4 gerenciada pelo Spring Boot não fala com o Docker 29).
- O surefire passou a executar também classes `*Teste`, porque as rules mandam esse sufixo e o padrão do Maven só reconhece `*Test`.
- Desvios da TechSpec (todos intencionais):
  - Colunas novas de `accommodation` e `users` ficam **anuláveis** (exceto contadores e booleanos, com default). Os receivers do RabbitMQ gravam entidades parciais até a tarefa 7.0, e as linhas existentes não têm esses dados. O `NOT NULL` entra numa migration `V3` na tarefa 8.0, depois da carga.
  - `host_id` é anulável pelo mesmo motivo; a FK para `users` já existe.
  - `cpf` é `varchar(32)` e `user_name` `varchar(255)` (o cadastral não valida formato nem tamanho); ids continuam `varchar(255)`, como no schema atual.
  - Os índices únicos de email, username e CPF foram criados já na V2 (valores nulos não conflitam).
  - `Accommodation` e `User` agora comparam apenas por `id`. Campos sensíveis do `User` (`password`, `cpf`, `userName`, datas) têm `@JsonIgnore`, porque a entidade já é serializada dentro de `Booking` e vazaria o hash. A tarefa 4.0 precisa de um DTO de resposta próprio para reproduzir o formato do cadastral (campo `type`, `password`, `cpf`).
  - Não houve enums duplicados para unificar no `transacional`: só entrou `AccommodationType`.
