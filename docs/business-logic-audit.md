# Imovato Backend Business-Logic Audit

## Result

The backend has several critical inconsistencies. The booking lifecycle is not currently safe enough for production: authorization, state transitions, expiry handling, and cross-service synchronization can all produce invalid or contradictory data.

## Critical findings

### 1. Role checks are inconsistent and likely reject valid users

User authorities are created as `ROLE_ADMINISTRATOR`, `ROLE_HOST`, and `ROLE_GUEST` ([UserDetailsImpl.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/config/security/UserDetailsImpl.java:34)).

However, many endpoints use `hasRole('ROLE_ADMINISTRATOR')` or `hasAnyRole('ROLE_HOST')`. Spring automatically adds the `ROLE_` prefix, so these checks become `ROLE_ROLE_ADMINISTRATOR`, etc.

Affected examples:

- [AccommodationResource.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/resources/AccommodationResource.java:70)
- [BookingResource.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/resources/BookingResource.java:50)

This can make administrator and host endpoints inaccessible while some guest endpoints remain accessible.

### 2. Accommodation status events use incompatible enums

Transactional status supports:

```text
AVAILABLE, UNAVAILABLE, BOOKING, RENTED
```

Cadastral status supports only:

```text
AVAILABLE, UNAVAILABLE
```

The transactional service sends `BOOKING` and `RENTED` ([AccommodationStatusSender.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/sender/AccommodationStatusSender.java:20)), but cadastral attempts to deserialize them into its smaller enum ([AccommodationStatusUpdateDto.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/dto/AccommodationStatusUpdateDto.java:5)).

This will cause RabbitMQ message-conversion failures and leave the two services out of sync.

### 3. Reservation expiration is not operational

The expiration job has `@Scheduled` but no schedule configuration ([ExpiredReservationCancellationScheduler.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/scheduler/ExpiredReservationCancellationScheduler.java:33)).

Additionally, no `@EnableScheduling` was found. Therefore unpaid bookings may remain in `WAITING_PAYMENT` indefinitely, keeping properties blocked.

### 4. Any authorized user can cancel any booking

The cancel endpoint permits guests and hosts ([BookingResource.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/resources/BookingResource.java:119)), but `cancelBooking` performs no ownership or participant check ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:311)).

It also allows cancellation of already canceled, confirmed, or rented bookings and always makes the accommodation available again.

### 5. Check-in has no booking-state or user authorization validation

Any authenticated guest can call check-in for any booking. The service verifies only that all participants paid ([RentServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/RentServiceImpl.java:37)).

It does not verify:

- the caller belongs to the booking;
- the booking is `CONFIRMED`;
- the rental dates are valid;
- the booking has not already been checked in;
- a rent does not already exist.

The accommodation status is changed in memory but never explicitly saved or published after check-in ([RentServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/RentServiceImpl.java:74)).

## High-severity findings

### 6. Payment identity can be spoofed

The payment endpoint accepts `userId` from the URL ([BookingResource.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/resources/BookingResource.java:127)).

The service checks that the supplied ID is a participant, but does not compare it to the authenticated user ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:350)). A guest can therefore trigger payment for another participant.

Expired and `RENTED` bookings are also not rejected.

### 7. Invite creation does not verify booking ownership

Any guest with the appropriate role can create invites for any booking ([BookingResource.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/resources/BookingResource.java:142)).

`createBookingInvite` checks the property type and capacity, but not whether the caller is the booking owner ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:422)).

### 8. Invited participants are added before accepting the invite

The guest is inserted into `booking.guests` immediately when the invite is created ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:444)).

A declined invite changes only the invite status; it does not remove the participant. This means declined or abandoned invitations:

- consume capacity;
- increase the number of required payments;
- affect each participant’s share;
- may prevent the booking from being confirmed.

### 9. Booking creation allows inconsistent participant data

The request does not enforce that:

- `guestIds` is non-null or non-empty;
- the booking owner is included;
- guest IDs are unique;
- guests are active;
- guests have an allowed role.

`guestIds` is dereferenced without validation ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:285)).

### 10. Concurrent bookings can exceed capacity

Capacity is checked and then the accommodation is marked as booked without database locking or an atomic conditional update ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:217)).

Two simultaneous requests can both observe an available property and create bookings.

### 11. Transactional accommodation updates can overwrite newer state

Every cadastral accommodation message creates and saves a new transactional snapshot ([AccommodationReceiver.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/receiver/AccommodationReceiver.java:21)).

A delayed cadastral event can overwrite a transactional `BOOKING` or `RENTED` status with `AVAILABLE`, re-opening a property that is already reserved.

### 12. Deactivated users can still authenticate

User deactivation only changes `stats` to `UNAVAILABLE` ([UserResource.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/resources/UserResource.java:237)).

Authentication still loads the user without checking that status ([UserDetailsServiceImpl.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/config/security/UserDetailsServiceImpl.java:22)), and `UserDetailsImpl.isEnabled()` always returns `true` ([UserDetailsImpl.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/config/security/UserDetailsImpl.java:73)).

## Medium-severity findings

- Payment and rent price use the property price divided by participant count, but `rentalMonths` is ignored ([BookingServiceImpl.java](../transacional/src/main/java/br/edu/unipampa/imovato/transacional/service/impl/BookingServiceImpl.java:379)). It is unclear whether the property price is monthly or the full rental amount.
- Invite share amounts are calculated when the invite is created, but existing invites are not recalculated when participants are added or removed.
- Booking and cancellation operations are not consistently transactional, while database updates and RabbitMQ events are separate operations.
- Public `GET /accommodations` returns all records, while `/search` filters only `AVAILABLE` properties. This may expose inactive or unavailable properties ([AccommodationResource.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/resources/AccommodationResource.java:200)).
- User profile endpoints expose broad user lookup capabilities to all authenticated roles, including lookup by email ([UserResource.java](../cadastral/src/main/java/br/edu/unipampa/imovato/cadastral/resources/UserResource.java:99)).

## Test status

The existing tests could not run because the project is configured for Java 25, while the available JDK does not support release 25:

```text
Fatal error compiling: release version 25 not supported
```

The current tests also do not cover the main defects above: authorization ownership, concurrent booking, expired payments, declined invites, repeated check-in, cross-service status messages, or deactivated-user authentication.

## Recommended remediation order

1. Fix role naming consistently across all services.
2. Define and enforce one shared accommodation-status contract.
3. Enable and configure expiration processing.
4. Add authorization checks for booking cancellation, invites, payments, and check-in.
5. Formalize booking/invite/payment state transitions.
6. Make booking creation atomic and concurrency-safe.
7. Prevent inactive users from authenticating.
8. Clarify whether price is monthly or total and update payment calculations.
9. Add regression and integration tests for each state transition.
10. Introduce reliable event delivery or reconciliation between cadastral and transactional data.
