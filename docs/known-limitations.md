# Known Implementation Limitations and Discrepancies

The repository already contains a detailed [business-logic audit](business-logic-audit.md). The following findings are carried into the academic documentation because they affect the AS-IS interpretation. They are documented, not corrected, as requested.

- Transacional can publish `BOOKING` and `RENTED` accommodation status values, while the Cadastral status update DTO has a smaller accepted vocabulary. Cross-service status compatibility therefore requires verification.
- The expiration scheduler has a scheduled method with a default delay, but no separate operational schedule specification was found.
- Booking cancellation, check-in, payment, and invitation operations expose broad role-level access; the audit identifies cases where ownership or authenticated-user identity is not fully checked in the service layer.
- Invitation creation adds a guest participation record before invitation response according to the audited implementation, which affects the conceptual interpretation of invitation lifecycle.
- Booking capacity checks and accommodation status changes are not documented as using an atomic database lock or conditional update; concurrent booking behavior is therefore unresolved.
- Cadastral accommodation messages may create transactional snapshots repeatedly; idempotency semantics require further verification.
- User deactivation changes a status field, while the audited authentication path does not consistently reject unavailable users.
- Price/payment calculations and the meaning of rental duration require clarification from domain stakeholders; the audit notes that `rentalMonths` is not used in the observed calculation.
- `GET /accommodations` and `/accommodations/search` have different filtering behavior; public exposure of unavailable records through the former must be treated as an implementation detail, not a business requirement.

These findings should be linked to future requirements or defect work rather than silently normalized in diagrams.
