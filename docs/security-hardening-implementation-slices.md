# Backend Security Hardening Implementation Slices

## Goal

Prevent private credentials, password hashes, bearer tokens, and unnecessary
personal data from being written to logs or returned by backend APIs. Changes
are intentionally split into small, independently validated commits.

The unrelated pre-existing `.bashrc` worktree change must not be included in
these commits.

## Risk inventory

- Both JWT filters log `UserDetails`; the cadastral implementation includes a
  password hash in its generated `toString()`.
- JWT parsing logs exception messages, which may contain security-sensitive
  token details.
- User endpoints return JPA `User` entities directly, exposing persistence
  fields unless serialization happens to exclude them.
- Development configuration contains committed credentials and a committed
  Sonar token.
- Development SQL logging is enabled and can expose application data in logs.

## Implementation slices

### Slice 0 — Tracking document

- Add this document and keep it updated after every completed slice.
- Commit independently before production-code changes.

### Slice 1 — Sensitive logging

- Remove identity, password, token, and parser-detail logging.
- Replace direct console output with safe structured logging.
- Add focused regression coverage or static checks for sensitive log content.

Status: completed. Cadastral passed 69 tests in-process; transacional passed
10 tests. Java 25 compilation and the sensitive-value scan passed. The normal
forked cadastral Surefire run remains unreliable in this environment (the
forked JVM exited with code 134), so the cadastral suite was validated with
`-DforkCount=0`.

### Slice 2 — Model stringification and serialization

- Prevent password hashes from appearing in `User` and `UserDetailsImpl`
  string representations.
- Add defense-in-depth JSON exclusion for password fields.
- Add regression tests for string and JSON representations.

Status: completed. `SensitiveDataSerializationTest` passes all 3 tests.

### Slice 3 — Sanitized user API responses

- Stop returning JPA `User` entities from user endpoints.
- Return explicit response DTOs containing only approved fields.
- Preserve password-bearing DTOs only for write/authentication requests.

Status: completed. `UserResourceTest` passes all 12 tests from a clean
temporary module copy. User read/update responses now use a sanitized DTO, and
the regular user update path re-encodes the submitted password before saving.

### Slice 4 — Configuration hygiene

- Remove tracked tokens and hardcoded credentials.
- Require environment-backed secrets for runtime configuration.
- Remove unsafe JWT secret fallbacks and disable SQL logging by default.
- Document credential revocation/rotation as an operational follow-up.

Status: completed. Tracked runtime credentials, unsafe JWT defaults, the
Sonar token, and the tracked `transacional/.env` file were removed. Local
configuration now uses `.env.local` placeholders, and development SQL output
is disabled by default.

### Slice 5 — Final regression checks

- Add repeatable repository scans for sensitive logging and tracked secrets.
- Run all backend test suites and review the complete diff.

Status: completed. The repeatable scan is available at
`tool/security_scan.sh`.

## Validation

Use the repository Java 25 runtime when available:

```bash
JAVA_HOME=/usr/lib/jvm/java-25-openjdk mvn test
```

For every slice, also run `git diff --check`, inspect the slice-only diff, and
verify that no unrelated worktree changes are staged.

## Operational follow-up

The Sonar token previously committed in `application-dev.yml` must be revoked
and replaced outside the repository. Any database, messaging, Eureka, or JWT
credentials reused from tracked configuration must also be rotated. The
administrator credentials previously stored in the tracked cadastral `.env`
file must also be rotated if they were used.

## Commit sequence

1. `docs(backend): define security hardening implementation slices`
2. `fix(security): redact credentials and identity data from logs`
3. `fix(cadastral): prevent password hashes from escaping model boundaries`
4. `fix(cadastral): return sanitized user response DTOs`
5. `fix(config): remove committed credentials and unsafe secret defaults`
6. `test(backend): add security regression checks`

## Final verification

```bash
./tool/security_scan.sh
```

The cadastral suite passed 72 tests from a clean temporary copy, the
transacional suite passed 10 tests, and the new password serialization tests
passed 3 tests. The standard forked cadastral Surefire run remains unreliable
in this environment; in-process execution with `-DforkCount=0` was used.
