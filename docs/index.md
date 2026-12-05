# Imovato Backend Software Documentation

This documentation describes the implemented backend as observed in the repository. It is an AS-IS reverse-engineering record; statements are based on source code, configuration, migrations, tests, and existing repository documentation.

## Contents

- [System overview](system-overview.md)
- [Glossary](glossary.md)
- [Functional requirements](functional-requirements.md)
- [Non-functional requirements](non-functional-requirements.md)
- [Business rules](business-rules.md)
- [Use cases](use-cases.md)
- [Software architecture](software-architecture.md)
- [Domain model](domain-model.md)
- [Business processes](business-processes.md)
- [Data architecture](data-architecture.md)
- [API documentation](api-documentation.md)
- [Deployment architecture](deployment-architecture.md)
- [Requirements traceability](requirements-traceability.md)
- [Known limitations and discrepancies](known-limitations.md)
- Service documentation: [discovery](services/discovery.md), [gateway](services/gateway.md), [cadastral](services/cadastral.md), [transacional](services/transacional.md)
- [PlantUML diagrams](diagrams/README.md)

## Evidence convention

**Verified** means directly observed in source code, configuration, migrations, tests, or repository documentation. **Inferred** means a reasonable interpretation of implementation evidence. **Unresolved** identifies behavior that cannot be established reliably from the repository.

## Scope and limitations

The documentation does not define a new architecture, add requirements, or certify quality attributes. It records implemented behavior and identifies gaps. Existing operational documents remain useful for setup and deployment procedures, especially [local development](local-development.md), [AWS deployment](aws-deployment.md), and [troubleshooting](troubleshooting.md).
