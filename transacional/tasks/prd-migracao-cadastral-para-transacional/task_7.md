# Tarefa 7.0: Reservas sem fila

## Visão geral

Eliminar a dependência entre os serviços: a reserva passa a ler a acomodação do próprio banco, muda o status na mesma transação e protege a disputa com lock pessimista. O agendador de cancelamento é ativado e passa a liberar a acomodação.

<skills>
### Conformidade com skills

O projeto não tem `.agents/skills`. Nenhuma skill técnica se aplica.
</skills>

<rules>
### Conformidade com o AGENTS.md e as rules

Li `.claude/AGENTS.md` e as rules em `.claude/rules/`. Relevantes: métodos ≤30 linhas, no máximo três parâmetros, sem comentários, logs com `log` e não `System.out`, exceções de negócio específicas, testes que priorizam transições de estado e autorizações. Desvio D1: convenção atual do `transacional`; o `BookingServiceImpl` (480 linhas, inclui `InviteServiceImpl`) não é refatorado nesta tarefa, apenas alterado nos pontos listados.
</rules>

<requirements>
- RF16: criar reserva define `BOOKING`; cancelar (manual ou agendado) define `AVAILABLE`, ambos na mesma `@Transactional`.
- RF17: `createBooking` busca a acomodação com `findByIdForUpdate` (`PESSIMISTIC_WRITE`); duas reservas simultâneas nunca são ambas aceitas.
- RF18: pagamento, check-in, convites e contagem de convidados mantêm o comportamento atual lendo dados da própria entidade; `isColiving` passa a usar só `isSharedHosting`.
- RF19: acomodação ou usuário inexistente gera erro "não encontrado" explícito, e não `null`.
- Agendador: `@EnableScheduling`, `@Scheduled(fixedDelayString = "${reserva.cancelamento.intervalo-ms:60000}")` (variável `RESERVA_CANCELAMENTO_INTERVALO_MS`), `@Transactional`, `log.info` com a quantidade cancelada (D4, risco R6).
- Remover `AccommodationClient`, `RestClientConfig` (se sem outro uso), `AccommodationStatusSender`, `AccommodationReceiver`, `UserReceiver`, `RabbitConfig`, os DTOs de mensagem e `AccommodationDetailsDto`; trocar `ReservedPropertyDto` e `BookingMapper` para `AccommodationDto`.
- Remover `spring-boot-starter-amqp` do `pom.xml` e a configuração Rabbit dos `application*.yml` somente se nenhum outro uso restar.
</requirements>

## Subtarefas

- [x] 7.1 Alterar `findAccommodation` e `createBooking` (lock, `BOOKING`, sem sender, sem fallback HTTP)
- [x] 7.2 Alterar `cancelBooking` para definir `AVAILABLE` localmente
- [x] 7.3 Alterar `getReservedPropertiesByUser`, `createBookingInvite` e `isColiving`/`resolveCapacity` para usar a entidade
- [x] 7.4 Ativar e corrigir `CancelamentoReservaScheduler`
- [x] 7.5 Remover as classes e dependências de integração listadas nos requisitos
- [x] 7.6 Adaptar os testes existentes (`BookingServiceImplInviteTest`, `BookingServiceImplGuestCountTest`, `RentServiceImplTest`, `RentControllerTest`)
- [x] 7.7 Criar os testes novos de unidade e de integração, incluindo o de concorrência
- [x] 7.8 Teste de contexto sem Rabbit nem Mongo

## Detalhes de implementação

Ver `techspec.md`: "Regras de reserva alteradas", "Pontos de integração", D2, D3, D4, riscos R2, R6 e R9.

## Critérios de aceitação relacionados

- CA-11
- CA-12
- CA-13
- CA-14
- CA-19

## Testes da tarefa

### Testes de unidade

- [x] TU-17 — `deveMarcarReservaComoBookingNaMesmaTransacao`
- [x] TU-18 — `deveLiberarAcomodacaoAoCancelarReserva`
- [x] TU-19 — `deveLiberarAcomodacaoEmReservasExpiradasNoAgendador`
- [x] TU-20 — `deveRecusarReservaDeAcomodacaoEmBookingOuRented`
- [x] TU-21 — `deveLancarNaoEncontradoQuandoAcomodacaoDaReservaNaoExistir`
- [x] TU-22 — testes existentes adaptados à remoção do `AccommodationClient`

### Testes de integração

- [x] TI-10 — `reservaRemoveDaBuscaECancelamentoDevolve`
- [x] TI-11 — `duasReservasSimultaneasApenasUmaAceita`
- [x] TI-12 — `fluxoReservarPagarCheckinCancelar` e `fluxoConviteConvidarResponder`
- [x] TI-13 — `semAcomodacaoRetorna404NosConvites`
- [x] TI-16 — `aplicacaoSobeSemRabbitNemMongo`

## Arquivos relevantes

- `transacional/src/main/java/com/example/rent/service/impl/BookingServiceImpl.java` (inclui `InviteServiceImpl`)
- `transacional/src/main/java/com/example/rent/service/impl/RentServiceImpl.java`
- `transacional/src/main/java/com/example/rent/scheduler/CancelamentoReservaScheduler.java`
- `transacional/src/main/java/com/example/rent/repository/AccommodationRepository.java`
- `transacional/src/main/java/com/example/rent/mapper/BookingMapper.java`, `dto/ReservedPropertyDto.java`
- `transacional/src/main/java/com/example/rent/TransacionalApplication.java`
- Removidos: `client/AccommodationClient.java`, `config/RestClientConfig.java`, `sender/AccommodationStatusSender.java`, `receiver/*`, `config/RabbitConfig.java`, `dto/AccommodationDetailsDto.java`, `dto/AccommodationStatusUpdateDto.java`
- `transacional/pom.xml`, `transacional/src/main/resources/application*.yml`
- `transacional/src/test/java/com/example/rent/service/impl/BookingServiceImpl*Test.java`, `RentServiceImplTest.java`, `resources/RentControllerTest.java`

## Resultado

- `BookingServiceImpl`: `createBooking` e `cancelBooking` transacionais, com `SELECT ... FOR UPDATE` na acomodação (`findByIdForUpdate`); `cancelExpiredBookings` novo (usado pelo agendador); detalhes de acomodação, convites e `getReservedPropertiesByUser` agora vêm da entidade (`AccommodationMapper`). `CancelamentoReservaScheduler` delega ao serviço, com `@EnableScheduling`, `fixedDelay` e atraso inicial configuráveis (`RESERVA_CANCELAMENTO_INTERVALO_MS`, `..._ATRASO_INICIAL_MS`, `..._HABILITADO`). `processCheckin` passou a ser transacional.
- Removidos: `AccommodationClient`, `RestClientConfig`, `AccommodationStatusSender`, `AccommodationReceiver`, `UserReceiver`, `RabbitConfig`, os 4 DTOs de mensagem/detalhe, o bean `MessageConverter` do `JacksonConfig`, `spring-boot-starter-amqp` e `spring-rabbit-test` do `pom.xml`, e as chaves `rabbitmq`, `crud`, `external` e a exclusão do Mongo do `application-local.yml`.
- `mvn verify`: 168 testes verdes (1 ignorado), cobertura de linhas **90,3%**. O mínimo do JaCoCo foi elevado direto para **0.80** (isso antecipa a subtarefa 9.8).
- **Prova do lock:** com `findById` no lugar de `findByIdForUpdate`, `duasReservasSimultaneasApenasUmaAceita` falha (as duas reservas passam); com o lock, 5 rodadas passam (201 e 409). O lock foi restaurado depois da mutação.
- **Prova em HTTP real** (Postgres e app isolados, sem nenhuma configuração de RabbitMQ; o log de subida não cita RabbitMQ nem AMQP): coleção de contrato 53 de 53; uma reserva pela API deixou a acomodação em `BOOKING`, a segunda reserva da mesma acomodação deu 409, e depois de forçar o vencimento no passado o agendador cancelou a reserva e devolveu a acomodação a `AVAILABLE`.
- Decisões e desvios:
  - Só acomodação `AVAILABLE` pode ser reservada. Antes só `BOOKING` e `RENTED` eram recusadas, então um anúncio desativado pelo anfitrião (`UNAVAILABLE`) ainda podia ser reservado. Acomodação sem status também é recusada.
  - O cancelamento só devolve a acomodação a `AVAILABLE` se ela estiver `BOOKING` ou `RENTED`. Isso evita o risco R2 neste caminho: um anúncio desativado enquanto havia reserva continua desativado ao cancelar. Cancelar uma reserva já cancelada não faz nada (antes liberaria uma acomodação já reservada por outra pessoa).
  - Acomodação ou hóspede inexistente na reserva responde 404 (`ResourceNotFoundException`); acomodação indisponível, 409 (`AccommodationUnavailableException`); `BusinessException` (ex.: período inválido), 400. Todos com `ErrorResponse`.
  - `isColiving` usa só `sharedHosting`, e a capacidade vem da coluna `max_occupancy` (a consulta de reserva `getReservedProperties` usa o mesmo mapper das acomodações).
  - O endereço do convite pendente é montado da entidade, com o mesmo formato de antes (`Rua A, 12 - Gramado - RS`).
  - TI-13 foi reinterpretado: sem o cliente HTTP, "acomodação inexistente" só pode ocorrer ao criar a reserva (a chave estrangeira impede o resto), então o teste cobre reserva de acomodação inexistente (404), convite para reserva inexistente (404), indisponível (409) e desativada (409).
  - R6 (reservas vencidas acumuladas passam a ser canceladas): o atraso inicial padrão de 60 s evita rodar durante a subida; faça um ensaio com `RESERVA_CANCELAMENTO_HABILITADO=false` se quiser inspecionar antes de ativar.
