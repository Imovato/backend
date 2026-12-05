# Database migrations

Flyway runs the SQL files in this directory before the application services
start in the production Compose deployment.

The first deployment automatically baselines the existing non-empty RDS
database at version `0`. Future schema changes must be added as versioned
files, for example `V1__critical_consistency_schema.sql`.

Migrations must be forward-only, idempotent where practical, and safe for
existing data. Never use destructive statements to make a migration pass.
