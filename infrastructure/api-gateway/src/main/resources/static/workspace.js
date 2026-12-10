const form = (id) => document.getElementById(id);
const activeCompany = form('context').elements.companyId;
const notice = document.getElementById('notice');
const employeeForm = form('employee');
const assignmentForm = form('assignment');
activeCompany.value = sessionStorage.getItem('companyId') || '';

async function api(path, method = 'GET', body) {
    const response = await fetch(path, {
        method,
        headers: body ? { 'Content-Type': 'application/json' } : {},
        body: body ? JSON.stringify(body) : undefined
    });
    if (!response.ok) throw new Error(path.split('?')[0] + ' returned HTTP ' + response.status);
    return response.status === 204 ? undefined : response.json();
}

function companyId() {
    const id = activeCompany.value.trim();
    if (!id) throw new Error('Create or open a company first.');
    return id;
}

function showList(id, items, describe, onSelect) {
    const list = document.getElementById(id);
    list.replaceChildren();
    for (const item of items) {
        const row = document.createElement('li');
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = describe(item);
        button.addEventListener('click', () => onSelect(item.id));
        row.append(button);
        list.append(row);
    }
}

async function refresh() {
    const id = companyId();
    const query = '?companyId=' + encodeURIComponent(id);
    const [employees, assets] = await Promise.all([
        api('/api/employees' + query),
        api('/api/equipment' + query)
    ]);
    const names = new Map(employees.map((employee) => [employee.id, employee.fullName]));
    showList('employees', employees, (item) => item.fullName + ' · ' + item.jobTitle,
        (id) => { assignmentForm.elements.employeeId.value = id; });
    showList('equipment', assets, (item) => item.assetTag + ' · ' + item.name + ' · ' +
        (item.employeeId ? names.get(item.employeeId) || 'Assigned' : 'Available'),
        (id) => { assignmentForm.elements.assetId.value = id; });
}

function openCompany(id) {
    activeCompany.value = id;
    sessionStorage.setItem('companyId', id);
    employeeForm.elements.departmentId.value = '';
    assignmentForm.elements.assetId.value = '';
    assignmentForm.elements.employeeId.value = '';
    document.getElementById('employees').replaceChildren();
    document.getElementById('equipment').replaceChildren();
    document.getElementById('history').replaceChildren();
}

function submit(id, action) {
    form(id).addEventListener('submit', async (event) => {
        event.preventDefault();
        const button = event.submitter;
        button.disabled = true;
        notice.textContent = 'Working…';
        try {
            notice.textContent = await action(Object.fromEntries(new FormData(event.currentTarget)), button);
        } catch (error) {
            notice.textContent = error.message;
        } finally {
            button.disabled = false;
        }
    });
}

submit('company', async (input) => {
    const { id } = await api('/api/companies', 'POST', input);
    openCompany(id);
    return 'Company created. Add a department next.';
});
submit('context', async () => {
    const id = companyId();
    await api('/api/companies/' + encodeURIComponent(id));
    openCompany(id);
    await refresh();
    return 'Company opened.';
});
submit('department', async (input) => {
    const { id } = await api('/api/companies/' + encodeURIComponent(companyId()) + '/departments', 'POST', input);
    employeeForm.elements.departmentId.value = id;
    return 'Department created. Its ID is filled in below.';
});
submit('employee', async (input) => {
    await api('/api/employees', 'POST', { ...input, companyId: companyId() });
    await refresh();
    return 'Employee added. Select their name to fill in the assignment form.';
});
submit('asset', async (input) => {
    await api('/api/equipment', 'POST', { ...input, companyId: companyId() });
    await refresh();
    return 'Equipment added. Select it to fill in the assignment form.';
});
submit('assignment', async (input, button) => {
    const path = '/api/equipment/' + encodeURIComponent(input.assetId) +
        '/assignment?companyId=' + encodeURIComponent(companyId());
    const assigning = button.value === 'assign';
    if (assigning && !input.employeeId) throw new Error('Select an employee first.');
    await api(path, assigning ? 'PUT' : 'DELETE', assigning ? { employeeId: input.employeeId } : undefined);
    await refresh();
    return assigning ? 'Equipment assigned.' : 'Equipment returned.';
});
document.getElementById('show-history').addEventListener('click', async (event) => {
    const button = event.currentTarget;
    const history = document.getElementById('history');
    history.replaceChildren();
    button.disabled = true;
    try {
        const assetId = assignmentForm.elements.assetId.value.trim();
        if (!assetId) throw new Error('Select a piece of equipment first.');
        const query = '?companyId=' + encodeURIComponent(companyId());
        const [events, employees] = await Promise.all([
            api('/api/equipment/' + encodeURIComponent(assetId) + '/history' + query),
            api('/api/employees' + query)
        ]);
        const names = new Map(employees.map((employee) => [employee.id, employee.fullName]));
        for (const entry of events) {
            const item = document.createElement('li');
            item.textContent = [
                entry.action === 'ASSIGNED' ? 'Assigned' : 'Returned',
                names.get(entry.employeeId) || entry.employeeId,
                new Date(entry.occurredAt).toLocaleString()
            ].join(' · ');
            history.append(item);
        }
        notice.textContent = events.length ? 'Equipment history loaded.' : 'No assignments recorded yet.';
    } catch (error) {
        notice.textContent = error.message;
    } finally {
        button.disabled = false;
    }
});

if (activeCompany.value) refresh().catch((error) => { notice.textContent = error.message; });
