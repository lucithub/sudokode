import { Injectable, signal } from '@angular/core';

export type PaletteView = 'commands' | 'shortcuts';

/**
 * Global open/close and view state for the instant Ctrl+K Command Palette.
 */
@Injectable({ providedIn: 'root' })
export class CommandPaletteStore {
  private readonly _isOpen = signal(false);
  private readonly _view = signal<PaletteView>('commands');

  readonly isOpen = this._isOpen.asReadonly();
  readonly view = this._view.asReadonly();

  open(view: PaletteView = 'commands'): void {
    this._view.set(view);
    this._isOpen.set(true);
  }

  close(): void {
    this._isOpen.set(false);
    this._view.set('commands');
  }

  toggle(): void {
    if (this._isOpen()) {
      this.close();
    } else {
      this.open('commands');
    }
  }

  showShortcuts(): void {
    this._view.set('shortcuts');
  }

  showCommands(): void {
    this._view.set('commands');
  }
}
