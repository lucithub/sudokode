import { DOCUMENT } from '@angular/common';
import { Injectable, computed, effect, inject, signal } from '@angular/core';

export type SudokodeTheme = 'carbon-amber' | 'atelier-ink';

/**
 * Reactive theme store controlling Carbon Amber (Dark default) and Atelier Ink (Light).
 */
@Injectable({ providedIn: 'root' })
export class ThemeStore {
  private readonly document = inject(DOCUMENT);
  private readonly _theme = signal<SudokodeTheme>('carbon-amber');

  readonly theme = this._theme.asReadonly();
  readonly isDark = computed(() => this._theme() === 'carbon-amber');

  constructor() {
    effect(() => {
      this.document.documentElement.classList.toggle('dark', this.isDark());
    });
  }

  setTheme(theme: SudokodeTheme): void {
    this._theme.set(theme);
  }

  toggleTheme(): void {
    this._theme.update((current) => (current === 'carbon-amber' ? 'atelier-ink' : 'carbon-amber'));
  }
}
