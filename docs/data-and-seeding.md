# Demonstration Data and Seeding

The deploy/seed-demo-data.sh script creates fictional data for shared-housing demonstrations. It creates two properties for each of ten UNIPAMPA campuses: Alegrete, Bagé, Caçapava do Sul, Dom Pedrito, Itaqui, Jaguarão, Santana do Livramento, São Borja, São Gabriel, and Uruguaiana.

The properties vary by room type, shared housing, apartments, monthly price, room and bathroom count, maximum occupancy, pets, and house rules. Addresses, people, and offers are fictional.

## Run the seed

Local:

~~~bash
BASE_URL=http://localhost bash deploy/seed-demo-data.sh
~~~

AWS, from the EC2 instance:

~~~bash
BASE_URL=http://YOUR_ELASTIC_IP bash deploy/seed-demo-data.sh
~~~

The script registers or reuses demonstration accounts, authenticates the host, and creates properties through the API. Default credentials are:

- Host: demo.host@imovato.local / ImovatoDemoHost2026!
- Guest: demo.guest@imovato.local / ImovatoDemoGuest2026!

These credentials are public and development-only. Override them with HOST_EMAIL, HOST_PASSWORD, GUEST_EMAIL, and GUEST_PASSWORD when necessary.

The seed is idempotent by property title and removes two generic properties from the previous version.

## Database organization

The MVP uses a PostgreSQL database configured through the environment. The services use logical schemas:

- cadastral: users, roles, and accommodations
- transacional: booking and rental data

On a new database, create the schemas before starting the services, or use the SQL in docker/postgres/init for local development. The formal persistence description is in [data architecture](data-architecture.md).
