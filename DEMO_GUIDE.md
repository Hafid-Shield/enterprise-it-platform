# Try Enterprise IT with sample data

Use the demo on [http://localhost:8080](http://localhost:8080/). The password for every account below is `EnterpriseDemo!42`. Use **Sign out** before switching accounts. The labels **Alpha IT** and **Beta IT** are separate fictional companies.

For a fresh run, start Docker Desktop, open a terminal in the Enterprise IT repository, and run:

```powershell
docker compose -f docker-compose.yml -f compose.demo.yml up --build -d
```

Wait for Keycloak and the services to finish starting. The optional Compose file loads sample rows without overwriting existing records. Restarting does not reset sample records you have already changed. To repeat a decision, create a new request.

## First test: does a new rejection reach the employee?

1. Sign in as **alpha-employee**. Open **Purchasing → Request a purchase**. Enter `USB-C hub test`, quantity `1`, and a short reason. Click **Submit request**. **My purchase requests** should show that exact item as **PENDING**.
2. Sign out. Sign in as **alpha-purchasing** or **alpha-admin**. In **Purchasing → Purchase requests**, find **USB-C hub test**. Click **Reject** and wait for **REJECTED** in that row. The decision buttons disappear after a decision.
3. Sign out. Sign back in as **alpha-employee**. **My purchase requests** should show **REJECTED** and the time it was decided. Open **Notifications** and wait a few seconds. Look for **Your purchase request for USB-C hub test was rejected.** Use **Mark read** to check that the inbox records you read it.
4. Repeat with a different name and click **Approve** instead. Expect **APPROVED** and an approval notification. An approval does not create an order until someone clicks **Create order**.

If the reviewer row still says **PENDING**, the rejection was not saved. Read the error shown on that page before checking the inbox. If it says **REJECTED**, check that the employee username matches the requester and look at the notification message, not only the timestamp.

## Who does what?

| Username | Where to go | Try this |
|---|---|---|
| `alpha-admin` | All ten workspaces | Assign an open support ticket, approve a different person's software request, or assign a spare asset. |
| `alpha-hr` | Company & employees | Add a department, then add a person to that department. The employee profile does not create a Keycloak password. To put a staff member on the assignment picker, select Eligible technician when creating their profile and provision their technician login in Keycloak. |
| `alpha-employee` | Software access, IT support, Purchasing, Notifications | Submit your own requests and read your own inbox. |
| `alpha-technician` | IT support | Resolve **Demo laptop fan is noisy**, which is already assigned to you. Only the assigned technician can record its repair. |
| `alpha-purchasing` | Purchasing and Suppliers | Decide an employee’s request, create an order after approval, then record a delivery update. |
| `alpha-finance` | Finance | Approve **DEMO-INV-101**, then mark it paid. |
| `alpha-auditor` | Audit and Documents | Read Alpha's audit log and download the sample attachment. |
| `beta-admin` | Same tools as Alpha's admin, for Beta only | Check that you see **BETA-DEMO-01** and never **ALPHA-DEMO-01**. |

## One test for each workspace

| Workspace | Account | Action and expected result |
|---|---|---|
| Company & employees | `alpha-hr` | Add **Demo Facilities**, then add a fictional employee using the department picker. The employee appears in the directory. |
| Equipment | `alpha-admin` | Assign **ALPHA-DEMO-02** to **alpha-employee**, open **History**, then return it. The asset is available, and history records both actions. |
| Software access | `alpha-admin` | Approve a new software request. Select **Record access granted**, then **Record access removed**. The employee sees both changes in **My software requests**. These buttons record work done by IT. |
| IT support | `alpha-admin`, then `alpha-technician` | Assign **Demo monitor stays dark** to **alpha-technician**. As that technician, choose **Record repair**, enter a note, and resolve it. |
| Purchasing | `alpha-purchasing` | Approve a new request and choose **Create order** with **Demo North Office**. Enter an agreed total of **129.95** and currency **USD**. A second order for the same request should be refused. For an older order missing its price, use **Add agreed price** in **Purchase orders**. |
| Suppliers | `alpha-purchasing` | Find **Demo North Office** and choose **View orders**. Select **Items received**, enter how many arrived and the supplier's receipt reference, then save. If the order is split across shipments, each receipt uses its own reference. The order shows **PARTIAL** until all items have arrived. |
| Finance | `alpha-finance` | Record an invoice for that order with **129.95 USD**. Approve it, select **Mark paid**, then choose **Download PDF**. The PDF shows the invoice number, total, and **PAID** status. An invoice with a different amount stays pending. |
| Documents | `alpha-auditor` | Download **demo-dock-invoice.txt**. As admin, upload a small sample file and download it again. |
| Notifications | `alpha-employee` | Follow the rejection test above, then mark the message read. |
| Audit | `alpha-auditor` | Make a change as an admin, such as uploading a document. Sign in as the auditor and look for the corresponding action and actor in the audit log. |

The demo records payment status without transferring money. Purchase decisions generate in-app notifications. Email delivery is a separate feature. Successful changes sent through the gateway appear in Audit. If the Audit service cannot save an event after a retry, the gateway reports it in its service logs.

## Repeat the role and company checks

After `docker compose up -d --wait` succeeds, run the role verification script against the local demo. It signs in through Keycloak, calls the same gateway routes as the frontend, and creates uniquely named QA records. Use demo data only.

With Node.js and Playwright installed, set `ENTERPRISE_IT_DEMO_PASSWORD` to the demo password above and run `node scripts/verify-demo-roles.mjs`. Set `PLAYWRIGHT_MODULE` to the installed Playwright module path when it is outside this repository, or `ENTERPRISE_IT_BROWSER` to use an installed Chromium-based browser.
