import { DOCUMENT } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthStore } from './core/auth/auth-store';
import { LocaleStore } from './core/i18n/locale-store';
import { ThemeStore } from './core/theme/theme-store';
import { CommandPalette } from './shared/ui/command-palette/command-palette';
import { CommandPaletteStore } from './shared/ui/command-palette/command-palette-store';
import { Footer } from './shared/ui/footer/footer';
import { TopBar } from './shared/ui/top-bar/top-bar';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, TopBar, Footer, CommandPalette],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly document = inject(DOCUMENT);
  protected readonly themeStore = inject(ThemeStore);
  protected readonly authStore = inject(AuthStore);
  protected readonly localeStore = inject(LocaleStore);
  protected readonly paletteStore = inject(CommandPaletteStore);

  protected skipToMain(event: Event): void {
    event.preventDefault();
    this.document.getElementById('main-content')?.focus();
  }
}
