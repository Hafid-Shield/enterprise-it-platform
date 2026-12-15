import { bodyScope, column, companyList, date, equipment, options, people,
  Screen, show, staff, update, uuid, value } from './model';

const employeeOptions = options('/api/employees', row => show(row['fullName']), row => row['active'] !== false);
const departments = (id: string) => '/api/companies/' + encodeURIComponent(id) + '/departments';

export const peopleEquipment: readonly Screen[] = [
  {
    id: 'people', title: 'Company & employees', description: 'Set up departments and manage your company’s employee directory.',
    roles: people,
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
      { kind: 'table', id: 'employees', title: 'Employees', roles: people,
        columns: [column('fullName', 'Name'), column('jobTitle', 'Job title'), column('department', 'Department'),
          { key: 'active', label: 'Status', format: active => active === false ? 'Inactive' : 'Active' }],
        load: async api => {
          const [employees, departmentsInCompany] = await Promise.all([
            companyList('/api/employees')(api),
            api.read<Record<string, unknown>[]>(departments(api.signedIn().companyId)),
          ]);
          const names = new Map(departmentsInCompany.map(row => [row['id'], row['name']]));
          return employees.map(row => ({ ...row, department: names.get(row['departmentId']) }));
        },
        actions: [
          { label: 'Edit employee', when: row => row['active'] !== false, form: row => ({
            submitLabel: 'Save employee',
            fields: [
              { name: 'fullName', label: 'Full name', maxLength: 150, initialValue: show(row['fullName']) },
              { name: 'jobTitle', label: 'Job title', maxLength: 150, initialValue: show(row['jobTitle']) },
            ],
            submit: async (api, input) => {
              await api.send('PUT', '/api/employees/' + uuid(row), {
                fullName: value(input, 'fullName'), jobTitle: value(input, 'jobTitle'),
              }, api.scope());
              return 'Employee updated.';
            },
          }) },
          { label: 'Move department', when: row => row['active'] !== false, form: row => ({
            submitLabel: 'Save department',
            fields: [{ name: 'departmentId', label: 'New department', choices: async api =>
              (await api.read<Record<string, unknown>[]>(departments(api.signedIn().companyId)))
                .filter(department => department['id'] !== row['departmentId'])
                .map(department => ({ value: uuid(department), label: show(department['name']) })) }],
            submit: async (api, input) => {
              await api.send('PUT', '/api/employees/' + uuid(row) + '/department',
                { departmentId: value(input, 'departmentId') }, api.scope());
              return 'Employee moved.';
            },
          }) },
          { label: 'Deactivate employee', when: row => row['active'] !== false, form: row => ({
            submitLabel: 'Confirm deactivation for ' + show(row['fullName']),
            fields: [],
            submit: async api => {
              await api.send('PUT', '/api/employees/' + uuid(row) + '/deactivation', undefined, api.scope());
              return 'Employee deactivated.';
            },
          }) },
        ],
      },
    ],
  },
  {
    id: 'my-equipment', title: 'My equipment', description: 'See the devices currently assigned to you.',
    roles: staff,
    panels: [
      { kind: 'table', id: 'assigned-assets', title: 'My assigned equipment',
        columns: [column('assetTag', 'Asset tag'), column('name', 'Name')],
        load: api => api.read('/api/equipment/mine', api.scope({ employeeId: api.signedIn().employeeId })) },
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
