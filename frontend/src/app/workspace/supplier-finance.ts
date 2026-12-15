import { bodyScope, column, companyList, date, finance, integer, listTable, options, purchasing,
  type Screen, show, supplierReaders, update, uuid, value } from './model';

const orderChoices = options('/api/purchase-orders', order =>
  show(order['itemName']) + ' · ' + show(order['supplierName']));

export const supplierFinanceScreens: readonly Screen[] = [
  {
    id: 'suppliers', title: 'Suppliers', description: 'Register supplier contacts and track order deliveries.',
    roles: supplierReaders, panels: [
      { id: 'new-supplier', kind: 'form', title: 'Register a supplier', roles: purchasing, submitLabel: 'Add supplier',
        fields: [{ name: 'name', label: 'Supplier name', maxLength: 150 },
          { name: 'contactEmail', label: 'Contact email', type: 'email', maxLength: 254 }],
        submit: async (api, input) => {
          await api.send('POST', '/api/suppliers', bodyScope(api, {
            name: value(input, 'name'), contactEmail: value(input, 'contactEmail'),
          }));
          return 'Supplier registered.';
        } },
      listTable('suppliers', 'Registered suppliers', '/api/suppliers',
        [column('name', 'Supplier'), column('contactEmail', 'Contact email'), date('createdAt', 'Added')], supplierReaders,
        [{ label: 'View orders', details: {
          title: 'Supplier orders',
          columns: [column('itemName', 'Item'), column('quantity', 'Quantity')],
          load: (api, row) => companyList('/api/suppliers/' + uuid(row) + '/orders')(api),
        } }]),
      { id: 'new-delivery', kind: 'form', title: 'Record a delivery update', roles: purchasing, submitLabel: 'Save update',
        fields: [{ name: 'supplierId', label: 'Supplier', choices: options('/api/suppliers', row => show(row['name'])) },
          { name: 'orderId', label: 'Purchase order', choices: orderChoices },
          { name: 'status', label: 'Delivery status', choices: [
            { value: 'CONFIRMED', label: 'Confirmed' }, { value: 'SHIPPED', label: 'Shipped' },
            { value: 'DELIVERED', label: 'Items received' },
          ] }, { name: 'expectedAt', label: 'Delivery date', type: 'datetime-local' },
          { name: 'receivedQuantity', label: 'Quantity received (for items received)', type: 'number', min: '1', step: '1', required: false },
          { name: 'receiptReference', label: 'Receipt reference (for items received)', maxLength: 80, required: false }],
        submit: async (api, input) => {
          const status = value(input, 'status');
          const receipt = status === 'DELIVERED' ? {
            receivedQuantity: integer(input, 'receivedQuantity'),
            receiptReference: value(input, 'receiptReference'),
          } : {};
          await api.send('POST', '/api/supplier-deliveries', bodyScope(api, {
            supplierId: value(input, 'supplierId'), orderId: value(input, 'orderId'),
            status, expectedAt: new Date(value(input, 'expectedAt')).toISOString(), ...receipt,
          }));
          return 'Delivery update recorded.';
        } },
      { kind: 'table', id: 'deliveries', title: 'Delivery updates', roles: purchasing,
        columns: [column('supplier', 'Supplier'), column('order', 'Order'), column('status', 'Status'),
          column('receivedQuantity', 'Quantity received'), column('orderedQuantity', 'Ordered'),
          column('receiptReference', 'Receipt'), date('expectedAt', 'Delivery date'), date('createdAt', 'Updated')],
        load: async api => {
          const [deliveries, suppliers, orders] = await Promise.all([
            companyList('/api/supplier-deliveries')(api), companyList('/api/suppliers')(api), companyList('/api/purchase-orders')(api),
          ]);
          const names = new Map(suppliers.map(supplier => [supplier['id'], supplier['name']]));
          const items = new Map(orders.map(order => [order['id'], order]));
          return deliveries.map(delivery => ({ ...delivery, supplier: names.get(delivery['supplierId']) ?? 'Supplier',
            order: items.get(delivery['orderId'])?.['itemName'] ?? 'Purchase order',
            orderedQuantity: items.get(delivery['orderId'])?.['quantity'] }));
        },
      },
    ],
  },
  {
    id: 'finance', title: 'Finance', description: 'Record invoices, approve them, and record payments.',
    roles: finance, panels: [
      { id: 'new-invoice', kind: 'form', title: 'Record an invoice', submitLabel: 'Add invoice',
        fields: [{ name: 'orderId', label: 'Purchase order', choices: orderChoices },
          { name: 'invoiceNumber', label: 'Invoice number', maxLength: 100 },
          { name: 'amount', label: 'Amount', type: 'number', min: '0.01', step: '0.01' },
          { name: 'currency', label: 'Currency code', maxLength: 3, placeholder: 'USD' }],
        submit: async (api, input) => {
          const currency = value(input, 'currency').toUpperCase();
          if (!/^[A-Z]{3}$/.test(currency)) throw new Error('Enter a three-letter currency code.');
          const amount = Number(value(input, 'amount'));
          if (!Number.isFinite(amount) || amount <= 0 || amount >= 1e12) throw new Error('Enter a valid amount.');
          await api.send('POST', '/api/invoices', bodyScope(api, {
            orderId: value(input, 'orderId'), invoiceNumber: value(input, 'invoiceNumber'), amount, currency,
          }));
          return 'Invoice recorded.';
        } },
      listTable('invoices', 'Invoices', '/api/invoices',
        [column('invoiceNumber', 'Invoice'), column('amount', 'Amount'), column('currency', 'Currency'),
          column('status', 'Status'), date('paidAt', 'Paid')], finance, [
          { label: 'Download PDF', run: async (api, row) => {
            const link = document.createElement('a');
            link.href = '/api/invoices/' + uuid(row) + '/pdf?' + api.scope().toString();
            link.click();
            return 'Invoice PDF requested.';
          } },
          { label: 'Approve invoice', when: row => row['status'] === 'PENDING',
            run: update('PUT', row => '/api/invoices/' + uuid(row) + '/approval', 'Invoice approved.') },
          { label: 'Mark paid', when: row => row['status'] === 'APPROVED',
            run: update('PUT', row => '/api/invoices/' + uuid(row) + '/payment', 'Payment recorded.') },
        ]),
    ],
  },
];
