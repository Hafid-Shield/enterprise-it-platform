import type { Role } from './gateway.service';

export interface Screen {
  id: string;
  title: string;
  description: string;
  roles: readonly Role[];
}

export const screens: readonly Screen[] = [];
