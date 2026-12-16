import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { SudokodeTheme } from '../../../core/theme/theme-store';
import { BrandMark } from '../../../shared/ui/brand-mark/brand-mark';

@Component({
  selector: 'app-skeleton-status-card',
  imports: [BrandMark],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section
      class="mx-auto max-w-xl rounded-2xl border border-border-subtle bg-bg-surface p-6 shadow-sm"
      aria-labelledby="hub-heading"
    >
      <header class="flex items-center justify-between gap-4">
        <div class="flex items-center gap-3">
          <app-brand-mark [size]="40" />
          <div>
            <h1 id="hub-heading" class="text-xl font-semibold tracking-tight">sudokode</h1>
            <p i18n="@@hub.tagline" class="text-sm text-text-muted">
              Technique-graded competitive &amp; offline-ready Sudoku.
            </p>
          </div>
        </div>

        <button
          type="button"
          (click)="themeToggled.emit()"
          class="rounded-lg border border-border-subtle px-3 py-1.5 font-mono text-xs font-medium text-text-primary transition-colors hover:border-accent-amber focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
        >
          @if (theme() === 'carbon-amber') {
            <span i18n="@@hub.themeCarbonAmber">Carbon Amber</span>
          } @else {
            <span i18n="@@hub.themeAtelierInk">Atelier Ink</span>
          }
        </button>
      </header>

      <dl class="mt-6 grid grid-cols-2 gap-3 border-t border-border-subtle pt-4 text-sm">
        <div class="rounded-lg border border-border-subtle px-3 py-2">
          <dt i18n="@@hub.gridSizeLabel" class="text-xs text-text-muted">Grid capacity</dt>
          <dd class="mt-0.5 font-mono font-semibold tabular-nums text-accent-amber-text">
            {{ boardCells() }}
          </dd>
        </div>

        <div class="rounded-lg border border-border-subtle px-3 py-2">
          <dt i18n="@@hub.sessionLabel" class="text-xs text-text-muted">Session mode</dt>
          <dd class="mt-0.5 font-mono font-semibold">
            @if (isAuthenticated()) {
              <span i18n="@@hub.sessionAuthenticated">Authenticated</span>
            } @else {
              <span i18n="@@hub.sessionGuest">Guest</span>
            }
          </dd>
        </div>
      </dl>
    </section>
  `,
})
export class SkeletonStatusCard {
  readonly theme = input.required<SudokodeTheme>();
  readonly isAuthenticated = input.required<boolean>();
  readonly boardCells = input.required<number>();

  readonly themeToggled = output<void>();
}
