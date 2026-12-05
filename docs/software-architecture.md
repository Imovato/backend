# Software Architecture

## Architectural style

The repository implements a service-oriented microservice arrangement with four Spring applications: Eureka discovery, Spring Cloud Gateway, Cadastral, and Transacional. Business services use conventional Spring resource/service/repository organization, JPA entities, DTOs, validation components, and configuration packages. This is an observed structure, not a claim that every service follows a formally enforced layered architecture.

## Runtime components

The canonical diagram is [system-component.puml](diagrams/system/system-component.puml).

## Communication

- Client to Gateway: HTTP.
- Gateway to business services: Eureka-discovered HTTP routes; exact route predicates are defined in Gateway application configuration.
- Cadastral to Transacional: RabbitMQ events for user and accommodation synchronization.
- Transacional to Cadastral: RabbitMQ accommodation-status events and a synchronous `RestClient` accommodation lookup.
- Business services to PostgreSQL: Spring Data JPA.
- Business services to local storage: filesystem access for accommodation images.

## Reliability mechanisms

Both business services contain an outbox entity, repository, service, and scheduled publisher. The outbox persists event payloads and tracks statuses such as `PENDING`, `PROCESSING`, `SENT`, and `FAILED`. The repository migrations add indexes for claiming events. This supports eventual publication, but the repository does not establish end-to-end delivery guarantees or a dead-letter strategy.

## Security architecture

Cadastral and Transacional contain JWT providers, authentication filters, security utilities, and Spring Security configurations. Method-level role checks use `ADMINISTRATOR`, `HOST`, and `GUEST`. The authentication endpoint is implemented by Cadastral. The exact token claims and all unauthenticated paths are documented in [API documentation](api-documentation.md).

## Architectural observations

- The business services have separate logical schema configuration, while local and production-like Compose files use one PostgreSQL deployment.
- Spring Cloud Config dependencies are present in some modules, but active configuration-service behavior requires source/configuration verification.
- The Gateway and Discovery are infrastructure services; business behavior is concentrated in Cadastral and Transacional.
- Payment is abstracted but currently backed by a mock implementation.
- Production availability, scaling, and recovery targets are not specified in the repository.
