import { DOCUMENT } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Router } from '@angular/router';
import { LocaleStore } from '../../../core/i18n/locale-store';
import { ThemeStore } from '../../../core/theme/theme-store';
import { CommandPaletteStore } from './command-palette-store';

export interface PaletteCommand {
  readonly id: string;
  readonly category: string;
  readonly label: string;
  readonly keywords: readonly string[];
  readonly shortcut?: string;
  readonly run: () => void;
}

export interface ShortcutHelpItem {
  readonly keys: string;
  readonly description: string;
}

@Component({
  selector: 'app-command-palette',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:keydown)': 'onDocumentKeydown($event)',
  },
  template: `
    @if (paletteStore.isOpen()) {
      <div
        class="fixed inset-0 z-50 flex items-start justify-center px-4 pt-20 sm:pt-28"
        data-testid="command-palette-backdrop"
      >
        <button
          type="button"
          tabindex="-1"
          aria-label="Close command palette"
          i18n-aria-label="@@palette.closeAriaLabel"
          (click)="closePalette()"
          class="fixed inset-0 bg-black/60 focus:outline-none"
        ></button>

        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="command-palette-title"
          class="relative z-10 w-full max-w-lg overflow-hidden rounded-lg border border-border-subtle bg-bg-surface shadow-overlay"
        >
          <h2 id="command-palette-title" class="sr-only" i18n="@@palette.dialogTitle">
            Command Palette
          </h2>

          @if (paletteStore.view() === 'commands') {
            <div class="flex items-center gap-2 border-b border-border-subtle px-4 py-3">
              <span class="font-mono text-xs text-accent-amber-text" aria-hidden="true">&gt;</span>
              <input
                #searchInput
                type="text"
                role="combobox"
                aria-expanded="true"
                aria-controls="command-palette-list"
                aria-autocomplete="list"
                [attr.aria-activedescendant]="activeOptionId()"
                [value]="query()"
                (input)="onQueryInput($event)"
                (keydown)="onInputKeydown($event)"
                placeholder="Type a command or search..."
                i18n-placeholder="@@palette.searchPlaceholder"
                data-testid="palette-search-input"
                class="w-full bg-transparent text-sm text-text-primary placeholder:text-text-muted focus:outline-none"
              />
              <kbd
                class="rounded-sm border border-border-subtle bg-bg-elevated px-1.5 py-0.5 font-mono text-xs text-text-muted"
              >
                Esc
              </kbd>
            </div>

            <ul
              id="command-palette-list"
              role="listbox"
              aria-label="Commands"
              i18n-aria-label="@@palette.commandsAriaLabel"
              class="max-h-80 overflow-y-auto p-2"
            >
              @for (cmd of filteredCommands(); track cmd.id; let i = $index) {
                <li
                  [id]="'cmd-opt-' + cmd.id"
                  role="option"
                  [attr.aria-selected]="i === activeIndex()"
                  [attr.data-command-id]="cmd.id"
                  (mouseenter)="activeIndex.set(i)"
                >
                  <button
                    type="button"
                    tabindex="-1"
                    (click)="executeCommand(cmd)"
                    class="flex w-full cursor-pointer items-center justify-between gap-3 rounded-md px-3 py-2 text-left text-sm"
                    [class.bg-bg-selected]="i === activeIndex()"
                    [class.text-text-primary]="i === activeIndex()"
                    [class.text-text-muted]="i !== activeIndex()"
                  >
                    <div class="flex min-w-0 items-center gap-2.5">
                      <span class="font-mono text-xs text-accent-amber-text">{{
                        cmd.category
                      }}</span>
                      <span class="truncate font-medium text-text-primary">{{ cmd.label }}</span>
                    </div>

                    @if (cmd.shortcut) {
                      <kbd
                        class="shrink-0 rounded-sm border border-border-subtle bg-bg-elevated px-1.5 py-0.5 font-mono text-xs text-text-muted"
                      >
                        {{ cmd.shortcut }}
                      </kbd>
                    }
                  </button>
                </li>
              } @empty {
                <li
                  class="px-3 py-6 text-center text-sm text-text-muted"
                  i18n="@@palette.noResults"
                >
                  No matching commands.
                </li>
              }
            </ul>
          } @else {
            <div class="flex items-center justify-between border-b border-border-subtle px-4 py-3">
              <div class="flex items-center gap-2">
                <button
                  #backButton
                  type="button"
                  (click)="returnToCommands()"
                  data-testid="palette-back-button"
                  class="rounded-sm border border-border-subtle bg-bg-elevated px-2 py-0.5 font-mono text-xs text-text-primary hover:border-accent-amber focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
                >
                  <span aria-hidden="true">&larr;</span>
                  <span class="ml-1" i18n="@@palette.backButton">Back</span>
                </button>
                <span
                  class="text-sm font-semibold text-text-primary"
                  i18n="@@palette.shortcutsTitle"
                >
                  Keyboard Shortcuts
                </span>
              </div>
              <kbd
                class="rounded-sm border border-border-subtle bg-bg-elevated px-1.5 py-0.5 font-mono text-xs text-text-muted"
              >
                Esc
              </kbd>
            </div>

            <dl class="divide-y divide-border-subtle p-2" data-testid="palette-shortcuts-list">
              @for (item of shortcuts; track item.keys) {
                <div class="flex items-center justify-between gap-4 px-3 py-2 text-sm">
                  <dt class="text-text-primary">{{ item.description }}</dt>
                  <dd
                    class="shrink-0 rounded-sm border border-border-subtle bg-bg-elevated px-2 py-0.5 font-mono text-xs text-accent-amber-text"
                  >
                    {{ item.keys }}
                  </dd>
                </div>
              }
            </dl>
          }
        </div>
      </div>
    }
  `,
})
export class CommandPalette {
  private readonly document = inject(DOCUMENT);
  private readonly router = inject(Router);
  private readonly themeStore = inject(ThemeStore);
  private readonly localeStore = inject(LocaleStore);
  protected readonly paletteStore = inject(CommandPaletteStore);

  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');
  private readonly backButton = viewChild<ElementRef<HTMLButtonElement>>('backButton');

  protected readonly query = signal('');
  protected readonly activeIndex = signal(0);
  private previousFocus: HTMLElement | null = null;

  protected readonly shortcuts: readonly ShortcutHelpItem[] = [
    {
      keys: 'Ctrl+K / Cmd+K',
      description: $localize`:@@shortcut.commandPalette:Open or close command palette`,
    },
    {
      keys: 'Arrow keys',
      description: $localize`:@@shortcut.navigate:Navigate cells or palette commands`,
    },
    {
      keys: '1 - 9',
      description: $localize`:@@shortcut.digits:Place digit or toggle candidate note`,
    },
    {
      keys: 'N',
      description: $localize`:@@shortcut.notes:Toggle notes mode`,
    },
    {
      keys: 'Backspace / Del',
      description: $localize`:@@shortcut.erase:Clear selected cell`,
    },
    {
      keys: 'Z / Y',
      description: $localize`:@@shortcut.undoRedo:Undo or redo move`,
    },
    {
      keys: 'Esc',
      description: $localize`:@@shortcut.escape:Close modal or palette`,
    },
  ];

  private readonly allCommands = computed<readonly PaletteCommand[]>(() => {
    const nextThemeLabel =
      this.themeStore.theme() === 'carbon-amber'
        ? $localize`:@@cmd.switchToLight:Switch theme to Atelier Ink (Light)`
        : $localize`:@@cmd.switchToDark:Switch theme to Carbon Amber (Dark)`;

    const nextLocaleLabel =
      this.localeStore.currentLocale() === 'en'
        ? $localize`:@@cmd.switchToEs:Switch language to Español (ES)`
        : $localize`:@@cmd.switchToEn:Switch language to English (EN)`;

    return [
      {
        id: 'mode-daily',
        category: 'play',
        label: $localize`:@@cmd.launchDaily:Go to Daily Challenge`,
        keywords: ['daily', 'challenge', 'today', 'play'],
        run: () => this.navigateTo('/', { mode: 'daily' }),
      },
      {
        id: 'mode-ranked',
        category: 'play',
        label: $localize`:@@cmd.launchRanked:Go to Ranked Match`,
        keywords: ['ranked', 'rp', 'competitive', 'play'],
        run: () => this.navigateTo('/', { mode: 'ranked' }),
      },
      {
        id: 'mode-casual',
        category: 'play',
        label: $localize`:@@cmd.launchCasual:Go to Casual Practice`,
        keywords: ['casual', 'practice', 'offline', 'play'],
        run: () => this.navigateTo('/', { mode: 'casual' }),
      },
      {
        id: 'nav-hub',
        category: 'nav',
        label: $localize`:@@cmd.goHub:Go to Play Hub`,
        keywords: ['hub', 'home', 'play'],
        run: () => this.navigateTo('/'),
      },
      {
        id: 'nav-leaderboards',
        category: 'nav',
        label: $localize`:@@cmd.goLeaderboards:View Leaderboards`,
        keywords: ['leaderboards', 'rankings', 'top'],
        run: () => this.navigateTo('/leaderboards'),
      },
      {
        id: 'nav-profile',
        category: 'nav',
        label: $localize`:@@cmd.goProfile:View Profile`,
        keywords: ['profile', 'stats', 'heatmap', 'account'],
        run: () => this.navigateTo('/profile'),
      },
      {
        id: 'pref-theme',
        category: 'ui',
        label: nextThemeLabel,
        keywords: ['theme', 'dark', 'light', 'carbon', 'atelier'],
        run: () => {
          this.themeStore.toggleTheme();
          this.closePalette();
        },
      },
      {
        id: 'pref-locale',
        category: 'ui',
        label: nextLocaleLabel,
        keywords: ['language', 'locale', 'english', 'spanish', 'en', 'es', 'idioma'],
        run: () => {
          this.closePalette();
          this.localeStore.toggleLocale();
        },
      },
      {
        id: 'help-shortcuts',
        category: 'help',
        label: $localize`:@@cmd.shortcuts:Keyboard Shortcuts Cheat-Sheet`,
        keywords: ['help', 'shortcuts', 'keys', 'cheat', 'atajos'],
        shortcut: '?',
        run: () => {
          this.paletteStore.showShortcuts();
        },
      },
    ];
  });

  protected readonly filteredCommands = computed(() => {
    const q = this.query().trim().toLowerCase();
    const commands = this.allCommands();
    if (!q) {
      return commands;
    }
    return commands.filter(
      (cmd) =>
        cmd.label.toLowerCase().includes(q) ||
        cmd.category.toLowerCase().includes(q) ||
        cmd.keywords.some((kw) => kw.includes(q)),
    );
  });

  protected readonly activeOptionId = computed(() => {
    const cmds = this.filteredCommands();
    const idx = this.activeIndex();
    return cmds[idx] ? `cmd-opt-${cmds[idx].id}` : null;
  });

  constructor() {
    effect(() => {
      const open = this.paletteStore.isOpen();
      const view = this.paletteStore.view();

      if (open) {
        if (!this.previousFocus && this.document.activeElement instanceof HTMLElement) {
          this.previousFocus = this.document.activeElement;
        }
        queueMicrotask(() => {
          if (view === 'commands') {
            this.searchInput()?.nativeElement.focus();
          } else {
            this.backButton()?.nativeElement.focus();
          }
        });
      } else if (this.previousFocus) {
        const target = this.previousFocus;
        this.previousFocus = null;
        queueMicrotask(() => target.focus());
      }
    });

    effect(() => {
      const open = this.paletteStore.isOpen();
      const view = this.paletteStore.view();
      const activeId = this.activeOptionId();

      if (open && view === 'commands' && activeId) {
        queueMicrotask(() => {
          this.document.getElementById(activeId)?.scrollIntoView?.({ block: 'nearest' });
        });
      }
    });
  }

  protected onDocumentKeydown(event: KeyboardEvent): void {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
      event.preventDefault();
      this.query.set('');
      this.activeIndex.set(0);
      this.paletteStore.toggle();
      return;
    }

    if (!this.paletteStore.isOpen()) {
      return;
    }

    if (event.key === 'Escape') {
      event.preventDefault();
      this.closePalette();
      return;
    }

    if (event.key === 'Tab') {
      event.preventDefault();
      if (this.paletteStore.view() === 'commands') {
        this.searchInput()?.nativeElement.focus();
      } else {
        this.backButton()?.nativeElement.focus();
      }
    }
  }

  protected onInputKeydown(event: KeyboardEvent): void {
    const commands = this.filteredCommands();
    if (commands.length === 0) {
      return;
    }

    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        this.activeIndex.update((i) => (i + 1) % commands.length);
        break;
      case 'ArrowUp':
        event.preventDefault();
        this.activeIndex.update((i) => (i - 1 + commands.length) % commands.length);
        break;
      case 'Home':
        event.preventDefault();
        this.activeIndex.set(0);
        break;
      case 'End':
        event.preventDefault();
        this.activeIndex.set(commands.length - 1);
        break;
      case 'Enter': {
        event.preventDefault();
        const selected = commands[this.activeIndex()];
        if (selected) {
          this.executeCommand(selected);
        }
        break;
      }
    }
  }

  protected onQueryInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.query.set(value);
    this.activeIndex.set(0);
  }

  protected executeCommand(cmd: PaletteCommand): void {
    cmd.run();
  }

  protected returnToCommands(): void {
    this.query.set('');
    this.activeIndex.set(0);
    this.paletteStore.showCommands();
  }

  protected closePalette(): void {
    this.query.set('');
    this.activeIndex.set(0);
    this.paletteStore.close();
  }

  private navigateTo(path: string, queryParams?: Record<string, string>): void {
    this.closePalette();
    void this.router.navigate([path], queryParams ? { queryParams } : undefined);
  }
}
