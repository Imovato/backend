# Business Rules

The rules below are stated conservatively from implementation and tests. They are not presented as externally approved business requirements.

| ID | Rule | Evidence |
|---|---|---|
| BR-001 | Accommodation creation requires the configured registration validations and is initialized as available. | `AccommodationResource`, `ValidationsRegisterAccommodation`, `AccommodationStats` |
| BR-002 | Accommodation creation and modification require an Administrator or Host role. | `AccommodationResource` annotations |
| BR-003 | Public accommodation retrieval excludes accommodations marked unavailable. | `AccommodationResource.getById`, search services |
| BR-004 | Administrative accommodation search may include unavailable properties. | `AccommodationResource.searchForAdministration` |
| BR-005 | Accommodation ownership/authorization is checked before modification and deletion. | `AccommodationServiceImpl.validateAuthorizationUser` |
| BR-006 | User and accommodation changes produce synchronization events. | Cadastral senders and Transacional receivers |
| BR-007 | Booking creation validates dates, minimum rental duration, capacity/guest rules, conflicts, and accommodation state where applicable. | `BookingServiceImpl`, validation classes, business-rule tests |
| BR-008 | A booking can be paid through the payment gateway abstraction and can proceed to check-in/rental processing. | booking/rent services and payment tests |
| BR-009 | Booking cancellation may trigger refund behavior and accommodation status changes. | `CancellationService`, `RefundService`, sender |
| BR-010 | Expired reservations are scanned periodically and cancelled by the scheduler. | `ExpiredReservationCancellationScheduler` |
| BR-011 | Invitation and guest relationships enforce duplicate-prevention constraints in production migrations. | V1 migration and invitation services |
| BR-012 | Invitation operations are subject to participant/ownership/status checks. | `InviteServiceImpl` and invite tests |
| BR-013 | Events are first persisted as outbox records and later published by a scheduled publisher. | outbox classes in both services |

Exact thresholds and all exception conditions must be read from the referenced implementations and tests; this document intentionally does not invent values.
