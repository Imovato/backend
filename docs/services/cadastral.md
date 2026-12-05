# Cadastral Service

## Responsibilities

Cadastral owns user/authentication and accommodation registration/query behavior. It also stores accommodation images on the configured filesystem and publishes user/accommodation synchronization events.

## Structure

Observed packages include resources, services, repositories, entities, DTOs, mappers, validations, security, RabbitMQ configuration, senders/receivers, and outbox components.

## Persistence

Primary entities are `User`, `Role`, `Accommodation`, and `OutboxEvent`. The configured logical schema is `cadastral` in Compose examples. Image files are stored under `app.uploads-dir`.

## Security

JWT filters and method-level role checks protect administrative and mutation operations. Public query behavior is determined by `SecurityConfig` and method annotations.

## Messaging

`UserSender` and `AccommodationSender` persist events through `OutboxService`; `OutboxPublisher` publishes them to RabbitMQ. `AccommodationStatusReceiver` consumes status updates from Transacional.

## API and diagrams

See [API documentation](../api-documentation.md), [Cadastral class diagram](../diagrams/services/cadastral-classes.puml), and [accommodation registration](../diagrams/behavior/accommodation-registration.puml).

## Known limitations

The repository does not provide a formal external requirements specification, complete message schema registry, or production object-storage implementation.
