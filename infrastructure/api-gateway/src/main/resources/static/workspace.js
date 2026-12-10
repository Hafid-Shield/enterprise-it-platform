const form = (id) => document.getElementById(id);
let session;
const notice = document.getElementById('notice');
const employeeForm = form('employee');
const assignmentForm = form('assignment');

async function api(path, method = 'GET', body) {
    const headers = new Headers(body ? { 'Content-Type': 'application/json' } : {});
    if (method !== 'GET' && session) headers.set(session.csrfHeader, session.csrfToken);
    const response = await fetch(path, {
        method,
        headers,
        body: body ? JSON.stringify(body) : undefined
    });
    if (!response.ok) throw new Error(path.split('?')[0] + ' returned HTTP ' + response.status);
    return response.status === 204 ? undefined : response.json();
}

function companyId() {
    if (!session) throw new Error('Sign in first.');
    return session.companyId;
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

submit('department', async (input) => {
    const { id } = await api('/api/companies/' + encodeURIComponent(companyId()) + '/departments', 'POST', input);
    employeeForm.elements.departmentId.value = id;
    return 'Department created. Its ID is filled in below.';
});
submit('employee', async (input) => {
    await api('/api/employees', 'POST', { ...input, companyId: companyId() });
    if (session.roles.includes('company-admin') || session.roles.includes('technician')) {
        await refresh();
    } else {
        await refreshPeople();
    }
    return 'Employee added.';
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

submit('report', async (input) => {
    await api('/api/support-tickets', 'POST', {
        ...input, companyId: companyId(), reporterId: session.employeeId
    });
    form('report').reset();
    return 'Problem reported.';
});
submit('software', async (input) => {
    await api('/api/software-requests', 'POST', {
        ...input, companyId: companyId(), employeeId: session.employeeId
    });
    form('software').reset();
    return 'Software requested.';
});

async function refreshPeople() {
    const employees = await api('/api/employees?companyId=' + encodeURIComponent(companyId()));
    const list = document.getElementById('employees');
    list.replaceChildren();
    for (const employee of employees) {
        const row = document.createElement('li');
        row.textContent = employee.fullName + ' · ' + employee.jobTitle;
        list.append(row);
    }
}

async function start() {
    const response = await fetch('/session', { cache: 'no-store' });
    if (response.status === 401) return;
    if (!response.ok) throw new Error('This account has no Enterprise IT access.');
    session = await response.json();
    const admin = session.roles.includes('company-admin');
    const hr = admin || session.roles.includes('hr');
    const it = admin || session.roles.includes('technician');
    document.getElementById('identity').textContent = session.username + ' · ' + session.roles.join(', ');
    document.getElementById('sign-in').hidden = true;
    document.getElementById('sign-out').hidden = false;
    document.getElementById('workspace').hidden = false;
    document.querySelectorAll('[data-hr]').forEach((element) => { element.hidden = !hr; });
    document.querySelectorAll('[data-people]').forEach((element) => { element.hidden = !(hr || it); });
    document.querySelectorAll('[data-it]').forEach((element) => { element.hidden = !it; });
    if (it) {
        await refresh();
    } else if (hr) {
        await refreshPeople();
    }
}

document.getElementById('sign-out').addEventListener('click', () => {
    if (!session) return;
    const logout = document.createElement('form');
    logout.action = '/logout';
    logout.method = 'post';
    const csrf = document.createElement('input');
    csrf.type = 'hidden';
    csrf.name = '_csrf';
    csrf.value = session.csrfToken;
    logout.append(csrf);
    document.body.append(logout);
    logout.submit();
});

start().catch((error) => { notice.textContent = error.message; });
