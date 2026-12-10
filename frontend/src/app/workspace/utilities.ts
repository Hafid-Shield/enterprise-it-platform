import { admins, audit, bodyScope, column, date, documentReaders, documentWriters, listTable,
  options, type Screen, show, staff, update, uuid, value } from './model';

export const utilityScreens: readonly Screen[] = [
  {
    id: 'documents', title: 'Documents', description: 'Upload company attachments and download the original files.',
    roles: documentReaders, panels: [
      { id: 'upload', kind: 'form', title: 'Upload an attachment', submitLabel: 'Upload file', roles: documentWriters,
        fields: [{ name: 'file', label: 'File (up to 1 MiB)', type: 'file' }],
        submit: async (api, input) => {
          const file = input['file'];
          if (!(file instanceof File) || file.size < 1 || file.size > 1_048_576) {
            throw new Error('Choose a file between 1 byte and 1 MiB.');
          }
          const bytes = new Uint8Array(await file.arrayBuffer());
          let binary = '';
          for (let index = 0; index < bytes.length; index += 8192) {
            binary += String.fromCharCode(...bytes.subarray(index, index + 8192));
          }
          await api.send('POST', '/api/documents', bodyScope(api, { filename: file.name, contentBase64: btoa(binary) }));
          return 'Document uploaded.';
        } },
      listTable('documents', 'Company documents', '/api/documents',
        [column('filename', 'File'), date('createdAt', 'Uploaded')], documentReaders, [
          { label: 'Download', run: async (api, row) => {
            const link = document.createElement('a');
            link.href = '/api/documents/' + uuid(row) + '/content?' + api.scope().toString();
            link.download = show(row['filename']);
            document.body.append(link);
            link.click();
            link.remove();
            return 'Download requested.';
          } },
        ]),
    ],
  },
  {
    id: 'notifications', title: 'Notifications', description: 'Read updates sent to your account.',
    roles: staff, panels: [
      { id: 'notify', kind: 'form', title: 'Send an in-app notification', submitLabel: 'Send notification', roles: admins,
        fields: [{ name: 'employeeId', label: 'Recipient', choices: options('/api/employees', row => show(row['fullName'])) },
          { name: 'message', label: 'Message', type: 'textarea', maxLength: 500 }],
        submit: async (api, input) => {
          await api.send('POST', '/api/notifications', bodyScope(api, { employeeId: value(input, 'employeeId'),
            eventId: crypto.randomUUID(), message: value(input, 'message') }));
          return 'Notification sent.';
        } },

      { kind: 'table', id: 'inbox', title: 'My inbox', pollMs: 5000,
        columns: [column('message', 'Message'), column('status', 'Status'), date('createdAt', 'Received')],
        load: api => api.read('/api/notifications', api.scope({ employeeId: api.signedIn().employeeId })),
        actions: [{ label: 'Mark read', when: row => row['status'] === 'UNREAD',
          run: update('PUT', row => '/api/notifications/' + uuid(row) + '/read', 'Notification marked as read.',
            undefined, api => api.scope({ employeeId: api.signedIn().employeeId })) }],
      },
    ],
  },
  {
    id: 'audit', title: 'Audit', description: 'Review actions recorded for your company.',
    roles: audit, panels: [
      listTable('audit-log', 'Company audit log', '/api/audit-events',
        [column('action', 'Action'), column('actorId', 'Actor ID'), column('resourceType', 'Resource'),
          column('resourceId', 'Resource ID'), date('createdAt', 'Recorded')]),
    ],
  },
];
