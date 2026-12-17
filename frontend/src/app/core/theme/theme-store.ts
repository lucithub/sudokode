import { DOCUMENT } from '@angular/common';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { THEME_PREFERENCE_KEY } from '../storage/storage-keys.model';

export type SudokodeTheme = 'carbon-amber' | 'atelier-ink';

const DARK_THEME_COLOR = '#16171A';
const LIGHT_THEME_COLOR = '#F6F5F1';

function readStoredTheme(doc: Document): SudokodeTheme {
  try {
    const stored = doc.defaultView?.localStorage?.getItem(THEME_PREFERENCE_KEY);
    if (stored === 'carbon-amber' || stored === 'atelier-ink') {
      return stored;
    }
  } catch {
    // Ignore storage access errors in restricted browsing contexts.
  }
  return 'carbon-amber';
}

/**
 * Reactive theme store controlling Carbon Amber (Dark default) and Atelier Ink (Light).
 * Persists user preference to localStorage under THEME_PREFERENCE_KEY.
 */
@Injectable({ providedIn: 'root' })
export class ThemeStore {
  private readonly document = inject(DOCUMENT);
  private readonly _theme = signal<SudokodeTheme>(readStoredTheme(this.document));

  readonly theme = this._theme.asReadonly();
  readonly isDark = computed(() => this._theme() === 'carbon-amber');

  constructor() {
    effect(() => {
      const current = this._theme();
      const dark = current === 'carbon-amber';
      this.document.documentElement.classList.toggle('dark', dark);

      const themeMeta = this.document.querySelector('meta[name="theme-color"]');
      themeMeta?.setAttribute('content', dark ? DARK_THEME_COLOR : LIGHT_THEME_COLOR);

      try {
        this.document.defaultView?.localStorage?.setItem(THEME_PREFERENCE_KEY, current);
      } catch {
        // Ignore storage write errors in restricted browsing contexts.
      }
    });
  }

  setTheme(theme: SudokodeTheme): void {
    this._theme.set(theme);
  }

  toggleTheme(): void {
    this._theme.update((current) => (current === 'carbon-amber' ? 'atelier-ink' : 'carbon-amber'));
  }
}
