# System Overview

## Purpose and domain

Imovato is an educational MVP intended to help UNIPAMPA students find accommodation and share rent with colleagues. The backend exposes accommodation, identity, authentication, booking, rental, guest, invitation, cancellation, and administrative capabilities.

## Scope and boundaries

The backend boundary includes the Gateway, Eureka discovery service, Cadastral service, Transactional service, PostgreSQL persistence, RabbitMQ messaging, and local accommodation-image storage. A client application is outside this repository boundary. Payment processing is represented by the `PaymentGateway` abstraction and `MockPaymentGateway`; a production payment provider is not verified.

## Actors

| Actor | Evidence-based role |
|---|---|
| Guest | Authenticated user allowed to search, book, pay, invite participants, and manage own booking operations. |
| Host | Authenticated user allowed to create and manage accommodations. |
| Administrator | Authenticated user with administrative user, accommodation, and booking operations. |
| Unauthenticated client | Can access endpoints that are not protected by method security, including public accommodation queries and login. |
| Scheduler | Internal Spring scheduled task that cancels expired reservations. |
| RabbitMQ | External infrastructure used for asynchronous domain synchronization. |
| PostgreSQL | Relational persistence infrastructure. |

## Main capabilities

1. Authenticate users and issue JWTs.
2. Register, update, delete, search, and retrieve accommodations.
3. Upload and serve accommodation images from configured local storage.
4. Replicate user and accommodation information to the Transactional service using messaging.
5. Create and manage bookings and rentals.
6. Process booking payment through the configured payment abstraction.
7. Manage guests and booking invitations.
8. Cancel bookings, including scheduled cancellation of expired reservations and refund handling.
9. Expose administrative views and operations.

## External systems and constraints

- Eureka is used for service registration and Gateway discovery.
- RabbitMQ is required for asynchronous communication.
- PostgreSQL hosts the logical `cadastral` and `transacional` schemas in the documented deployment arrangements.
- Images are stored on the filesystem, not verified as object storage.
- Local and production-like Compose files are different environments; the repository does not establish that Compose is the production platform.
- The project is explicitly described as an educational MVP.

## Architectural evidence

Primary references are `README.md`, `docs/architecture.md`, `docker-compose.local.yml`, `docker-compose.prod.yml`, the four Maven modules, service application classes, and Spring configuration files.
