import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { SudokodeLocale } from '../../../core/i18n/locale-store';

@Component({
  selector: 'app-footer',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <footer class="w-full border-t border-border-subtle bg-bg-canvas">
      <div
        class="mx-auto flex max-w-[72.5rem] flex-wrap items-center justify-between gap-3 px-4 py-4 text-xs text-text-muted sm:px-6"
      >
        <div class="flex flex-wrap items-center gap-4">
          <span class="font-mono tabular-nums" data-testid="app-version">v{{ version() }}</span>

          <a
            href="https://github.com/lucithub/sudokode"
            target="_blank"
            rel="noopener noreferrer"
            class="rounded-sm transition-colors duration-100 hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
          >
            github
          </a>

          <a
            href="https://cafecito.app/lvcafecito"
            target="_blank"
            rel="noopener noreferrer"
            i18n="@@footer.supportCreator"
            class="rounded-sm transition-colors duration-100 hover:text-accent-amber-text focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
          >
            support creator
          </a>
        </div>

        <div
          role="group"
          aria-label="Language switcher"
          i18n-aria-label="@@footer.languageSwitcherAriaLabel"
          class="inline-flex items-center gap-1 rounded-md border border-border-subtle bg-bg-surface p-0.5 font-mono"
        >
          <button
            type="button"
            (click)="localeSelected.emit('en')"
            [attr.aria-pressed]="currentLocale() === 'en'"
            data-testid="locale-en"
            class="rounded-sm px-2 py-0.5 text-xs font-medium transition-colors duration-100 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
            [class.bg-bg-elevated]="currentLocale() === 'en'"
            [class.text-accent-amber-text]="currentLocale() === 'en'"
            [class.text-text-muted]="currentLocale() !== 'en'"
          >
            EN
          </button>
          <button
            type="button"
            (click)="localeSelected.emit('es')"
            [attr.aria-pressed]="currentLocale() === 'es'"
            data-testid="locale-es"
            class="rounded-sm px-2 py-0.5 text-xs font-medium transition-colors duration-100 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
            [class.bg-bg-elevated]="currentLocale() === 'es'"
            [class.text-accent-amber-text]="currentLocale() === 'es'"
            [class.text-text-muted]="currentLocale() !== 'es'"
          >
            ES
          </button>
        </div>
      </div>
    </footer>
  `,
})
export class Footer {
  readonly currentLocale = input.required<SudokodeLocale>();
  readonly version = input<string>('0.1.0');

  readonly localeSelected = output<SudokodeLocale>();
}
