import { utilityScreens } from './workspace/utilities';
import { supplierFinanceScreens } from './workspace/supplier-finance';
import { requestScreens } from './workspace/requests';
import { peopleEquipment } from './workspace/people-equipment';
import type { Screen } from './workspace/model';
export type { Screen } from './workspace/model';

export const screens: readonly Screen[] = [...peopleEquipment, ...requestScreens, ...supplierFinanceScreens, ...utilityScreens];
