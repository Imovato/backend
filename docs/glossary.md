# Glossary

| Term | Meaning in this system |
|---|---|
| Accommodation | Property offered for rent and managed by the Cadastral service. |
| Booking / reservation | Transactional record representing a request or reservation for an accommodation. |
| Rent | Transactional record associated with a booking after check-in/rental processing. |
| Guest booking | Participant record connecting a user to a reservation. |
| Booking invite | Invitation for another user to participate in a booking. |
| Host | User associated with accommodation ownership/management. |
| Outbox event | Persisted event waiting to be published to RabbitMQ. |
| Cadastral | Service responsible for users, authentication, and accommodations. |
| Transacional | Service responsible for booking and rental operations. |
| Discovery | Eureka service registry. |
| Gateway | Spring Cloud Gateway entry point. |
| Source version | Version metadata used when synchronizing replicated entities between services. |
| Status version | Version metadata used for accommodation status synchronization. |

Enum values and lifecycle details are documented in [domain model](domain-model.md) and [business rules](business-rules.md).
