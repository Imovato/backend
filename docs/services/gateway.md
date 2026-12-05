# Gateway Service

## Responsibility

`gateway` is the recommended external HTTP entry point. It uses Spring Cloud Gateway, Eureka discovery, and load balancing to route requests to business services.

## Structure

The service is intentionally small: `GatewayApplication`, Maven dependencies, Dockerfile, and profile-specific configuration. There are no business entities or repositories.

## Dependencies

- Eureka Client
- Spring Cloud Gateway WebFlux
- Spring Cloud LoadBalancer
- Caffeine
- Optional/configured Spring Cloud Config dependency

## Evidence and limitations

Route predicates and filters must be read from `gateway/src/main/resources/application*.yml`. The Gateway does not itself implement the business authorization rules; those are enforced in downstream services. No formal rate, latency, TLS, or availability requirements were found.
