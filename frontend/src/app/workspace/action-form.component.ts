import { Component, effect, inject, input, output, signal } from '@angular/core';
import { Gateway, errorMessage } from '../gateway.service';
import { Choice, Form, Values } from './model';

@Component({
  selector: 'it-action-form',
  template: `
    <form class="action-form" (submit)="submit($event)">
      @for (field of form().fields; track field.name) {
        <div class="field">
          <label [for]="fieldId(field.name)">{{ field.label }}</label>
          @if (field.choices) {
            <select [id]="fieldId(field.name)" [name]="field.name" [required]="field.required !== false" [disabled]="optionsLoading()">
              <option value="">Select {{ field.label.toLowerCase() }}</option>
              @for (option of choices()[field.name] ?? []; track option.value) {
                <option [value]="option.value">{{ option.label }}</option>
              }
            </select>
            @if (!optionsLoading() && !optionsError() && !choices()[field.name]?.length) {
              <small>No options available yet.</small>
            }
          } @else if (field.type === 'textarea') {
            <textarea [id]="fieldId(field.name)" [name]="field.name" rows="3" [required]="field.required !== false"
                      [attr.maxlength]="field.maxLength ?? null"></textarea>
          } @else {
            <input [id]="fieldId(field.name)" [name]="field.name" [type]="field.type ?? 'text'" [required]="field.required !== false"
                   [attr.min]="field.min ?? null" [attr.step]="field.step ?? null"
                   [attr.maxlength]="field.maxLength ?? null" [placeholder]="field.placeholder ?? ''"
                   [value]="field.initialValue ?? ''">
          }
        </div>
      }
      @if (optionsError()) { <p class="alert" role="alert">{{ optionsError() }}</p> }
      <div class="actions"><button class="primary" [disabled]="busy() || optionsLoading() || !!optionsError()"
           type="submit">{{ busy() ? 'Saving…' : form().submitLabel }}</button></div>
      @if (error()) { <p class="alert" role="alert">{{ error() }}</p> }
    </form>
  `,
})
export class ActionFormComponent {
  private static nextId = 0;
  private readonly id = ++ActionFormComponent.nextId;
  private readonly gateway = inject(Gateway);
  readonly form = input.required<Form>();
  readonly version = input(0);
  readonly completed = output<string>();
  protected readonly choices = signal<Partial<Record<string, readonly Choice[]>>>({});
  protected readonly optionsLoading = signal(false);
  protected readonly optionsError = signal('');
  protected readonly busy = signal(false);
  protected readonly error = signal('');

  constructor() {
    effect((onCleanup) => {
      const fields = this.form().fields.filter(field => field.choices);
      this.version();
      const api = this.gateway;
      let active = true;
      onCleanup(() => { active = false; });
      this.optionsLoading.set(fields.some(field => typeof field.choices === 'function'));
      this.optionsError.set('');
      void Promise.all(fields.map(async field => [
        field.name, typeof field.choices === 'function' ? await field.choices(api) : field.choices ?? [],
      ] as const)).then(entries => {
        if (active) this.choices.set(Object.fromEntries(entries));
      }).catch(error => {
        if (active) this.optionsError.set(errorMessage(error));
      }).finally(() => { if (active) this.optionsLoading.set(false); });
    });
  }

  protected fieldId(name: string): string {
    return 'form-' + this.id + '-' + name;
  }

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    if (this.busy()) return;
    const element = event.currentTarget as HTMLFormElement;
    const values: Values = Object.fromEntries(new FormData(element));
    this.busy.set(true);
    this.error.set('');
    try {
      const message = await this.form().submit(this.gateway, values);
      element.reset();
      this.completed.emit(message);
    } catch (error) {
      this.error.set(errorMessage(error));
    } finally {
      this.busy.set(false);
    }
  }
}
