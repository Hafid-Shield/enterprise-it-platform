# Enterprise IT Platform

Microservices for managing company IT equipment, software, support, and purchasing.

## Run the infrastructure

Run `docker compose up --build` from the repository root.

- Config Server: http://localhost:8888/discovery-service/default
- Eureka dashboard: http://localhost:8761/
- API Gateway: http://localhost:8080/
- Service settings: `infrastructure/config-server/src/main/resources/configurations/`

Run `docker compose down` to stop the services.

## Keycloak account deactivation

HR marks an employee inactive in Enterprise IT. The gateway checks that status on every protected request. A background task in the Company & Employee service disables the matching Keycloak account and ends its Keycloak sessions. It matches both the company ID and employee ID and retries if Keycloak is unavailable.

A new local Docker Compose installation imports the `enterprise-it-offboarding` service account. For an existing Keycloak realm, use its admin console to create an OpenID Connect client with that name. Enable client authentication and service accounts, and disable the interactive flows. In the client's **Service account roles** tab, assign `manage-users` and `query-users` from the `realm-management` client. Add `kc-admin-api` as a default client scope and keep the `roles` scope. In **Realm settings → User profile**, add or keep `company_id` and `employee_id` as single-valued attributes with 36-character values that only administrators can view and edit. Each person's Keycloak account needs both IDs from Enterprise IT. Set `KEYCLOAK_OFFBOARDING_SECRET` to the client secret before starting Compose. The built-in Compose secret is for the local demo.

## Sign in and try it

For preloaded sample data and a walkthrough for every role, see [the demo guide](DEMO_GUIDE.md).

Start the stack with the command above. Open http://localhost:8080/ and select **Sign in with Keycloak**. Use one of the local demo accounts below. All demo accounts use the password `EnterpriseDemo!42`.

| Account | Company | Permission examples |
|---|---|---|
| alpha-admin | Alpha IT | Manage departments, employees, and equipment. Assign support and review software requests. |
| alpha-hr | Alpha IT | Manage departments and employees. |
| alpha-employee | Alpha IT | Report a problem, request software or a purchase, and see their own inbox. |
| alpha-technician | Alpha IT | View assigned tickets with reporter and department details, and record their own assigned repairs. |
| alpha-purchasing | Alpha IT | Review purchase requests, create orders, and manage suppliers. |
| alpha-finance | Alpha IT | Review invoices and record payment. |
| alpha-auditor | Alpha IT | Read company audit entries. |
| beta-admin | Beta IT | Manage Beta IT. |

The gateway checks the signed company ID, employee ID, and role for every business route. For example, HR cannot approve a purchase, and Alpha's admin cannot use Beta's company ID. An employee cannot submit a report using another person's employee ID. The browser uses a session and a CSRF token for writes. API clients can use signed Keycloak access tokens for the gateway audience.

Docker Compose builds the Angular app and serves it from the gateway on port 8080. The browser workspace has screens for all ten business services, with actions shown by role. Use the gateway URL for Keycloak sign-in. Accounts and sample company records are for local development. Company provisioning and audit ingestion are internal operations, so the gateway denies public company creation and audit writes. Existing business containers and databases stay on the Compose network without published ports.

The local realm imports on the first run. For frontend-only builds, run `npm --prefix frontend ci` and `npm --prefix frontend run build`. Run the gateway tests with `mvn -f infrastructure/api-gateway/pom.xml test`.
## Software access API

Use the gateway on port 8080. An employee and reviewer must exist in the company.

- POST /api/software-requests with companyId, employeeId, softwareName, and reason.
- GET /api/software-requests?companyId={companyId} to view requests and their status.
- PUT /api/software-requests/{id}/decision?companyId={companyId} with reviewerId and outcome (APPROVED or REJECTED).

The decision records who reviewed the request and when. The reviewing user must be signed in with the company admin role.

## IT Support API

Use the gateway on port 8080 with demo employees.

- POST /api/support-tickets with companyId, reporterId, title, and description.
- GET /api/support-tickets?companyId={companyId} to see the company queue as an admin.
- GET /api/support-tickets/assigned?companyId={companyId}&employeeId={employeeId} to see the signed-in technician's assigned tickets.
- PUT /api/support-tickets/{id}/assignment?companyId={companyId} with technicianId.
- PUT /api/support-tickets/{id}/repair?companyId={companyId} with technicianId and note.

A ticket goes from OPEN to ASSIGNED to RESOLVED. Assignments require an eligible company technician, and the repair must identify the signed-in technician assigned to that ticket. The gateway checks that the reporter or repairing technician ID matches the signed-in user.

## Purchasing API

- POST /api/purchase-requests with companyId, employeeId, itemName, quantity, and reason.
- GET /api/purchase-requests?companyId={companyId} to list requests.
- PUT /api/purchase-requests/{id}/decision?companyId={companyId} with reviewerId and outcome (APPROVED or REJECTED).

New requests are pending. A different employee from the same company with purchase review permission can decide once.

- POST /api/purchase-orders with companyId, requestId, and supplierName creates one order from an approved request.
- GET /api/purchase-orders?companyId={companyId} lists orders. The demo stores the supplier name on the order.

## Supplier, Finance, Documents, Notifications, and Audit

These APIs use the gateway on port 8080.

| Service | Demo endpoints |
|---|---|
| Supplier | `POST /api/suppliers` registers a supplier company contact, and `GET /api/suppliers?companyId=...` lists them. `GET /api/suppliers/{id}/orders?companyId=...` lists the supplier’s orders. `POST /api/supplier-deliveries` records a status and expected date for an order belonging to that supplier, and `GET /api/supplier-deliveries?companyId=...` lists the updates. |
| Finance | `POST /api/invoices` records an invoice for an existing order. List with `GET /api/invoices?companyId=...`, approve with `PUT /api/invoices/{id}/approval?companyId=...`, and record payment with `PUT /api/invoices/{id}/payment?companyId=...`. Payment only follows approval. |
| Documents | `POST /api/documents` receives `companyId`, `filename`, and `contentBase64` (up to 1 MiB decoded). List metadata with `GET /api/documents?companyId=...`. Download the original bytes with `GET /api/documents/{id}/content?companyId=...`. |
| Notifications | `POST /api/notifications` creates an in-app notification for one recipient. List with `GET /api/notifications?companyId=...&employeeId=...`. Mark it read with `PUT /api/notifications/{id}/read` and the same query parameters. |
| Audit | List entries with `GET /api/audit-events?companyId=...` as a company admin or auditor. |

Payments are status records, not money transfers. Purchasing sends an in-app notification to the requester after approval or rejection. Company admins can also create in-app notifications. Audit writes are reserved for internal integrations. Purchase decisions are delivered directly to Notifications. A general event broker and email delivery are still pending.
