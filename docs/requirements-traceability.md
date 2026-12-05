# Requirements Traceability Matrix

| Requirement | Use case | Services/classes | API/test evidence | Diagram |
|---|---|---|---|---|
| FR-001 | UC-001 | Cadastral `AuthResource`, `JwtProvider` | Authentication resource/security tests | authentication sequence |
| FR-002 | UC-001/UC-006 | Cadastral `UserResource`, `UserServiceImpl` | `cadastral/src/test/.../UserResourceTest.java`, service tests | cadastral classes |
| FR-003 | UC-002 | Cadastral `AccommodationResource`, `AccommodationServiceImpl`, `ImageService` | Accommodation resource/service tests | accommodation registration |
| FR-004 | UC-002/UC-003 | Cadastral accommodation resource/service | Accommodation service tests | cadastral classes |
| FR-005 | UC-003 | Cadastral `AccommodationResource`, repository | Filter/resource tests | cadastral classes |
| FR-007 | Internal synchronization | Cadastral senders; Transacional receivers | Messaging implementations; direct integration coverage is limited | messaging component |
| FR-008 | UC-004 | Transacional `BookingResource`, `BookingServiceImpl` | Booking business-rule, guest-count, and invite tests | booking process |
| FR-009 | UC-005 | `RentServiceImpl`, `PaymentGateway`, `CancellationService`, `RefundService` | Rent, cancellation, and booking tests | booking process |
| FR-011 | UC-006 | `InviteResource`, `InviteServiceImpl` | Invite tests | invite state |
| FR-012 | UC-005 | `ExpiredReservationCancellationScheduler` | Scheduler test | booking state/process |
| FR-014 | Internal synchronization | Outbox classes in both services | Migration and implementation evidence | messaging component |

## Coverage observations

Tests cover several validation and business-rule paths, especially in Transacional. The repository does not establish complete end-to-end coverage for Gateway routing, Eureka registration, production messaging, database migrations, or all authorization combinations. These are traceability gaps, not claims of defects.

The implementation discrepancies recorded in [known limitations](known-limitations.md) should be treated as traceability concerns until corresponding tests or formal requirements are added.

## Identifier policy

Requirements use `FR-*`, quality observations use `NFR-*`, business rules use `BR-*`, and use cases use `UC-*`. New documentation must preserve these identifiers.
