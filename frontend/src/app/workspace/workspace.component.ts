import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { Gateway, errorMessage } from '../gateway.service';
import { ActionFormComponent } from './action-form.component';
import { Column, Form, Panel, Row, RowAction, Screen, show } from './model';

interface TableState { rows: Row[]; error: string; loading: boolean }

@Component({
  selector: 'it-workspace',
  imports: [ActionFormComponent],
  templateUrl: './workspace.component.html',
})
export class WorkspaceComponent {
  private readonly gateway = inject(Gateway);
  readonly screen = input.required<Screen>();
  protected readonly panels = computed(() => this.screen().panels.filter(panel => this.allowed(panel)));
  protected readonly tables = signal<Record<string, TableState>>({});
  protected readonly notice = signal('');
  protected readonly error = signal('');
  protected readonly version = signal(0);
  protected readonly busy = signal(false);
  protected readonly selected = signal<{ label: string; form: Form } | null>(null);
  protected readonly details = signal<{ title: string; columns: readonly Column[]; rows: Row[] } | null>(null);

  constructor() {
    effect((onCleanup) => {
      this.version();
      const panels = this.panels().filter(panel => panel.kind === 'table');
      let active = true;
      const timers: ReturnType<typeof setInterval>[] = [];
      onCleanup(() => {
        active = false;
        timers.forEach(timer => clearInterval(timer));
      });
      this.tables.set(Object.fromEntries(panels.map(panel => [panel.id, { rows: [], error: '', loading: true }])));
      for (const panel of panels) {
        let reading = false;
        const load = async (initial: boolean) => {
          if (reading || !active) return;
          reading = true;
          try {
            const rows = await panel.load(this.gateway);
            if (active) this.setTable(panel.id, { rows, error: '', loading: false });
          } catch (error) {
            if (active && initial) this.setTable(panel.id, { rows: [], error: errorMessage(error), loading: false });
          } finally {
            reading = false;
          }
        };
        void load(true);
        if (panel.pollMs) timers.push(setInterval(() => void load(false), panel.pollMs));
      }
    });
  }

  protected allowed(item: Panel | RowAction): boolean {
    return !item.roles || this.gateway.has(item.roles);
  }

  protected actionsFor(actions: readonly RowAction[], row: Row): RowAction[] {
    return actions.filter(action => this.allowed(action)
      && (!action.when || action.when(row, this.gateway.signedIn())));
  }

  protected cell(column: Column, row: Row): string {
    return column.format ? column.format(row[column.key]) : show(row[column.key]);
  }

  protected reload(message = ''): void {
    this.notice.set(message);
    this.error.set('');
    this.selected.set(null);
    this.details.set(null);
    this.version.update(value => value + 1);
  }

  protected async act(action: RowAction, row: Row): Promise<void> {
    if (this.busy()) return;
    this.error.set('');
    this.notice.set('');
    this.selected.set(null);
    this.details.set(null);
    if (action.form) {
      this.selected.set({ label: action.label, form: action.form(row) });
      return;
    }
    this.busy.set(true);
    try {
      if (action.details) {
        const { title, columns, load } = action.details;
        this.details.set({ title, columns, rows: await load(this.gateway, row) });
      } else if (action.run) {
        this.reload(await action.run(this.gateway, row));
      }
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }

  private setTable(id: string, state: TableState): void {
    this.tables.update(tables => ({ ...tables, [id]: state }));
  }
}
