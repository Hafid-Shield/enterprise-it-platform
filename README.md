# Enterprise IT Platform

Microservices for managing company IT equipment, software, support, and purchasing.

## Run the infrastructure

Run `docker compose up --build` from the repository root.

- Config Server: http://localhost:8888/discovery-service/default
- Eureka dashboard: http://localhost:8761/
- API Gateway: http://localhost:8080/
- Service settings: `infrastructure/config-server/src/main/resources/configurations/`

Run `docker compose down` to stop the services.

## Company & Employee API

This API is for local development. Keycloak and company membership checks are pending.
Use demo data only.

- POST /api/companies with {"name":"Demo Company"}
- POST /api/companies/{companyId}/departments with {"name":"IT"}
- POST /api/employees with companyId, departmentId, fullName, and jobTitle
- GET /api/employees?companyId={companyId}

Send these requests through the API Gateway on port 8080.
