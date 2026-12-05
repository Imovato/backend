# Business Processes

## Booking lifecycle

The implemented process is represented in [booking-process.puml](diagrams/behavior/booking-process.puml). It covers validation, persistence, payment/check-in, cancellation, refund-related behavior, and accommodation status notification. The diagram is intentionally high-level; method-level details remain in the referenced service classes.

## Accommodation registration

The registration process is represented in [accommodation-registration.puml](diagrams/behavior/accommodation-registration.puml). It includes multipart parsing, validation, host assignment, image persistence, accommodation persistence, and event publication.

## Expired reservation cancellation

`ExpiredReservationCancellationScheduler` runs at a configured fixed delay, locates eligible expired reservations, invokes cancellation behavior, and sends accommodation status updates. The repository establishes the scheduled mechanism but does not define an operational SLA for scan delay.
