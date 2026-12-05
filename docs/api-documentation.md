# API Documentation

The following inventory is derived from Spring resource classes. Gateway prefixes and route rewriting must be confirmed from the active Gateway configuration for externally visible paths.

## Cadastral service

| Method | Path | Authorization | Purpose |
|---|---|---|---|
| POST | `/auth` | Public | Authenticate and return JWT. |
| POST | `/users` | Public/implementation-defined | Create user. |
| GET | `/users` | Administrator | Paginated user list. |
| GET | `/users/email/{email}` | Administrator, Host, Guest | Find user by email. |
| GET | `/users/{id}` | Administrator, Host, Guest | Find user by ID. |
| PUT | `/users/{id}` | Administrator, Host, Guest | Update user. |
| DELETE | `/users/{id}` | Administrator, Host, Guest | Remove user. |
| GET | `/users/admin` | Administrator | Administrative user list. |
| GET | `/users/admin/{id}` | Administrator | Administrative user details. |
| PUT | `/users/admin/{id}` | Administrator | Administrative user update. |
| POST | `/users/admin/{id}/password-reset` | Administrator | Reset user password. |
| DELETE | `/users/admin/{id}` | Administrator | Deactivate user. |
| POST | `/accommodations` | Administrator, Host | Create multipart accommodation. |
| GET | `/accommodations` | Public/implementation-defined | List accommodations. |
| GET | `/accommodations/search` | Public/implementation-defined | Filter available accommodations. |
| GET | `/accommodations/admin/search` | Administrator | Filter accommodations for administration. |
| GET | `/accommodations/{id}` | Public/implementation-defined | Retrieve available accommodation. |
| PUT | `/accommodations/{id}` | Administrator, Host | Update accommodation. |
| DELETE | `/accommodations/{id}` | Administrator, Host | Delete accommodation. |
| GET | `/accommodations/images/{id}/{filename}` | Public/implementation-defined | Serve stored image. |
| POST | `/images` | Resource configuration | Upload image files. |

Accommodation creation/update use multipart parts named `dados` and optionally `images`; creation requires images according to the method signature. Search parameters are optional and include location, price, type, occupancy, pets, children, and shared-hosting filters.

## Transacional service

| Method | Path | Authorization | Purpose |
|---|---|---|---|
| GET | `/bookings/admin` | Administrator | Administrative booking search. |
| GET | `/bookings/admin/{id}` | Administrator | Administrative booking details. |
| PATCH | `/bookings/admin/{id}/cancel` | Administrator | Administrative cancellation. |
| POST | `/bookings` | Administrator, Guest | Create booking. |
| POST | `/bookings/checkin/{idBooking}` | Administrator, Guest | Check in. |
| GET | `/bookings/user/{userId}` | Administrator, Guest | List reserved properties by user. |
| GET | `/bookings/{id}` | Administrator, Guest, Host | Retrieve booking. |
| PATCH | `/bookings/{id}/cancel` | Administrator, Guest, Host | Cancel booking. |
| PATCH | `/bookings/{id}/pay` | Administrator, Guest | Pay booking. |
| POST | `/bookings/forcar/cancelamento/{idReserva}` | Administrator | Force cancellation. |
| POST | `/bookings/{bookingId}/invites` | Administrator, Guest | Create invitation. |
| GET | `/bookings/{bookingId}/invites` | Administrator, Guest, Host | List invitations. |
| GET | `/bookings/{id}/guests/count` | Administrator, Guest, Host | Count guests. |
| PATCH | `/invites/{inviteId}/respond` | Administrator, Guest, Host | Respond to invitation. |
| GET | `/invites/pending` | Administrator, Guest, Host | List pending invitations. |
| DELETE | `/invites/{inviteId}` | Administrator, Guest, Host | Cancel/remove invitation participation. |

## Error behavior

Cadastral exposes resource-specific error DTOs and exceptions. Transacional uses `RestExceptionHandler` and dedicated business exceptions, including booking and invitation conflict, forbidden, not-found, and bad-request variants. Exact response JSON should be verified against DTO classes and controller tests before treating it as a stable external contract.

## API evidence and limitations

OpenAPI annotations exist in business resources and Springdoc dependencies are declared. This document intentionally does not claim a generated OpenAPI file is authoritative. Request fields, response fields, validation annotations, and status codes must be read from the corresponding DTO/resource/exception classes.
