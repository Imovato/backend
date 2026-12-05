# AWS Deployment

This file is a short entry point for the operational procedure. The complete sequence is in [deploy/README.md](../deploy/README.md); the deployment topology is documented in [deployment architecture](deployment-architecture.md).

The repository procedure uses an Ubuntu EC2 instance, a private PostgreSQL RDS instance, RabbitMQ and the application services in Docker Compose, and only the Gateway exposed on port 80.

At a high level:

1. Create an EC2 instance, Elastic IP, and security group with TCP 80 public and TCP 22 restricted to the operator’s IP.
2. Create a private PostgreSQL RDS instance in the same VPC and allow TCP 5432 only from the EC2 security group.
3. Clone the selected branch and run deploy/ec2-bootstrap.sh.
4. Populate /opt/imovato/app/.env with strong database, RabbitMQ, Eureka, and JWT values.
5. Create the cadastral and transacional schemas in RDS.
6. Start docker-compose.prod.yml and validate the migration job, services, and Gateway.
7. Run the demonstration seed if required.

Never commit RDS passwords, JWT secrets, SSH keys, or environment files. Keep RDS private. Take an RDS snapshot and verify the EBS/swap state before changing the EC2 instance.

For a private RDS connection from a workstation, use an SSH tunnel:

~~~bash
ssh -i ~/imovato-mvp-key.pem -N \
  -L 5433:YOUR_RDS_ENDPOINT:5432 \
  ubuntu@YOUR_ELASTIC_IP
~~~
