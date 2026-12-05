# Discovery Service

## Responsibility

`discovery` runs a Spring Cloud Netflix Eureka Server and provides service registration/discovery for the Gateway and business services.

## Configuration and deployment

The service has Docker and Maven descriptors, Spring profiles, actuator support, and security configuration. Local Compose publishes port `8761`; business services and Gateway use Eureka credentials and service location through environment/profile configuration.

## Evidence

- `discovery/src/main/java/.../DiscoveryApplication.java`
- `discovery/src/main/java/.../config/SecurityConfig.java`
- `discovery/src/main/resources/application*.yml`
- `docker-compose.local.yml`, `docker-compose.prod.yml`

## Limitations

The repository does not establish a multi-node Eureka deployment, availability target, or production failover topology.
