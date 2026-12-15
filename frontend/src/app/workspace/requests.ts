import { admins, bodyScope, column, date, integer, listTable, purchasing, companyList,
  Row, RowAction, Screen, show, staff, update, uuid, value } from './model';

const pricingFields = [
  { name: 'agreedTotal', label: 'Agreed order total', type: 'number' as const, min: '0.01', step: '0.01' },
  { name: 'currency', label: 'Currency code', maxLength: 3, placeholder: 'USD' },
];

const decisions = (route: string, roles: typeof admins) => (['APPROVED', 'REJECTED'] as const).map(outcome => ({
  label: outcome === 'APPROVED' ? 'Approve' : 'Reject',
  roles,
  when: (row: Record<string, unknown>, session: { employeeId: string }) =>
    row['status'] === 'PENDING' && row['employeeId'] !== session.employeeId,
  run: update('PUT', row => route + '/' + uuid(row) + '/decision', "Request " + outcome.toLowerCase() + ".",
    api => ({ reviewerId: api.signedIn().employeeId, outcome })),
}));

export const requestScreens: readonly Screen[] = [
  {
    id: 'software', title: 'Software access', description: 'Request software and review access requests.',
    roles: staff, panels: [
      { id: 'new-software', kind: 'form', title: 'Request software', submitLabel: 'Submit request',
        fields: [{ name: 'softwareName', label: 'Software name', maxLength: 150 },
          { name: 'reason', label: 'Reason', type: 'textarea', maxLength: 500 }],
        submit: async (api, input) => {
          await api.send('POST', '/api/software-requests', bodyScope(api, {
            employeeId: api.signedIn().employeeId, softwareName: value(input, 'softwareName'), reason: value(input, 'reason'),
          }));
          return 'Software request submitted.';
        } },
      { kind: 'table', id: 'my-software-requests', title: 'My software requests',
        columns: [column('softwareName', 'Software'), column('status', 'Request status'),
          column('accessStatus', 'Access'),
          date('requestedAt', 'Requested'), date('decidedAt', 'Decided')],
        load: api => api.read('/api/software-requests/mine', api.scope({ employeeId: api.signedIn().employeeId })) },
      listTable('software-queue', 'Software requests', '/api/software-requests',
        [column('softwareName', 'Software'), column('reason', 'Reason'), column('status', 'Status'),
          column('accessStatus', 'Access'), date('requestedAt', 'Requested')], admins, [
          ...decisions('/api/software-requests', admins),
          { label: 'Record access granted', when: row => row['status'] === 'APPROVED' && row['accessStatus'] !== 'GRANTED',
            run: update('PUT', row => '/api/software-requests/' + uuid(row) + '/access', 'Access grant recorded.',
              api => ({ actorId: api.signedIn().employeeId, status: 'GRANTED' })) },
          { label: 'Record access removed', when: row => row['accessStatus'] === 'GRANTED',
            run: update('PUT', row => '/api/software-requests/' + uuid(row) + '/access', 'Access removal recorded.',
              api => ({ actorId: api.signedIn().employeeId, status: 'REVOKED' })) },
        ]),
    ],
  },
  {
    id: 'support', title: 'IT support', description: 'Report problems and track assigned repairs.',
    roles: staff, panels: [
      { id: 'report', kind: 'form', title: 'Report a problem', submitLabel: 'Submit ticket',
        fields: [{ name: 'title', label: 'Problem title', maxLength: 150 },
          { name: 'description', label: 'Description', type: 'textarea', maxLength: 2000 }],
        submit: async (api, input) => {
          await api.send('POST', '/api/support-tickets', bodyScope(api, {
            reporterId: api.signedIn().employeeId, title: value(input, 'title'), description: value(input, 'description'),
          }));
          return 'Support ticket submitted.';
        } },
      { kind: 'table', id: 'my-tickets', title: 'My tickets',
        columns: [column('title', 'Problem'), column('status', 'Status'), column('repairNote', 'Repair note')],
        load: api => api.read('/api/support-tickets/mine', api.scope({ employeeId: api.signedIn().employeeId })) },
      listTable('tickets', 'Support tickets', '/api/support-tickets',
        [column('title', 'Problem'), column('description', 'Description'), column('status', 'Status'),
          column('repairNote', 'Repair note')], admins, [
          ...(['OPEN', 'ASSIGNED'] as const).map((status): RowAction => {
            const label = status === 'OPEN' ? 'Assign technician' : 'Reassign technician';
            return { label, roles: admins, when: (row: Row) => row['status'] === status, form: (row: Row) => ({
              submitLabel: label,
              fields: [{ name: 'technicianId', label: 'Technician', choices: async api =>
                (await api.read<Row[]>('/api/companies/' + api.signedIn().companyId + '/technicians'))
                  .filter(technician => technician['id'] !== row['technicianId'])
                  .map(technician => ({ value: uuid(technician), label: show(technician['fullName']) })) }],
              submit: async (api, input) => {
                await api.send('PUT', '/api/support-tickets/' + uuid(row) + '/assignment',
                  { technicianId: value(input, 'technicianId') }, api.scope());
                return status === 'OPEN' ? 'Technician assigned.' : 'Technician reassigned.';
              },
            }) };
          }),
        ]),
      { kind: 'table', id: 'assigned-tickets', title: 'My assigned tickets', roles: ['technician'],
        columns: [column('title', 'Problem'), column('description', 'Description'),
          column('reporter', 'Reported by'), column('departmentName', 'Department'),
          column('status', 'Status'), column('repairNote', 'Repair note')],
        load: async api => (await api.read<Row[]>('/api/support-tickets/assigned',
          api.scope({employeeId: api.signedIn().employeeId})))
          .map(ticket => ({ ...ticket, reporter: ticket['reporterName'] ?? ticket['reporterId'] })),
        actions: [
          { label: 'Record repair', roles: ['technician'],
            when: (row, session) => row['status'] === 'ASSIGNED' && row['technicianId'] === session.employeeId,
            form: row => ({
              submitLabel: 'Resolve ticket', fields: [{ name: 'note', label: 'Repair performed', type: 'textarea', maxLength: 2000 }],
              submit: async (api, input) => {
                await api.send('PUT', '/api/support-tickets/' + uuid(row) + '/repair',
                  { technicianId: api.signedIn().employeeId, note: value(input, 'note') }, api.scope());
                return 'Repair recorded.';
              },
            }) }
        ],
      },
    ],
  },
  {
    id: 'purchasing', title: 'Purchasing', description: 'Request equipment, review requests, and create purchase orders.',
    roles: staff, panels: [
      { id: 'new-purchase', kind: 'form', title: 'Request a purchase', submitLabel: 'Submit request',
        fields: [{ name: 'itemName', label: 'Item name', maxLength: 150 },
          { name: 'quantity', label: 'Quantity', type: 'number', min: '1', step: '1' },
          { name: 'reason', label: 'Reason', type: 'textarea', maxLength: 500 }],
        submit: async (api, input) => {
          await api.send('POST', '/api/purchase-requests', bodyScope(api, {
            employeeId: api.signedIn().employeeId, itemName: value(input, 'itemName'),
            quantity: integer(input, 'quantity'), reason: value(input, 'reason'),
          }));
          return 'Purchase request submitted.';
        } },
      { kind: 'table', id: 'my-purchases', title: 'My purchase requests',
        columns: [column('itemName', 'Item'), column('quantity', 'Quantity'), column('status', 'Status'),
          date('requestedAt', 'Requested'), date('decidedAt', 'Decided')],
        load: api => api.read('/api/purchase-requests/mine', api.scope({ employeeId: api.signedIn().employeeId })) },
      listTable('purchases', 'Purchase requests', '/api/purchase-requests',
        [column('itemName', 'Item'), column('quantity', 'Quantity'), column('reason', 'Reason'),
          column('status', 'Status'), date('requestedAt', 'Requested')], purchasing,
        [...decisions('/api/purchase-requests', purchasing),
          { label: 'Create order', roles: purchasing, when: row => row['status'] === 'APPROVED', form: row => ({
            submitLabel: 'Create order', fields: [{ name: 'supplierName', label: 'Supplier',
              choices: async api => (await companyList('/api/suppliers')(api))
                .map(supplier => ({ value: show(supplier['name']), label: show(supplier['name']) })) },
              ...pricingFields],
            submit: async (api, input) => {
              await api.send('POST', '/api/purchase-orders', bodyScope(api, {
                requestId: uuid(row), supplierName: value(input, 'supplierName'),
                agreedTotal: value(input, 'agreedTotal'), currency: value(input, 'currency').toUpperCase(),
              }));
              return 'Purchase order created.';
            },
          }) }]),
      listTable('orders', 'Purchase orders', '/api/purchase-orders',
        [column('itemName', 'Item'), column('quantity', 'Quantity'), column('supplierName', 'Supplier'),
          column('agreedTotal', 'Agreed total'), column('currency', 'Currency'), date('createdAt', 'Ordered')], ['company-admin', 'purchasing', 'finance'], [
          { label: 'Add agreed price', roles: purchasing,
            when: row => row['agreedTotal'] == null && row['currency'] == null,
            form: row => ({
              submitLabel: 'Save agreed price', fields: pricingFields,
              submit: async (api, input) => {
                await api.send('PUT', '/api/purchase-orders/' + uuid(row) + '/pricing', {
                  agreedTotal: value(input, 'agreedTotal'), currency: value(input, 'currency').toUpperCase(),
                }, api.scope());
                return 'Agreed order price saved.';
              },
            }) },
        ]),
    ],
  },
];
