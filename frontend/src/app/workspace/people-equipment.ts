import { bodyScope, column, companyList, date, equipment, listTable, options, people,
  Screen, show, update, uuid, value } from './model';

const employeeOptions = options('/api/employees', row => show(row['fullName']));
const departments = (id: string) => '/api/companies/' + encodeURIComponent(id) + '/departments';

export const peopleEquipment: readonly Screen[] = [
  {
    id: 'people', title: 'Company & employees', description: 'Set up departments and manage your company’s employee directory.',
    roles: ['company-admin', 'hr', 'technician'],
    panels: [
      { kind: 'form', id: 'department', title: 'Add a department', submitLabel: 'Add department', roles: people,
        fields: [{ name: 'name', label: 'Department name', maxLength: 150 }],
        submit: async (api, values) => {
          await api.send('POST', departments(api.signedIn().companyId), { name: value(values, 'name') });
          return 'Department added.';
        } },
      { kind: 'form', id: 'employee', title: 'Add an employee', submitLabel: 'Add employee', roles: people,
        fields: [{ name: 'fullName', label: 'Full name', maxLength: 150 },
          { name: 'jobTitle', label: 'Job title', maxLength: 150 },
          { name: 'supportTechnician', label: 'Support assignment', required: false,
            choices: [{value: 'true', label: 'Eligible technician'}, {value: 'false', label: 'Not eligible'}] },
          { name: 'departmentId', label: 'Department', choices: async api =>
            (await api.read<Record<string, unknown>[]>(departments(api.signedIn().companyId)))
              .map(row => ({ value: uuid(row), label: show(row['name']) })) }],
        submit: async (api, values) => {
          await api.send('POST', '/api/employees', bodyScope(api, {
            fullName: value(values, 'fullName'), jobTitle: value(values, 'jobTitle'), departmentId: value(values, 'departmentId'),
            supportTechnician: values['supportTechnician'] === 'true',
          }));
          return 'Employee added.';
        } },
      { kind: 'table', id: 'departments', title: 'Departments', roles: people, columns: [column('name', 'Department')],
        load: api => api.read(departments(api.signedIn().companyId)) },
      listTable('employees', 'Employees', '/api/employees', [column('fullName', 'Name'), column('jobTitle', 'Job title')]),
    ],
  },
  {
    id: 'equipment', title: 'Equipment', description: 'Register company assets and track who has each one.',
    roles: equipment,
    panels: [
      { kind: 'form', id: 'new-asset', title: 'Register an asset', submitLabel: 'Add equipment',
        fields: [{ name: 'assetTag', label: 'Asset tag', maxLength: 80 }, { name: 'name', label: 'Name', maxLength: 150 }],
        submit: async (api, values) => {
          await api.send('POST', '/api/equipment', bodyScope(api, { assetTag: value(values, 'assetTag'), name: value(values, 'name') }));
          return 'Equipment added.';
        } },
      { kind: 'table', id: 'assets', title: 'Equipment inventory',
        columns: [column('assetTag', 'Asset tag'), column('name', 'Name'), column('assignee', 'Assigned to')],
        load: async api => {
          const [assets, employees] = await Promise.all([companyList('/api/equipment')(api), companyList('/api/employees')(api)]);
          const names = new Map(employees.map(row => [row['id'], row['fullName']]));
          return assets.map(asset => ({ ...asset, assignee: asset['employeeId']
            ? names.get(asset['employeeId']) ?? 'Employee' : 'Available' }));
        },
        actions: [
          { label: 'Assign', when: row => !row['employeeId'], form: row => ({
            submitLabel: 'Assign equipment', fields: [{ name: 'employeeId', label: 'Employee', choices: employeeOptions }],
            submit: async (api, values) => {
              await api.send('PUT', '/api/equipment/' + uuid(row) + '/assignment',
                { employeeId: value(values, 'employeeId') }, api.scope());
              return 'Equipment assigned.';
            },
          }) },
          { label: 'Return', when: row => !!row['employeeId'],
            run: update('DELETE', row => '/api/equipment/' + uuid(row) + '/assignment', 'Equipment returned.') },
          { label: 'History', details: {
            title: 'Assignment history',
            columns: [column('action', 'Action'), column('employee', 'Employee'), date('occurredAt', 'Time')],
            load: async (api, row) => {
              const [events, employees] = await Promise.all([companyList('/api/equipment/' + uuid(row) + '/history')(api),
                companyList('/api/employees')(api)]);
              const names = new Map(employees.map(employee => [employee['id'], employee['fullName']]));
              return events.map(event => ({ ...event, employee: names.get(event['employeeId']) ?? 'Employee' }));
            },
          } },
        ],
      },
    ],
  },
];
