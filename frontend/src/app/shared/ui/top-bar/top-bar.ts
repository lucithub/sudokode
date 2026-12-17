import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { SudokodeTheme } from '../../../core/theme/theme-store';
import { BrandMark } from '../brand-mark/brand-mark';

@Component({
  selector: 'app-top-bar',
  imports: [RouterLink, RouterLinkActive, BrandMark],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="w-full border-b border-border-subtle bg-bg-canvas">
      <div
        class="mx-auto flex min-h-14 max-w-[72.5rem] flex-wrap items-center justify-between gap-x-4 gap-y-2 px-4 py-2 sm:flex-nowrap sm:px-6 sm:py-0"
      >
        <div class="flex flex-wrap items-center gap-3 sm:gap-6">
          <a
            routerLink="/"
            class="inline-flex items-center gap-2 rounded-md py-1 text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
          >
            <app-brand-mark [size]="28" />
            <span class="font-sans text-lg font-bold tracking-tight">sudokode</span>
          </a>

          <nav
            aria-label="Primary navigation"
            i18n-aria-label="@@nav.primaryAriaLabel"
            class="flex items-center gap-1 sm:gap-2"
          >
            <a
              routerLink="/"
              routerLinkActive="text-accent-amber-text"
              [routerLinkActiveOptions]="{ exact: true }"
              i18n="@@nav.play"
              class="rounded-md px-2 py-1 text-sm font-medium text-text-muted transition-colors duration-100 hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring sm:px-2.5 sm:py-1.5"
            >
              play
            </a>
            <a
              routerLink="/leaderboards"
              routerLinkActive="text-accent-amber-text"
              i18n="@@nav.leaderboards"
              class="rounded-md px-2 py-1 text-sm font-medium text-text-muted transition-colors duration-100 hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring sm:px-2.5 sm:py-1.5"
            >
              leaderboards
            </a>
            <a
              routerLink="/profile"
              routerLinkActive="text-accent-amber-text"
              i18n="@@nav.profile"
              class="rounded-md px-2 py-1 text-sm font-medium text-text-muted transition-colors duration-100 hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring sm:px-2.5 sm:py-1.5"
            >
              profile
            </a>
          </nav>
        </div>

        <div class="flex items-center gap-2 sm:gap-3">
          <button
            type="button"
            (click)="paletteTriggerClicked.emit()"
            aria-keyshortcuts="Control+K Meta+K"
            aria-label="Open command palette"
            i18n-aria-label="@@topbar.openPaletteAriaLabel"
            class="inline-flex items-center gap-2 rounded-md border border-border-subtle bg-bg-surface px-2.5 py-1 text-xs text-text-muted transition-colors duration-100 hover:border-accent-amber hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
          >
            <span class="hidden sm:inline" i18n="@@topbar.commandsLabel">commands</span>
            <kbd class="font-mono text-xs font-medium tracking-wide text-text-primary">Ctrl+K</kbd>
          </button>

          <span
            data-testid="streak-pill"
            [attr.aria-label]="streakAriaLabel()"
            class="inline-flex items-center gap-1.5 rounded-sm border border-border-subtle bg-bg-surface px-2 py-1 font-mono text-xs font-medium tabular-nums text-streak-green-text"
          >
            <span class="size-2 rounded-full bg-streak-green" aria-hidden="true"></span>
            <span>{{ streakDays() }}d</span>
          </span>

          <button
            type="button"
            (click)="themeToggled.emit()"
            [attr.aria-pressed]="theme() === 'carbon-amber'"
            [attr.aria-label]="themeToggleAriaLabel()"
            data-testid="theme-toggle"
            class="rounded-md border border-border-subtle bg-bg-surface px-2.5 py-1 font-mono text-xs font-medium text-text-primary transition-colors duration-100 hover:border-accent-amber focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
          >
            @if (theme() === 'carbon-amber') {
              <span i18n="@@topbar.themeDarkShort">dark</span>
            } @else {
              <span i18n="@@topbar.themeLightShort">light</span>
            }
          </button>

          <a
            routerLink="/profile"
            data-testid="user-pill"
            class="hidden items-center rounded-sm border border-border-subtle bg-bg-surface px-2.5 py-1 font-mono text-xs font-medium text-text-muted transition-colors duration-100 hover:border-accent-amber hover:text-text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring sm:inline-flex"
          >
            @if (isAuthenticated() && username()) {
              <span class="text-text-primary">&#64;{{ username() }}</span>
            } @else {
              <span i18n="@@topbar.guestLabel">guest</span>
            }
          </a>
        </div>
      </div>
    </header>
  `,
})
export class TopBar {
  readonly theme = input.required<SudokodeTheme>();
  readonly isAuthenticated = input<boolean>(false);
  readonly username = input<string | null>(null);
  readonly streakDays = input<number>(0);

  readonly paletteTriggerClicked = output<void>();
  readonly themeToggled = output<void>();

  protected readonly themeToggleAriaLabel = computed(() =>
    this.theme() === 'carbon-amber'
      ? $localize`:@@topbar.switchToLightAriaLabel:Switch to light theme`
      : $localize`:@@topbar.switchToDarkAriaLabel:Switch to dark theme`,
  );

  protected readonly streakAriaLabel = computed(
    () => $localize`:@@topbar.streakAriaLabel:${this.streakDays()}:days: day streak`,
  );
}
