import type { Role } from './gateway.service';

export const roleHelp: Record<Role, string> = {
  'company-admin': 'Create departments and employees, assign equipment and support tickets, and review software or purchase requests from another employee.',
  hr: 'Open Company & employees to add departments and employee profiles.',
  employee: 'Request software or equipment, report an IT problem, and check My purchase requests and Notifications.',
  technician: 'Open IT support to see your assigned tickets, the reporter and department, and record your repairs.',
  purchasing: 'Open Purchasing to approve or reject requests from another employee. Create an order after approval, then record delivery in Suppliers.',
  finance: 'Open Finance to record an invoice for a purchase order. Approve the invoice before marking it paid.',
  auditor: 'Open Audit to read your company’s history. Use Documents to download attachments.',
};
