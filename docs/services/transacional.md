# Transacional Service

## Responsibilities

Transacional owns booking, rental, guest, invitation, payment abstraction, cancellation, refund, expiration scheduling, and transactional administrative behavior.

## Structure

Observed packages include resources, services, entities, repositories, DTOs, mappers, validations, security, RabbitMQ senders/receivers, a synchronous accommodation client, scheduler, exception handler, and outbox components.

## Persistence

Primary entities are `User`, `Accommodation`, `Booking`, `GuestBooking`, `BookingInvite`, `Rent`, and `OutboxEvent`. The configured logical schema is `transacional` in Compose examples.

## Communication

Receivers consume user/accommodation synchronization events. `AccommodationClient` performs a synchronous REST lookup. `AccommodationStatusSender` uses the outbox to publish status changes back toward Cadastral.

## Business behavior

Booking creation, payment, check-in, cancellation, refund, invitations, guest counts, and expiration are implemented by the resource/service classes and covered to varying degrees by tests. `MockPaymentGateway` is the observed payment implementation.

## API and diagrams

See [API documentation](../api-documentation.md), [Transacional class diagram](../diagrams/services/transacional-classes.puml), [booking process](../diagrams/behavior/booking-process.puml), and [booking state](../diagrams/behavior/booking-state.puml).

## Known limitations

External payment-provider behavior, complete cross-service failure handling, and formal performance/reliability targets are not established by the repository.
