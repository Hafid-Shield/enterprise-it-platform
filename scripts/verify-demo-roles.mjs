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
    return { context, ...(await response.json()) };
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

    await check('HR creates a department and employee', async () => {
        const departments = '/api/companies/' + hr.companyId + '/departments';
        const name = 'QA Department ' + stamp;
        await call(hr, 'POST', departments, { data: { name } });
        const department = (await list(hr, departments, {})).find(row => row.name === name);
        assert(department);
        const fullName = 'QA Employee ' + stamp;
        await call(hr, 'POST', '/api/employees', {
            data: { ...scope(hr), departmentId: department.id, fullName, jobTitle: 'QA Analyst' }
        });
        assert((await list(hr, '/api/employees')).some(row => row.fullName === fullName));
    });

    await check('Admin assigns and returns equipment with history', async () => {
        const assetTag = 'QA-' + stamp;
        await call(admin, 'POST', '/api/equipment', { data: { ...scope(admin), assetTag, name: 'QA laptop' } });
        const asset = (await list(admin, '/api/equipment')).find(row => row.assetTag === assetTag);
        assert(asset);
        const resource = '/api/equipment/' + asset.id;
        await call(admin, 'PUT', resource + '/assignment', { query: scope(admin), data: { employeeId: employee.employeeId } });
        assert((await list(admin, '/api/equipment')).some(row => row.id === asset.id && row.employeeId === employee.employeeId));
        await call(admin, 'DELETE', resource + '/assignment', { query: scope(admin) });
        assert.equal((await list(admin, resource + '/history')).length, 2);
    });

    await check('Employee requests software and admin decides', async () => {
        const softwareName = 'QA software ' + stamp, route = '/api/software-requests';
        await call(employee, 'POST', route, { data: { ...inbox(employee), softwareName, reason: 'Role test' } });
        const record = (await list(admin, route)).find(row => row.softwareName === softwareName);
        assert(record);
        await call(admin, 'PUT', route + '/' + record.id + '/decision', {
            query: scope(admin), data: { reviewerId: admin.employeeId, outcome: 'APPROVED' }
        });
        assert((await list(admin, route)).some(row => row.id === record.id && row.status === 'APPROVED'));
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
        await call(technician, 'PUT', route + '/' + ticket.id + '/repair', {
            query: scope(technician), data: { technicianId: technician.employeeId, note: 'Replaced the faulty adapter.' }
        });
        const repaired = (await list(technician, route + '/assigned', inbox(technician))).find(row => row.id === ticket.id);
        assert.equal(repaired?.status, 'RESOLVED');
        assert.equal(repaired.repairNote, 'Replaced the faulty adapter.');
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

    let order;
    await check('Purchasing approves a request, creates an order, and records supplier delivery', async () => {
        const itemName = 'QA purchase ' + stamp, route = '/api/purchase-requests';
        const supplierName = 'QA Supplier ' + stamp;
        await call(employee, 'POST', route, {
            data: { ...inbox(employee), itemName, quantity: 1, reason: 'Laptop replacement' }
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
            data: { ...scope(purchasing), requestId: request.id, supplierName }
        })).json();
        assert(order.id);
        await call(purchasing, 'POST', '/api/supplier-deliveries', {
            data: { ...scope(purchasing), supplierId: supplier.id, orderId: order.id, status: 'DELIVERED', expectedAt: new Date().toISOString() }
        });
        assert((await list(purchasing, '/api/supplier-deliveries')).some(row => row.orderId === order.id && row.status === 'DELIVERED'));
    });

    await check('Finance records, approves, and marks an invoice paid', async () => {
        assert(order, 'Purchase order fixture was not created');
        const route = '/api/invoices', invoiceNumber = 'QA-' + stamp;
        await call(finance, 'POST', route, { data: { ...scope(finance), orderId: order.id, invoiceNumber, amount: 129.95, currency: 'USD' } });
        const invoice = (await list(finance, route)).find(row => row.invoiceNumber === invoiceNumber);
        assert(invoice);
        await call(finance, 'PUT', route + '/' + invoice.id + '/approval', { query: scope(finance) });
        await call(finance, 'PUT', route + '/' + invoice.id + '/payment', { query: scope(finance) });
        assert((await list(finance, route)).some(row => row.id === invoice.id && row.status === 'PAID'));
    });

    await check('Auditor reads audit history and downloads an uploaded document', async () => {
        const filename = 'qa-' + stamp + '.txt', body = 'Enterprise IT QA attachment ' + stamp;
        assert(Array.isArray(await list(auditor, '/api/audit-events')));
        await call(admin, 'POST', '/api/documents', { data: { ...scope(admin), filename, contentBase64: Buffer.from(body).toString('base64') } });
        const document = (await list(auditor, '/api/documents')).find(row => row.filename === filename);
        assert(document);
        const route = '/api/documents/' + document.id + '/content';
        assert.equal(await (await call(auditor, 'GET', route, { query: scope(auditor) })).text(), body);
        await call(beta, 'GET', route, { query: scope(beta), status: 404 });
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

    assert.equal(failures.length, 0, failures.join(', '));
} finally {
    await browser.close();
}