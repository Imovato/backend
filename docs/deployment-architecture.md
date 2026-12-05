# Deployment Architecture

## Local development

The local Compose topology includes PostgreSQL, RabbitMQ, Discovery, Cadastral, Transacional, and Gateway on a bridge network. Gateway publishes port `8080`; Discovery publishes `8761`; PostgreSQL and RabbitMQ expose their development ports. Accommodation uploads are mounted under `.local-data/uploads`.

See [local-deployment.puml](diagrams/deployment/local-deployment.puml).

## Production-like Compose topology

The production Compose file runs RabbitMQ, Discovery, Cadastral, Transacional, and Gateway, plus a Flyway migration job. Gateway publishes port `80`. PostgreSQL is referenced externally through environment variables, while uploads and RabbitMQ data are mounted from a configured data directory.

See [production-deployment.puml](diagrams/deployment/production-deployment.puml).

## Important distinction

The production-like file is repository evidence of a deployment arrangement, not proof that it is the production environment. The repository also contains AWS/EC2/RDS documentation. Availability, autoscaling, backup, TLS termination, secret management, and network isolation are not established as formal requirements by the implementation.
