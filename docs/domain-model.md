# Domain Model

## Conceptual model

The conceptual model separates business concepts from Spring and JPA mechanics. See [conceptual-domain.puml](diagrams/domain/conceptual-domain.puml).

Core concepts are User, Role, Accommodation, Booking, Rent, Guest Booking, and Booking Invite. Cadastral owns the authoritative accommodation/user records; Transacional maintains transactional representations and synchronized copies. This ownership distinction is inferred from package placement and messaging, not from a formal domain specification.

## Lifecycle enumerations

Observed enumerations include:

- Cadastral: `AccommodationStats`, `AccommodationType`, `UserStats`, `UserType`.
- Transacional: `StatusAccommodation`, `StatusReservation`, `InviteStatus`, `UserStats`, `UserType`.
- Outbox: `OutboxStatus` in both services.

The canonical state diagrams are [booking-state.puml](diagrams/behavior/booking-state.puml) and [invite-state.puml](diagrams/behavior/invite-state.puml). Transitions are limited to states and operations supported by the services/tests.

## Implementation model

See [cadastral-classes.puml](diagrams/services/cadastral-classes.puml) and [transacional-classes.puml](diagrams/services/transacional-classes.puml). Generated accessors and framework internals are omitted. Database foreign keys are not automatically interpreted as object composition or aggregation.
