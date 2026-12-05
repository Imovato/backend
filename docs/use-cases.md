# Use Cases

## Use-case diagram

See [system-use-cases.puml](diagrams/system/system-use-cases.puml). Role checks are represented as actor participation; the implementation remains authoritative for exact authorization.

## UC-001 — Authenticate user

- **Primary actor:** Unauthenticated client
- **Trigger:** Client submits credentials to `POST /auth`.
- **Preconditions:** User credentials are supplied in the request body.
- **Main scenario:** Cadastral validates credentials, creates a JWT, and returns `JwtDTO`.
- **Alternative/exception flows:** Invalid credentials or validation failures return an error response according to the security configuration.
- **Postcondition:** Client possesses a token usable in protected requests.
- **Rules:** FR-001.

## UC-002 — Register accommodation

- **Primary actor:** Host or Administrator
- **Trigger:** Multipart request to `POST /accommodations`.
- **Preconditions:** Authenticated user has the required role; multipart data contains `dados` and `images`.
- **Main scenario:** Parse and normalize JSON, validate registration, assign identifier and authenticated host, initialize availability, persist accommodation/images, publish synchronization event, return `201 Created`.
- **Alternative/exception flows:** Validation failure returns a client error; persistence or image failures propagate through application exception handling.
- **Postcondition:** Accommodation is persisted and available to the service unless later status changes occur.
- **Rules:** BR-001, BR-002, BR-005.

## UC-003 — Search accommodations

- **Primary actor:** Client
- **Trigger:** `GET /accommodations` or `GET /accommodations/search`.
- **Preconditions:** None established for public query methods.
- **Main scenario:** Service applies optional filters, maps entities to DTOs, and returns `200 OK`.
- **Alternative flow:** Invalid accommodation type returns an empty list in the resource implementation.
- **Postcondition:** Matching public accommodation representations are returned.
- **Rules:** BR-003, BR-004.

## UC-004 — Create and manage booking

- **Primary actor:** Guest or Administrator
- **Trigger:** Booking endpoint request.
- **Preconditions:** Authenticated role, valid accommodation/user synchronization data, and valid booking dates/details.
- **Main scenario:** Validate business rules, persist booking/guest information, and return the booking representation.
- **Alternative/exception flows:** Date, duration, capacity, conflict, state, authorization, and not-found exceptions are converted by the transactional exception handler.
- **Postcondition:** Booking state is persisted.
- **Rules:** BR-007, BR-008.

## UC-005 — Pay/check in/cancel booking

- **Primary actor:** Guest, Host, or Administrator depending on operation
- **Trigger:** Payment, check-in, or cancellation endpoint.
- **Main scenario:** Authorize the operation, apply booking lifecycle rules, invoke payment/refund abstractions when applicable, update related records, and publish accommodation status changes.
- **Alternative/exception flows:** Conflicts, forbidden operations, invalid state, and missing records are reported as defined by domain exceptions.
- **Postcondition:** Booking and related rental/accommodation state reflect the operation.
- **Rules:** BR-008, BR-009, BR-010.

## UC-006 — Manage booking invitation

- **Primary actor:** Guest, Host, or Administrator
- **Trigger:** Invitation creation, response, listing, or cancellation endpoint.
- **Main scenario:** Validate ownership/participant/status rules and persist or update the invitation/guest relationship.
- **Alternative/exception flows:** Duplicate, forbidden, invalid, and missing invitation cases use dedicated exception types.
- **Postcondition:** Invitation and guest participation state is updated.
- **Rules:** BR-011, BR-012.

## Include/extend semantics

No mandatory `include` or optional `extend` relationship is asserted unless a reusable mandatory or optional interaction is directly supported by the implementation. Role authorization and validation are modeled as constraints in textual specifications rather than artificially forcing UML relationships.
