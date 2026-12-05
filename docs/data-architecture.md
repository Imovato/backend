# Data Architecture

## Persistence ownership

The repository configures Cadastral and Transacional with separate logical PostgreSQL schemas. Local initialization creates both schemas. Production-like migrations operate on both schemas and add consistency fields, outbox tables, indexes, and uniqueness constraints.

This is a shared PostgreSQL deployment with logical schema separation in the supplied Compose/documentation evidence. It is not evidence of separate database servers.

## Cadastral data

Primary JPA entities are `User`, `Role`, and `Accommodation`; an `OutboxEvent` stores pending messages. The schema and exact columns are defined by JPA mappings plus initialization/migration scripts. Images are filesystem data rather than relational rows in the observed implementation.

## Transactional data

Primary JPA entities are `User`, `Accommodation`, `Booking`, `GuestBooking`, `BookingInvite`, `Rent`, and `OutboxEvent`. Production migrations add source/status version fields, refund fields, outbox tables, uniqueness constraints, and a non-null unique reservation relationship for `Rent`.

## ER diagrams

- [Cadastral ER diagram](diagrams/data/cadastral-er.puml)
- [Transactional ER diagram](diagrams/data/transacional-er.puml)

The diagrams use Crow’s Foot notation through PlantUML entity relationships. They document relationships visible in entity mappings and migrations; they do not claim that every Hibernate-generated column is fully reproduced until schema validation is run against a live database.

## Consistency observations

- JPA/Hibernate schema behavior and Flyway migrations coexist; their complete ordering and environment-specific interaction require runtime verification.
- Version columns support synchronization/concurrency-related behavior.
- Migration constraints protect invitation, guest, and rent relationship uniqueness.
- Exact indexes beyond those present in migrations and repository query definitions require database inspection.
