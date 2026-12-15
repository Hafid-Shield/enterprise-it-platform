# Enterprise IT permissions for Spring Shield

This is the permission list for the current Enterprise IT MVP. All actions apply within the signed-in user's company. **Own** means the signed-in employee's own records. **All signed-in roles** means the seven supported roles in the MVP.

| Service | Action | Who can do it today |
|---|---|---|
| Company & Employees | View company | All signed-in roles |
| Company & Employees | Add or list departments, add or list employees, edit, move, or deactivate an employee | HR, Company Admin |
| Company & Employees | List eligible technicians | Company Admin |
| Equipment | Register or list assets, assign or return an asset, view assignment history | Company Admin |
| Equipment | View my equipment | All signed-in roles, own only |
| IT Support | Report a problem, view my tickets | All signed-in roles, own only |
| IT Support | View the company queue, assign or reassign an unresolved ticket | Company Admin. The technician must be eligible and from the same company. |
| IT Support | View assigned tickets, record a repair | Technician sees their assigned queue. The repair route accepts Technician or Company Admin, and the service requires the caller to be the assigned technician. |
| Software Access | Request software, view my requests | All signed-in roles, own only |
| Software Access | Review and decide requests | Company Admin. The requester cannot decide their own request. |
| Software Access | Record software access granted or removed after approval | Company Admin |
| Purchasing | Request a purchase, view my requests | All signed-in roles, own only |
| Purchasing | View and decide company requests, create orders, add missing order pricing | Purchasing, Company Admin. The requester cannot decide their own request. An order needs an approved request. |
| Purchasing | View purchase orders | Purchasing, Finance, Company Admin |
| Suppliers | View suppliers and supplier orders | Purchasing, Finance, Company Admin |
| Suppliers | Register suppliers, view and record delivery updates | Purchasing, Company Admin |
| Finance | View, record, approve, download invoice PDFs, or mark approved invoices paid | Finance, Company Admin |
| Documents | List and download company attachments | Technician, Purchasing, Finance, Auditor, Company Admin |
| Documents | Upload a company attachment | Technician, Purchasing, Finance, Company Admin |
| Notifications | View and mark my notifications read | All signed-in roles, own only |
| Notifications | Send a notification manually | Company Admin |
| Audit | View company audit entries | Auditor, Company Admin |

## First Shield integration

Use **reassign technician** as the first protected action. Start with the existing company-admin policy. Enterprise IT supplies the verified identity, company, and action. The service keeps checking ticket state and technician eligibility. Shield's runtime decision can then be tested with a signed-in demo account before and after an admin changes its grant.

Keycloak authenticates the user. Employee-record deactivation currently excludes them from the technician assignment list. Keycloak account deactivation and session revocation are separate work. The MVP uses fixed gateway rules today. Runtime Shield grants are a planned integration.

Policy source: [TenantPolicy.java](infrastructure/api-gateway/src/main/java/com/enterpriseit/gateway/security/TenantPolicy.java). Tested user flows: [role verification script](scripts/verify-demo-roles.mjs). The table describes current authorization, including routes beyond the tested scenarios.
