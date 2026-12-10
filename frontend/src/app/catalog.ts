import { peopleEquipment } from './workspace/people-equipment';
import type { Screen } from './workspace/model';
export type { Screen } from './workspace/model';

export const screens: readonly Screen[] = [...peopleEquipment];
