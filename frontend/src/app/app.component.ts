import { Component, computed, inject, signal } from '@angular/core';
import { Gateway, errorMessage } from './gateway.service';
import { roleHelp } from './role-help';
import { screens, Screen } from './catalog';
import { WorkspaceComponent } from './workspace/workspace.component';

@Component({
  selector: 'it-app',
  imports: [WorkspaceComponent],
  templateUrl: './app.component.html',
})
export class AppComponent {
  protected readonly gateway = inject(Gateway);
  protected readonly roleHelp = roleHelp;
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly selectedId = signal('');
  protected readonly screens = computed(() => screens.filter(screen => this.gateway.has(screen.roles)));
  protected readonly active = computed(() => this.screens().find(screen => screen.id === this.selectedId())
    ?? this.screens().at(0));

  constructor() {
    void this.gateway.restore().catch(error => this.error.set(errorMessage(error)))
      .finally(() => this.loading.set(false));
  }

  protected select(screen: Screen): void {
    this.selectedId.set(screen.id);
  }
}
