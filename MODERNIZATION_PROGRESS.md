# Backend Modernization Progress

This document tracks the incremental Spring Boot modernization of the backend
microservices. Each related change must be validated and committed separately.

## Baseline

- Services: `cadastral`, `discovery`, `gateway`, and `transacional`.
- Declared Java version: 21 across all four Maven projects.
- Declared Spring Boot version: 3.4.2 across all four Maven projects.
- Declared Spring Cloud version: 2024.0.0 across all four Maven projects.
- Existing tests are concentrated in `cadastral` and `transacional`; `discovery`
  and `gateway` currently contain application-context smoke tests.
- The source contains Portuguese identifiers/comments/messages mixed with
  English. Student-facing documentation may remain Portuguese, while source
  code and comments will be standardized to English.
- No business rules, API contracts, persistence mappings, or messaging
  contracts have been changed by the modernization work yet.

## Validation environment limitation

The default `java` command reports JDK 17, while the Maven projects require
Java 21. JDK 25 is installed at `/usr/lib/jvm/java-25-openjdk`, but Maven is not
installed. Only `gateway` currently contains Maven Wrapper scripts, and its
`gateway/.mvn/wrapper/maven-wrapper.properties` file is missing. A complete
compile and test baseline must be repeated after a supported JDK and
reproducible Maven Wrapper execution are available.

## Completed tasks

| Task | Commit | Validation |
| --- | --- | --- |
| Baseline and modernization tracking document | `d7ba830` | Repository inspection completed; runtime validation blocked by JDK/Maven availability |
| Record baseline commit in progress tracking | `f4d53dc` | Documentation diff checked successfully |
| Remove duplicate validation dependency from `cadastral` | `0443c48` | Maven POM diff checked; full build blocked by JDK/Maven availability |
| Replace console output with structured logs | `20e1c44` | Diff checked; no direct console output remains in `cadastral` or `transacional` main Java sources; full build blocked by JDK/Maven availability |
| Translate reservation scheduler identifiers | `15ecb43` | References searched and diff checked; full build blocked by JDK/Maven availability |
| Correct internal `UserDetails` implementation naming | `c30f85a` | All references searched and diff checked; full build blocked by JDK/Maven availability |
| Translate internal booking resource identifiers | `73b6330` | External `/forcar/cancelamento/{idReserva}` path preserved; diff checked; full build blocked by JDK/Maven availability |
| Remove unused imports from `BookingResource` | `594e0ba` | Static reference review and diff check passed; full build blocked by JDK/Maven availability |
| Remove duplicate `UserService` injection | `6e4332b` | Diff check passed; constructor injection retained; full build blocked by JDK/Maven availability |

## Outstanding work

- Establish JDK 21 and Maven Wrapper validation for every service.
- Restore or generate a valid Maven Wrapper configuration for every service.
- Normalize Maven dependency declarations.
- Remediate warnings and console output.
- Add regression coverage before high-risk service refactoring.
- Standardize source code and comments in English.
- Evaluate a coordinated future JDK baseline update.

