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

## Run the MVP demo

1. Run `docker compose up --build -d` from this repository.
2. Open http://localhost:8080/ after the services register with Eureka.
3. Create a company and department, add an employee, and add a laptop. Select the employee and the laptop in their lists, then click **Assign**. Click **Return equipment** to make it available again.

From PowerShell, run `./scripts/smoke-mvp.ps1` to check this workflow against the running stack. The script creates fresh demo records each time.

## Software access API

Use the gateway on port 8080. An employee and reviewer must exist in the company.

- POST /api/software-requests with companyId, employeeId, softwareName, and reason.
- GET /api/software-requests?companyId={companyId} to view requests and their status.
- PUT /api/software-requests/{id}/decision?companyId={companyId} with reviewerId and outcome (APPROVED or REJECTED).

The decision records who reviewed the request and when. Use demo accounts until login and reviewer permissions are wired in.

## IT Support API

Use the gateway on port 8080 with demo employees.

- POST /api/support-tickets with companyId, reporterId, title, and description.
- GET /api/support-tickets?companyId={companyId} to see tickets and their status.
- PUT /api/support-tickets/{id}/assignment?companyId={companyId} with technicianId.
- PUT /api/support-tickets/{id}/repair?companyId={companyId} with technicianId and note.

A ticket goes from OPEN to ASSIGNED to RESOLVED. The repair must identify the assigned technician. The demo takes employee IDs from the request until login and role checks are added.

## Purchasing API

- POST /api/purchase-requests with companyId, employeeId, itemName, quantity, and reason.
- GET /api/purchase-requests?companyId={companyId} to list requests.
- PUT /api/purchase-requests/{id}/decision?companyId={companyId} with reviewerId and outcome (APPROVED or REJECTED).

New requests are pending. A different employee from the same company can review a request once. This is a demo workflow. Reviewer permissions and supplier delivery integration are still pending.

- POST /api/purchase-orders with companyId, requestId, and supplierName creates one order from an approved request.
- GET /api/purchase-orders?companyId={companyId} lists orders. The demo stores the supplier name on the order.

## Supplier, Finance, Documents, Notifications, and Audit

These APIs use the gateway on port 8080. Complete request examples are in `scripts/smoke-mvp.ps1`.

| Service | Demo endpoints |
|---|---|
| Supplier | `POST /api/suppliers` registers a supplier company contact, and `GET /api/suppliers?companyId=...` lists them. `GET /api/suppliers/{id}/orders?companyId=...` lists the supplier’s orders. `POST /api/supplier-deliveries` records a status and expected date for an order belonging to that supplier, and `GET /api/supplier-deliveries?companyId=...` lists the updates. |
| Finance | `POST /api/invoices` records an invoice for an existing order. List with `GET /api/invoices?companyId=...`, approve with `PUT /api/invoices/{id}/approval?companyId=...`, and record payment with `PUT /api/invoices/{id}/payment?companyId=...`. Payment only follows approval. |
| Documents | `POST /api/documents` receives `companyId`, `filename`, and `contentBase64` (up to 1 MiB decoded). List metadata with `GET /api/documents?companyId=...`. Download the original bytes with `GET /api/documents/{id}/content?companyId=...`. |
| Notifications | `POST /api/notifications` creates an in-app notification for one recipient. List with `GET /api/notifications?companyId=...&employeeId=...`. Mark it read with `PUT /api/notifications/{id}/read` and the same query parameters. |
| Audit | `POST /api/audit-events` appends an actor, action, and resource to the audit log. List entries with `GET /api/audit-events?companyId=...`. |

Payments are status records, not money transfers. Notification and audit records are submitted through the API in this version. A message broker, email delivery, and Keycloak enforcement are future work. Company and employee IDs are inputs for the demo, so use sample data only.
