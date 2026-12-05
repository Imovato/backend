# Non-functional Requirements and Observations

No formal measurable quality targets were found. The table therefore separates observed implementation characteristics from requirements that remain unspecified.

| ID | Quality attribute | Observed implementation | Status |
|---|---|---|---|
| NFR-001 | Security | JWT filters, Spring Security, role-based method checks, password-related services, and sensitive-data tests exist. | Implemented mechanisms observed; security assurance not established. |
| NFR-002 | Interoperability | REST/JSON, Spring Cloud Gateway, Eureka, and RabbitMQ are used. | Implemented mechanisms observed. |
| NFR-003 | Reliability | Outbox persistence, retry-related timestamps/statuses, and scheduled publication exist. | Partial mechanism; delivery guarantees unspecified. |
| NFR-004 | Maintainability | Maven modules, package separation, DTOs, mappers, validation classes, and tests are present. | Observed characteristic; no target defined. |
| NFR-005 | Scalability | Services are independently packaged as containers and discovered through Eureka. | Architectural potential observed; scaling policy unspecified. |
| NFR-006 | Availability | Compose health checks exist for infrastructure and Discovery. | Local/runtime checks observed; availability target unspecified. |
| NFR-007 | Performance | Database filtering and selected indexes exist. | No response-time or throughput targets found. |
| NFR-008 | Data integrity | JPA mappings, uniqueness constraints, version fields, and Flyway consistency migrations exist. | Mechanisms observed; complete integrity audit pending. |
| NFR-009 | Observability | Discovery exposes an actuator health check in Compose. | Broader logging/metrics/tracing requirements unspecified. |

Unresolved targets include latency, throughput, availability percentage, recovery objectives, retention, backup, and disaster recovery.

Security and consistency findings that affect the AS-IS assessment are listed in [known limitations](known-limitations.md) and the existing [business-logic audit](business-logic-audit.md).
