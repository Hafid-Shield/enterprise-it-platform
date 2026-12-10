import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type Role = 'company-admin' | 'hr' | 'technician' | 'employee' | 'purchasing' | 'finance' | 'auditor';

export interface Session {
  username: string;
  companyId: string;
  employeeId: string;
  roles: Role[];
  csrfHeader: string;
  csrfToken: string;
}

@Injectable({ providedIn: 'root' })
export class Gateway {
  private readonly http = inject(HttpClient);
  private readonly activeSession = signal<Session | null>(null);
  readonly session = this.activeSession.asReadonly();

  async restore(): Promise<void> {
    try {
      this.activeSession.set(await firstValueFrom(this.http.get<Session>('/session')));
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 401) return;
      throw error;
    }
  }

  signedIn(): Session {
    const session = this.session();
    if (!session) throw new Error('Sign in to continue.');
    return session;
  }

  has(roles: readonly Role[]): boolean {
    return this.session()?.roles.some(role => roles.includes(role)) ?? false;
  }

  scope(extra: Record<string, string> = {}): HttpParams {
    return new HttpParams({ fromObject: { ...extra, companyId: this.signedIn().companyId } });
  }

  read<T>(url: string, params?: HttpParams): Promise<T> {
    return this.send<T>('GET', url, undefined, params);
  }

  send<T>(method: 'GET' | 'POST' | 'PUT' | 'DELETE', url: string, body?: object, params?: HttpParams): Promise<T> {
    const session = this.signedIn();
    const headers = method === 'GET' ? undefined : { [session.csrfHeader]: session.csrfToken };
    return firstValueFrom(this.http.request<T>(method, url, { body, params, headers })).catch(error => {
      if (error instanceof HttpErrorResponse && error.status === 401) this.activeSession.set(null);
      throw error;
    });
  }

  logout(): void {
    const session = this.signedIn();
    const form = document.createElement('form');
    form.method = 'post';
    form.action = '/logout';
    const token = document.createElement('input');
    token.type = 'hidden';
    token.name = '_csrf';
    token.value = session.csrfToken;
    form.append(token);
    document.body.append(form);
    form.submit();
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 401) return 'Your session ended. Sign in again.';
    if (error.status === 403) return 'You do not have permission for this action.';
    if (error.status === 0) return 'Could not connect to the gateway.';
    const detail: unknown = error.error?.detail;
    return typeof detail === 'string' ? detail : `The gateway returned HTTP ${error.status}.`;
  }
  return error instanceof Error ? error.message : 'The action failed.';
}
