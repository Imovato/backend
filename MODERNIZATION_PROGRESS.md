# Backend Modernization Progress

This document tracks the incremental Spring Boot modernization of the backend
microservices. Each related change must be validated and committed separately.

## Baseline

- Services: `cadastral`, `discovery`, `gateway`, and `transacional`.
- Declared Java version: 25 across all four Maven projects.
- Declared Spring Boot version: 4.2.0 across all four Maven projects.
- Declared Spring Cloud version: 2026.0.0 across all four Maven projects.
- Existing tests are concentrated in `cadastral` and `transacional`; `discovery`
  and `gateway` currently contain application-context smoke tests.
- The source contains Portuguese identifiers/comments/messages mixed with
  English. Student-facing documentation may remain Portuguese, while source
  code and comments will be standardized to English.
- No business rules, API contracts, persistence mappings, or messaging
  contracts have been changed by the modernization work yet.

## Validation environment limitation

The default `java` command may report JDK 17, while the project uses the
installed Java 25 LTS runtime at `/usr/lib/jvm/java-25-openjdk`. Maven 3.9.9 is
available at `/tmp/apache-maven-3.9.9`. Only `gateway` currently contains Maven
Wrapper scripts, and its `gateway/.mvn/wrapper/maven-wrapper.properties` file is
missing. A Java 25 baseline is therefore available for local validation, while
reproducible Maven Wrapper setup remains future work.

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
| Restore the missing booking `UserService` import and pin JaCoCo versions | `9778006`, `1f4362c` | Warning-enabled compilation passes on JDK 21 |
| Align invite and repository test fixtures | `f3bd7ef`, `9a4ebbf` | Transaction and repository tests pass on JDK 21 |
| Align cadastral service/resource contracts and tests | `8752913` | Cadastral test suite passes: 67 tests, 0 failures, 0 errors |
| Remove framework test warnings and disable unavailable Eureka test registration | `65f6aad` | Gateway and discovery smoke tests pass without framework warning output |
| Standardize institutional Java package roots and source paths | `543aa4e`, `24d6a13`, `76e9ded`, `c42b797` | All services compile and tests report the new `br.edu.unipampa.imovato` packages |
| Standardize Maven coordinates and institutional test email data | `13f973b` | Legacy package roots and placeholder domains are absent from tracked source |
| Remove stale empty package directories and generated build output | `064a763` | No empty source package directories, legacy package declarations, or stale generated package metadata remain |
| Scan and remove redundant Spring constructor autowiring | `a828854` | Maven/Javac warning-enabled compilation and all four test suites pass with no constructor `@Autowired` findings |
| Resolve Spring Language Server injection and unused-code diagnostics | `282ef48` | All four services compile cleanly; all 77 tests pass; redundant constructor/field injection and reported unused imports/fields were removed |
| Align all services with the Spring Boot 3.5 generation | `bba5cbb` | Boot 3.5.16 and Cloud 2025.0.3 compile on Java 21; all 77 tests pass; Gateway uses the non-deprecated WebFlux server starter |
| Upgrade all services to Spring Boot 4.2 and Cloud 2026.0 | `7aebe98` | Boot 4.2.0 and Cloud 2026.0.0 compile on Java 21; all 77 tests pass; Boot 4 JPA test imports and AMQP Jackson 3 converters are aligned |
| Migrate transactional HTTP integration to RestClient | `cd8f934` | Transactional service compiles without deprecation warnings and all 8 transactional tests pass; AMQP RabbitTemplate dependencies are explicit |
| Standardize the Java runtime on Java 25 LTS | `c6d32fb` | Maven compilation and all 77 tests pass on Java 25.0.5; Docker build/runtime images and VS Code runtime configuration are aligned to Java 25 |

## Outstanding work

- Restore or generate a valid Maven Wrapper configuration for every service.
- Normalize Maven dependency declarations.
- Continue source-language cleanup for remaining Portuguese identifiers/comments.
- Add regression coverage before high-risk service refactoring.
- Standardize source code and comments in English.
- Evaluate a coordinated future JDK baseline update.

