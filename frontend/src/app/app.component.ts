import { Component, computed, inject, signal } from '@angular/core';
import { Gateway, errorMessage } from './gateway.service';
import { screens, Screen } from './catalog';

@Component({
  selector: 'it-app',
  templateUrl: './app.component.html',
})
export class AppComponent {
  protected readonly gateway = inject(Gateway);
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly selectedId = signal('');
  protected readonly screens = computed(() => screens.filter(screen => this.gateway.has(screen.roles)));
  protected readonly active = computed(() => this.screens().find(screen => screen.id === this.selectedId())
    ?? this.screens()[0]);

  constructor() {
    void this.gateway.restore().catch(error => this.error.set(errorMessage(error)))
      .finally(() => this.loading.set(false));
  }

  protected select(screen: Screen): void {
    this.selectedId.set(screen.id);
  }
}
