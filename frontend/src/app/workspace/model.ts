import type { HttpParams } from '@angular/common/http';
import type { Gateway, Role, Session } from '../gateway.service';

export type Row = Record<string, unknown>;
export type Values = Record<string, string | File>;
export interface Choice { value: string; label: string }
export interface Column { key: string; label: string; format?: (value: unknown) => string }
export interface Field {
  name: string;
  label: string;
  type?: 'text' | 'email' | 'textarea' | 'number' | 'datetime-local' | 'file';
  required?: boolean;
  min?: string;
  step?: string;
  maxLength?: number;
  placeholder?: string;
  initialValue?: string;
  choices?: readonly Choice[] | ((api: Gateway) => Promise<Choice[]>);
}
export interface Form {
  fields: readonly Field[];
  submitLabel: string;
  submit: (api: Gateway, values: Values) => Promise<string>;
}
export interface Details {
  title: string;
  columns: readonly Column[];
  load: (api: Gateway, row: Row) => Promise<Row[]>;
}
export interface RowAction {
  label: string;
  roles?: readonly Role[];
  when?: (row: Row, session: Session) => boolean;
  form?: (row: Row) => Form;
  run?: (api: Gateway, row: Row) => Promise<string>;
  details?: Details;
}
export interface FormPanel extends Form {
  kind: 'form';
  id: string;
  title: string;
  roles?: readonly Role[];
}
export interface TablePanel {
  kind: 'table';
  id: string;
  title: string;
  roles?: readonly Role[];
  columns: readonly Column[];
  load: (api: Gateway) => Promise<Row[]>;
  pollMs?: number;
  actions?: readonly RowAction[];
}
export type Panel = FormPanel | TablePanel;

export interface Screen {
  id: string;
  title: string;
  description: string;
  roles: readonly Role[];
  panels: readonly Panel[];
}

export const staff: readonly Role[] = ['company-admin', 'hr', 'technician', 'employee', 'purchasing', 'finance', 'auditor'];
export const admins: readonly Role[] = ['company-admin'];
export const people: readonly Role[] = ['company-admin', 'hr'];
export const equipment: readonly Role[] = ['company-admin'];
export const purchasing: readonly Role[] = ['company-admin', 'purchasing'];
export const finance: readonly Role[] = ['company-admin', 'finance'];
export const audit: readonly Role[] = ['company-admin', 'auditor'];
export const supplierReaders: readonly Role[] = ['company-admin', 'purchasing', 'finance'];
export const documentReaders: readonly Role[] = ['company-admin', 'technician', 'purchasing', 'finance', 'auditor'];
export const documentWriters: readonly Role[] = ['company-admin', 'technician', 'purchasing', 'finance'];

export const uuid = (row: Row, key = 'id'): string => {
  const value = row[key];
  if (typeof value !== 'string' || !/^[0-9a-f-]{36}$/.test(value)) throw new Error('This record has no valid ID.');
  return encodeURIComponent(value);
};
export const value = (values: Values, key: string): string => {
  const input = values[key];
  if (typeof input !== 'string' || !input.trim()) throw new Error('Fill in all required fields.');
  return input.trim();
};
export const integer = (values: Values, key: string): number => {
  const number = Number(value(values, key));
  if (!Number.isSafeInteger(number) || number < 1) throw new Error('Enter a positive whole number.');
  return number;
};
export const bodyScope = (api: Gateway, fields: object): object => ({ ...fields, companyId: api.signedIn().companyId });
export const companyList = (path: string) => (api: Gateway): Promise<Row[]> => api.read<Row[]>(path, api.scope());
export const options = (path: string, label: (row: Row) => string, filter?: (row: Row) => boolean) =>
  async (api: Gateway): Promise<Choice[]> => {
    const items = await companyList(path)(api);
    return items.filter(row => !filter || filter(row)).map(row => ({ value: uuid(row), label: label(row) }));
  };
export const column = (key: string, label: string): Column => ({ key, label });
export const date = (key: string, label: string): Column => ({
  key, label, format: input => typeof input === 'string' && !Number.isNaN(Date.parse(input))
    ? new Date(input).toLocaleString() : '—',
});
export const show = (input: unknown): string => typeof input === 'string' || typeof input === 'number'
  ? String(input) : '—';
export const listTable = (id: string, title: string, route: string, columns: readonly Column[],
  roles?: readonly Role[], actions?: readonly RowAction[]): TablePanel =>
  ({ kind: 'table', id, title, load: companyList(route), columns, roles, actions });

export function update(method: 'PUT' | 'DELETE', route: (row: Row) => string, success: string,
  body?: (api: Gateway, row: Row) => object, query?: (api: Gateway) => HttpParams): NonNullable<RowAction['run']> {
  return async (api, row) => {
    await api.send(method, route(row), body?.(api, row), query?.(api) ?? api.scope());
    return success;
  };
}
