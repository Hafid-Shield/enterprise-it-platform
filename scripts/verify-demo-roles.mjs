import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { createRequire } from 'node:module';
import { setTimeout as wait } from 'node:timers/promises';

// Run only against the local Enterprise IT demo. Each run creates fresh records.
const require = createRequire(import.meta.url);
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const base = 'http://localhost:8080';
const password = process.env.ENTERPRISE_IT_DEMO_PASSWORD;
assert(password, 'Set ENTERPRISE_IT_DEMO_PASSWORD to the local demo password from README.md');
const stamp = randomUUID().slice(0, 8);
const browser = await chromium.launch({ executablePath: process.env.ENTERPRISE_IT_BROWSER });
const failures = [];
let executedChecks = 0;

async function login(role) {
    const context = await browser.newContext();
    const page = await context.newPage();
    await page.goto(base);
    await page.getByRole('link', { name: 'Sign in with Keycloak' }).click();
    await page.locator('#username').fill(role);
    await page.locator('#password').fill(password);
    await page.locator('#kc-login').click();
    await page.getByRole('button', { name: 'Sign out' }).waitFor();
    const response = await context.request.get(base + '/session');
    assert.equal(response.status(), 200, role + ' session');
    return { context, page, ...(await response.json()) };
}

async function call(user, method, route, { query, data, status } = {}) {
    const url = new URL(route, base);
    for (const [name, value] of Object.entries(query || {})) url.searchParams.set(name, value);
    const response = await user.context.request.fetch(url.href, {
        method, data, headers: method === 'GET' ? undefined : { [user.csrfHeader]: user.csrfToken }
    });
    if (status) assert.equal(response.status(), status, method + ' ' + route);
    else assert(response.ok(), method + ' ' + route + ' returned ' + response.status() + ': ' + await response.text());
    return response;
}

function scope(user) { return { companyId: user.companyId }; }
function inbox(user) { return { ...scope(user), employeeId: user.employeeId }; }
async function list(user, route, query = scope(user)) {
    return (await call(user, 'GET', route, { query })).json();
}
async function check(name, test) {
    const filter = process.env.ENTERPRISE_IT_TEST_FILTER;
    if (filter && !name.includes(filter)) return;
    executedChecks++;
    try { await test(); console.log('PASS ' + name); }
    catch (error) { failures.push(name); console.error('FAIL ' + name + ': ' + error.message); }
}

try {
    const accounts = {};
    for (const name of ['admin', 'hr', 'employee', 'technician', 'purchasing', 'finance', 'auditor']) {
        accounts[name] = await login('alpha-' + name);
    }
    const { admin, hr, employee, technician, purchasing, finance, auditor } = accounts;
    const beta = await login('beta-admin');
    assert.notEqual(admin.companyId, beta.companyId);
    console.log('PASS all eight demo accounts signed in');

    await check('HR creates, edits, moves and deactivates an employee in the real workspace', async () => {
        const departments = '/api/companies/' + hr.companyId + '/departments';
        const name = 'QA Department ' + stamp;
        await call(hr, 'POST', departments, { data: { name } });
        const department = (await list(hr, departments, {})).find(row => row.name === name);
        assert(department);
        const fullName = 'QA Employee ' + stamp;
        await call(hr, 'POST', '/api/employees', {
            data: { ...scope(hr), departmentId: department.id, fullName, jobTitle: 'QA Analyst', supportTechnician: true }
        });
        const record = (await list(hr, '/api/employees')).find(row => row.fullName === fullName);
        assert(record);
        const nextDepartment = 'QA Destination ' + stamp;
        await call(hr, 'POST', departments, { data: { name: nextDepartment } });
        const target = (await list(hr, departments, {})).find(row => row.name === nextDepartment);
        assert(target);

        const page = hr.page;
        await page.getByRole('navigation', { name: 'Workspaces' })
            .getByRole('button', { name: 'Company & employees' }).click();
        await page.getByRole('button', { name: 'Refresh', exact: true }).click();
        const employees = page.getByRole('table', { name: 'Employees', exact: true });
        const rowFor = name => employees.getByRole('row').filter({ hasText: name });
        const action = page.getByRole('region', { name: 'Selected action' });
        await rowFor(fullName).getByRole('button', { name: 'Edit employee' }).click();
        assert.equal(await action.getByLabel('Full name').inputValue(), fullName);
        assert.equal(await action.getByLabel('Job title').inputValue(), 'QA Analyst');
        const updatedName = fullName + ' Updated';
        await action.getByLabel('Full name').fill(updatedName);
        await action.getByLabel('Job title').fill('Senior QA Analyst');
        await action.getByRole('button', { name: 'Save employee' }).click();
        const updated = rowFor(updatedName);
        await updated.getByText('Senior QA Analyst', { exact: true }).waitFor();

        await updated.getByRole('button', { name: 'Move department' }).click();
        const select = action.getByLabel('New department');
        await select.selectOption(target.id);
        await action.getByRole('button', { name: 'Save department' }).click();
        await updated.getByText(nextDepartment, { exact: true }).waitFor();

        const employeePath = '/api/employees/' + record.id;
        const changes = [
            [employeePath, { fullName: updatedName, jobTitle: 'Forbidden edit' }],
            [employeePath + '/department', { departmentId: department.id }],
            [employeePath + '/deactivation', undefined],
        ];
        for (const [route, data] of changes) {
            await call(employee, 'PUT', route, { query: scope(employee), data, status: 403 });
            await call(beta, 'PUT', route, { query: scope(hr), data, status: 403 });
            await call(beta, 'PUT', route, { query: scope(beta), data, status: 404 });
        }
        const betaDepartment = (await list(beta, '/api/companies/' + beta.companyId + '/departments', {}))[0];
        assert(betaDepartment, 'Beta demo needs a department');
        await call(hr, 'PUT', employeePath + '/department', {
            query: scope(hr), data: { departmentId: betaDepartment.id }, status: 404
        });
        const technicians = '/api/companies/' + admin.companyId + '/technicians';
        assert((await list(admin, technicians, {})).some(row => row.id === record.id));

        await updated.getByRole('button', { name: 'Deactivate employee' }).click();
        await action.getByRole('button', { name: 'Confirm deactivation for ' + updatedName }).click();
        await updated.getByText('Inactive', { exact: true }).waitFor();
        assert.equal(await updated.getByRole('button').count(), 0);
        assert(!(await list(admin, technicians, {})).some(row => row.id === record.id));
        const saved = (await list(hr, '/api/employees')).find(row => row.id === record.id);
        assert.equal(saved.active, false);
        assert.equal(saved.departmentId, target.id);
        assert.equal(saved.fullName, updatedName);
        await call(hr, 'PUT', employeePath, { query: scope(hr), data: changes[0][1], status: 409 });
    });

    if (process.env.ENTERPRISE_IT_OFFBOARDING_LOGIN) {
        await check('HR deactivation blocks existing access and fresh Keycloak login', async () => {
            const username = process.env.ENTERPRISE_IT_OFFBOARDING_LOGIN;
            const departing = await login(username);
            const route = '/api/employees/' + departing.employeeId + '/deactivation';
            await call(hr, 'PUT', route, { query: scope(hr) });
            await call(departing, 'GET', '/session', { status: 403 });
            await call(departing, 'GET', '/api/companies/' + departing.companyId, { status: 403 });

            const context = await browser.newContext();
            try {
                const page = await context.newPage();
                await page.goto(base);
                await page.getByRole('link', { name: 'Sign in with Keycloak' }).click();
                for (let attempt = 0; attempt < 12; attempt++) {
                    await page.locator('#username').fill(username);
                    await page.locator('#password').fill(password);
                    await page.locator('#kc-login').click();
                    if (page.url().includes('/realms/enterprise-it/login-actions/')) {
                        const error = await page.locator('#input-error, #input-error-username, .alert-error').allTextContents();
                        assert(error.some(text => /disabled|invalid/i.test(text)), error.join(' '));
                        return;
                    }
                    await wait(3000);
                    await page.goto(base);
                    await page.getByRole('link', { name: 'Sign in with Keycloak' }).click();
                }
                assert.fail('Fresh authentication still succeeded in Keycloak');
            } finally {
                await context.close();
            }
        });
    }

    await check('Admin assigns and returns equipment with history', async () => {
        const assetTag = 'QA-' + stamp;
        await call(admin, 'POST', '/api/equipment', { data: { ...scope(admin), assetTag, name: 'QA laptop' } });
        const asset = (await list(admin, '/api/equipment')).find(row => row.assetTag === assetTag);
        assert(asset);
        const resource = '/api/equipment/' + asset.id;
        await call(admin, 'PUT', resource + '/assignment', { query: scope(admin), data: { employeeId: employee.employeeId } });
        assert((await list(admin, '/api/equipment')).some(row => row.id === asset.id && row.employeeId === employee.employeeId));
        const mine = '/api/equipment/mine';
        const page = employee.page;
        await page.getByRole('button', { name: 'My equipment', exact: true }).click();
        await page.getByRole('button', { name: 'Refresh', exact: true }).click();
        const table = page.getByRole('table', { name: 'My assigned equipment' });
        await table.getByText(assetTag, { exact: true }).waitFor();
        assert((await list(employee, mine, inbox(employee))).some(row => row.id === asset.id));
        assert(!(await list(hr, mine, inbox(hr))).some(row => row.id === asset.id));
        await call(employee, 'GET', mine, { query: { ...inbox(employee), employeeId: hr.employeeId }, status: 403 });
        await call(employee, 'GET', mine, { query: { ...inbox(employee), companyId: beta.companyId }, status: 403 });
        await call(beta, 'GET', mine, { query: inbox(employee), status: 403 });
        await call(employee, 'GET', '/api/equipment', { query: scope(employee), status: 403 });
        await call(admin, 'DELETE', resource + '/assignment', { query: scope(admin) });
        assert(!(await list(employee, mine, inbox(employee))).some(row => row.id === asset.id));
        await page.getByRole('button', { name: 'Refresh', exact: true }).click();
        await table.getByText(assetTag, { exact: true }).waitFor({ state: 'hidden' });
        assert.equal((await list(admin, resource + '/history')).length, 2);
    });

    await check('Employee requests software and admin records access changes', async () => {
        const softwareName = 'QA software ' + stamp, route = '/api/software-requests';
        await call(employee, 'POST', route, { data: { ...inbox(employee), softwareName, reason: 'Role test' } });
        const record = (await list(admin, route)).find(row => row.softwareName === softwareName);
        assert(record);
        await call(admin, 'PUT', route + '/' + record.id + '/decision', {
            query: scope(admin), data: { reviewerId: admin.employeeId, outcome: 'APPROVED' }
        });
        assert((await list(admin, route)).some(row => row.id === record.id && row.status === 'APPROVED'));
        const page = employee.page;
        await page.getByRole('button', { name: 'Software access', exact: true }).click();
        await page.getByRole('button', { name: 'Refresh', exact: true }).click();
        const ownRequests = page.getByRole('table', { name: 'My software requests', exact: true });
        await ownRequests.getByRole('row').filter({ hasText: softwareName })
            .getByText('APPROVED', { exact: true }).waitFor();
        const mine = route + '/mine';
        const access = route + '/' + record.id + '/access';
        await call(employee, 'PUT', access, { query: scope(employee),
            data: { actorId: employee.employeeId, status: 'GRANTED' }, status: 403 });
        await call(admin, 'PUT', access, { query: scope(admin),
            data: { actorId: employee.employeeId, status: 'GRANTED' }, status: 403 });
        await call(beta, 'PUT', access, { query: scope(admin),
            data: { actorId: beta.employeeId, status: 'GRANTED' }, status: 403 });
        await call(admin, 'PUT', access, { query: scope(admin), data: { actorId: admin.employeeId, status: 'REVOKED' }, status: 409 });
        for (const status of ['GRANTED', 'REVOKED']) {
            await call(admin, 'PUT', access, { query: scope(admin), data: { actorId: admin.employeeId, status } });
            await page.getByRole('button', { name: 'Refresh', exact: true }).click();
            await ownRequests.getByRole('row').filter({ hasText: softwareName }).getByText(status, { exact: true }).waitFor();
        }
        assert(!(await list(hr, mine, inbox(hr))).some(row => row.id === record.id));
        await call(hr, 'GET', mine, { query: { ...scope(hr), employeeId: employee.employeeId }, status: 403 });
        await call(beta, 'GET', mine, { query: inbox(employee), status: 403 });
    });

    await check('Employee reports, admin assigns, technician repairs, employee reads notification', async () => {
        const title = 'QA ticket ' + stamp, route = '/api/support-tickets';
        await call(employee, 'POST', route, { data: { ...scope(employee), reporterId: employee.employeeId, title, description: 'QA laptop does not charge.' } });
        const ticket = (await list(admin, route)).find(row => row.title === title);
        assert(ticket);
        await call(hr, 'PUT', route + '/' + ticket.id + '/assignment', {
            query: scope(hr), data: { technicianId: technician.employeeId }, status: 403
        });
        await call(admin, 'PUT', route + '/' + ticket.id + '/assignment', {
            query: scope(admin), data: { technicianId: technician.employeeId }
        });
        assert((await list(technician, route + '/assigned', inbox(technician))).some(row => row.id === ticket.id));
        const department = (await list(admin, '/api/companies/' + admin.companyId + '/departments', {}))[0];
        const created = await call(admin, 'POST', '/api/employees', {
            data: { ...scope(admin), departmentId: department.id, fullName: 'QA relief technician ' + stamp,
                jobTitle: 'Technician', supportTechnician: true }
        });
        const relief = (await created.json()).id;
        const assignment = route + '/' + ticket.id + '/assignment';
        await call(admin, 'PUT', assignment, {
            query: scope(admin), data: { technicianId: employee.employeeId }, status: 409
        });
        const adminPage = admin.page;
        await adminPage.getByRole('button', { name: 'IT support', exact: true }).click();
        await adminPage.getByRole('button', { name: 'Refresh', exact: true }).click();
        const adminRow = adminPage.getByRole('table', { name: 'Support tickets', exact: true })
            .getByRole('row').filter({ hasText: title });
        const action = adminPage.getByRole('region', { name: 'Selected action' });
        async function reassign(employeeId) {
            await adminRow.getByRole('button', { name: 'Reassign technician' }).click();
            await action.getByLabel('Technician').selectOption(employeeId);
            await action.getByRole('button', { name: 'Reassign technician' }).click();
            await adminPage.getByText('Technician reassigned.', { exact: true }).waitFor();
        }
        await reassign(relief);
        assert((await list(admin, route)).some(row => row.id === ticket.id && row.technicianId === relief));
        assert(!(await list(technician, route + '/assigned', inbox(technician))).some(row => row.id === ticket.id));
        await call(technician, 'PUT', route + '/' + ticket.id + '/repair', {
            query: scope(technician), data: { technicianId: technician.employeeId, note: 'Former technician attempt' }, status: 409
        });
        await reassign(technician.employeeId);
        assert((await list(technician, route + '/assigned', inbox(technician))).some(row => row.id === ticket.id));
        await call(technician, 'PUT', route + '/' + ticket.id + '/repair', {
            query: scope(technician), data: { technicianId: technician.employeeId, note: 'Replaced the faulty adapter.' }
        });
        const repaired = (await list(technician, route + '/assigned', inbox(technician))).find(row => row.id === ticket.id);
        assert.equal(repaired?.status, 'RESOLVED');
        assert.equal(repaired.repairNote, 'Replaced the faulty adapter.');
        await call(admin, 'PUT', assignment, {
            query: scope(admin), data: { technicianId: relief }, status: 409
        });
        await call(admin, 'PUT', '/api/employees/' + relief + '/deactivation', { query: scope(admin) });
        const mine = route + '/mine';
        const page = employee.page;
        await page.getByRole('button', { name: 'IT support', exact: true }).click();
        await page.getByRole('button', { name: 'Refresh', exact: true }).click();
        const reported = page.getByRole('table', { name: 'My tickets', exact: true })
            .getByRole('row').filter({ hasText: title });
        await reported.getByText('RESOLVED', { exact: true }).waitFor();
        await reported.getByText('Replaced the faulty adapter.', { exact: true }).waitFor();
        assert(!(await list(hr, mine, inbox(hr))).some(row => row.id === ticket.id));
        await call(hr, 'GET', mine, { query: { ...scope(hr), employeeId: employee.employeeId }, status: 403 });
        await call(beta, 'GET', mine, { query: inbox(employee), status: 403 });
        let messages = [];
        for (let attempt = 0; attempt < 15 && !messages.length; attempt++) {
            messages = (await list(employee, '/api/notifications', inbox(employee))).filter(row => row.message.includes(title));
            if (!messages.length) await wait(2000);
        }
        assert.equal(messages.length, 1);
        const notification = messages[0];
        await call(employee, 'PUT', '/api/notifications/' + notification.id + '/read', { query: inbox(employee) });
        assert((await list(employee, '/api/notifications', inbox(employee))).some(row => row.id === notification.id && row.status === 'READ'));
    });

    const legacyOrderId = process.env.ENTERPRISE_IT_LEGACY_ORDER_ID;
    if (legacyOrderId) {
        await check('Purchasing fills missing legacy pricing once', async () => {
            const route = '/api/purchase-orders';
            const legacy = (await list(purchasing, route)).find(row => row.id === legacyOrderId);
            assert(legacy && legacy.agreedTotal === null && legacy.currency === null);
            const priceRoute = route + '/' + legacy.id + '/pricing';
            const data = { agreedTotal: 88.50, currency: 'USD' };
            await call(finance, 'PUT', priceRoute, { query: scope(finance), data, status: 403 });
            await call(beta, 'PUT', priceRoute, { query: scope(beta), data, status: 404 });

            const page = purchasing.page;
            await page.getByRole('button', { name: 'Purchasing', exact: true }).click();
            const row = page.getByRole('table', { name: 'Purchase orders', exact: true })
                .getByRole('row').filter({ has: page.getByText(legacy.itemName, { exact: true }) });
            await row.getByRole('button', { name: 'Add agreed price', exact: true }).click();
            await page.getByLabel('Agreed order total', { exact: true }).fill('88.50');
            await page.getByLabel('Currency code', { exact: true }).fill('USD');
            const [saved] = await Promise.all([
                page.waitForResponse(response => new URL(response.url()).pathname === priceRoute
                    && response.request().method() === 'PUT'),
                page.getByRole('button', { name: 'Save agreed price', exact: true }).click(),
            ]);
            assert.equal(saved.status(), 204, 'Pricing form response');
            await row.getByText('USD', { exact: true }).waitFor();
            const priced = (await list(purchasing, route)).find(entry => entry.id === legacy.id);
            assert.equal(priced.agreedTotal, 88.50);
            await call(purchasing, 'PUT', priceRoute, { query: scope(purchasing), data, status: 409 });
        });
    }

    let order, delivery;
    await check('Purchasing approves a request and creates a priced order', async () => {
        const itemName = 'QA purchase ' + stamp, route = '/api/purchase-requests';
        const supplierName = 'QA Supplier ' + stamp;
        await call(employee, 'POST', route, {
            data: { ...inbox(employee), itemName, quantity: 3, reason: 'Laptop replacement' }
        });
        const request = (await list(purchasing, route)).find(row => row.itemName === itemName);
        assert(request);
        await call(purchasing, 'PUT', route + '/' + request.id + '/decision', {
            query: scope(purchasing), data: { reviewerId: purchasing.employeeId, outcome: 'APPROVED' }
        });
        await call(purchasing, 'POST', '/api/suppliers', { data: { ...scope(purchasing), name: supplierName, contactEmail: 'qa@example.test' } });
        const supplier = (await list(purchasing, '/api/suppliers')).find(row => row.name === supplierName);
        assert(supplier);
        order = await (await call(purchasing, 'POST', '/api/purchase-orders', {
            data: { ...scope(purchasing), requestId: request.id, supplierName, agreedTotal: 129.95, currency: 'USD' }
        })).json();
        assert(order.id);
        assert.equal(order.agreedTotal, 129.95);
        assert.equal(order.currency, 'USD');
        delivery = { ...scope(purchasing), supplierId: supplier.id, orderId: order.id,
            status: 'DELIVERED', expectedAt: new Date().toISOString() };
    });

    await check('Purchasing records split deliveries and Finance pays only after all items arrive', async () => {
        assert(order, 'Purchase order fixture was not created');
        const route = '/api/invoices', invoiceNumber = 'QA-' + stamp;
        await call(finance, 'POST', route, { data: { ...scope(finance), orderId: order.id, invoiceNumber, amount: 129.95, currency: 'USD' } });
        const invoice = (await list(finance, route)).find(row => row.invoiceNumber === invoiceNumber);
        assert(invoice);
        const approve = id => route + '/' + id + '/approval';
        await call(finance, 'PUT', approve(invoice.id), { query: scope(finance), status: 409 });
        assert((await list(finance, route)).some(row => row.id === invoice.id && row.status === 'PENDING'));

        const deliveryRoute = '/api/supplier-deliveries';
        const receiptReference = 'QA-first-' + stamp;
        const supplierPage = purchasing.page;
        await supplierPage.getByRole('button', { name: 'Suppliers', exact: true }).click();
        const form = supplierPage.getByRole('heading', { name: 'Record a delivery update', exact: true })
            .locator('..');
        await form.getByLabel('Supplier', { exact: true }).selectOption(delivery.supplierId);
        await form.getByLabel('Purchase order', { exact: true }).selectOption(order.id);
        await form.getByLabel('Delivery status', { exact: true }).selectOption('DELIVERED');
        await form.getByLabel('Delivery date', { exact: true }).fill(new Date().toISOString().slice(0, 16));
        await form.getByLabel('Quantity received (for items received)', { exact: true }).fill('1');
        await form.getByLabel('Receipt reference (for items received)', { exact: true }).fill(receiptReference);
        const [firstResponse] = await Promise.all([
            supplierPage.waitForResponse(response => new URL(response.url()).pathname === deliveryRoute
                && response.request().method() === 'POST'),
            form.getByRole('button', { name: 'Save update', exact: true }).click(),
        ]);
        assert.equal(firstResponse.status(), 201);
        const partial = await firstResponse.json();
        assert.equal(partial.status, 'PARTIAL');
        assert.equal(partial.receivedQuantity, 1);
        await call(finance, 'PUT', approve(invoice.id), { query: scope(finance), status: 409 });
        for (const data of [
            { receivedQuantity: 1, receiptReference },
            { receivedQuantity: 3, receiptReference: 'QA-over-' + stamp },
        ]) {
            await call(purchasing, 'POST', deliveryRoute, { data: { ...delivery, ...data }, status: 409 });
        }

        const concurrent = await Promise.all(
            ['A', 'B'].map(suffix => purchasing.context.request.post(base + deliveryRoute, {
                data: { ...delivery, receivedQuantity: 2, receiptReference: 'QA-final-' + stamp + suffix },
                headers: { [purchasing.csrfHeader]: purchasing.csrfToken },
            })),
        );
        assert.deepEqual(concurrent.map(response => response.status()).sort(), [201, 409]);
        const receipts = (await list(purchasing, deliveryRoute)).filter(row => row.orderId === order.id);
        assert.equal(receipts.length, 2);
        assert.equal(receipts.reduce((sum, row) => sum + row.receivedQuantity, 0), 3);
        assert.equal(receipts.filter(row => row.status === 'DELIVERED').length, 1);

        for (const [suffix, amount, currency] of [['amount', 130, 'USD'], ['currency', 129.95, 'EUR']]) {
            const number = invoiceNumber + '-' + suffix;
            await call(finance, 'POST', route, { data: { ...scope(finance), orderId: order.id, invoiceNumber: number, amount, currency } });
            const mismatch = (await list(finance, route)).find(row => row.invoiceNumber === number);
            assert(mismatch);
            await call(finance, 'PUT', approve(mismatch.id), { query: scope(finance), status: 409 });
            assert((await list(finance, route)).some(row => row.id === mismatch.id && row.status === 'PENDING'));
        }
        await call(finance, 'PUT', approve(invoice.id), { query: scope(finance) });
        await call(finance, 'PUT', route + '/' + invoice.id + '/payment', { query: scope(finance) });
        assert((await list(finance, route)).some(row => row.id === invoice.id && row.status === 'PAID'));
        const pdfRoute = route + '/' + invoice.id + '/pdf';
        const pdf = await call(finance, 'GET', pdfRoute, { query: scope(finance) });
        assert.match(pdf.headers()['content-type'], /^application\/pdf/);
        assert.equal((await pdf.body()).subarray(0, 5).toString(), '%PDF-');
        await call(employee, 'GET', pdfRoute, { query: scope(employee), status: 403 });
        await call(beta, 'GET', pdfRoute, { query: scope(beta), status: 404 });
        const page = finance.page;
        await page.getByRole('button', { name: 'Finance', exact: true }).click();
        const invoiceRow = page.getByRole('table', { name: 'Invoices', exact: true })
            .getByRole('row').filter({ has: page.getByText(invoiceNumber, { exact: true }) });
        const [download] = await Promise.all([
            page.waitForEvent('download'),
            invoiceRow.getByRole('button', { name: 'Download PDF' }).click(),
        ]);
        assert.equal(download.suggestedFilename(), 'invoice-' + invoice.id + '.pdf');
    });

    await check('Auditor sees successful changes from their own company and downloads a document', async () => {
        const filename = 'qa-' + stamp + '.txt', body = 'Enterprise IT QA attachment ' + stamp;
        const auditRoute = '/api/audit-events';
        const previous = new Set((await list(auditor, auditRoute)).map(row => row.id));
        await call(employee, 'POST', '/api/documents', { data: { ...scope(employee), filename }, status: 403 });
        await call(admin, 'POST', '/api/documents', { data: { ...scope(admin), filename, contentBase64: Buffer.from(body).toString('base64') } });
        const document = (await list(auditor, '/api/documents')).find(row => row.filename === filename);
        assert(document);
        const route = '/api/documents/' + document.id + '/content';
        assert.equal(await (await call(auditor, 'GET', route, { query: scope(auditor) })).text(), body);
        await call(beta, 'GET', route, { query: scope(beta), status: 404 });

        const events = (await list(auditor, auditRoute)).filter(row => !previous.has(row.id));
        const upload = events.find(row => row.action === 'POST_DOCUMENTS' && row.actorId === admin.employeeId);
        assert(upload, 'Successful upload should be logged under the signed-in admin');
        assert(!events.some(row => row.action === 'POST_DOCUMENTS' && row.actorId === employee.employeeId));
        assert(!(await list(beta, auditRoute)).some(row => row.id === upload.id));
        await call(admin, 'POST', auditRoute, { data: { ...scope(admin) }, status: 403 });
        const page = auditor.page;
        await page.getByRole('button', { name: 'Audit', exact: true }).click();
        await page.getByRole('table', { name: 'Company audit log', exact: true })
            .getByText('POST_DOCUMENTS', { exact: true }).first().waitFor();
    });

    await check('Every account is denied a company it does not belong to', async () => {
        for (const user of Object.values(accounts)) {
            await call(user, 'GET', '/api/companies/' + user.companyId);
            await call(user, 'GET', '/api/companies/' + beta.companyId, { status: 403 });
        }
        await call(beta, 'GET', '/api/companies/' + beta.companyId);
        await call(beta, 'GET', '/api/companies/' + admin.companyId, { status: 403 });
        const cases = [
            [hr, '/api/employees'], [employee, '/api/purchase-requests/mine'],
            [technician, '/api/support-tickets/assigned'], [purchasing, '/api/purchase-orders'],
            [finance, '/api/invoices'], [auditor, '/api/audit-events'], [admin, '/api/equipment']
        ];
        for (const [user, route] of cases) {
            const query = /\/(mine|assigned)$/.test(route) ? inbox(user) : scope(user);
            await list(user, route, query);
            await call(user, 'GET', route, { query: { ...query, companyId: beta.companyId }, status: 403 });
        }
        await call(beta, 'GET', '/api/employees', { query: scope(admin), status: 403 });
        await call(hr, 'POST', '/api/employees', { data: { companyId: beta.companyId }, status: 403 });
        await call(technician, 'GET', '/api/support-tickets/assigned', { query: { ...scope(technician), employeeId: employee.employeeId }, status: 403 });
        await call(employee, 'GET', '/api/notifications', { query: { ...scope(employee), employeeId: hr.employeeId }, status: 403 });
    });

    assert(executedChecks > 0, 'No checks matched the test filter');
    assert.equal(failures.length, 0, failures.join(', '));
} finally {
    await browser.close();
}