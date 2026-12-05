# Functional Requirements

The following requirements are reverse-engineered from implemented endpoints, services, messaging components, scheduled tasks, and tests.

| ID | Requirement | Actors | Implementation evidence |
|---|---|---|---|
| FR-001 | Authenticate a user and return a JWT for valid credentials. | Unauthenticated client | `cadastral/.../resources/AuthResource.java`, `JwtProvider`, `SecurityConfig` |
| FR-002 | Register and manage users, including administrative user operations. | Guest, Host, Administrator | `UserResource`, `UserServiceImpl` |
| FR-003 | Create an accommodation with multipart data and images. | Host, Administrator | `AccommodationResource.save`, `AccommodationServiceImpl`, `ImageService` |
| FR-004 | Update or delete an accommodation subject to authorization. | Host, Administrator | `AccommodationResource`, `validateAuthorizationUser` |
| FR-005 | List and search available accommodations, and retrieve an accommodation or image. | Unauthenticated client | `AccommodationResource` |
| FR-006 | Perform administrator-only accommodation and user searches. | Administrator | administrative resource methods |
| FR-007 | Replicate users and accommodations between business services. | Internal services | senders, receivers, RabbitMQ configuration |
| FR-008 | Create a booking for an accommodation. | Guest, Administrator | `BookingResource`, `BookingServiceImpl` |
| FR-009 | Pay for a booking and perform check-in/rental processing. | Guest, Administrator | booking and rent resources/services, `PaymentGateway` |
| FR-010 | Query bookings, reserved properties, guests, and administrative booking views. | Guest, Host, Administrator | `BookingResource` |
| FR-011 | Create, list, respond to, and cancel booking invitations. | Guest, Host, Administrator | `BookingResource`, `InviteResource`, `InviteServiceImpl` |
| FR-012 | Cancel bookings manually or through the expiration scheduler. | Guest, Host, Administrator, Scheduler | cancellation services and scheduler |
| FR-013 | Publish accommodation status changes to the other business service. | Internal services | `AccommodationStatusSender`, receivers, outbox |
| FR-014 | Persist and retry asynchronous events through an outbox. | Internal services | `OutboxService`, `OutboxPublisher`, migrations |

Preconditions, postconditions, exception flows, and endpoint-level details are expanded in [use cases](use-cases.md), [business rules](business-rules.md), and [API documentation](api-documentation.md).
