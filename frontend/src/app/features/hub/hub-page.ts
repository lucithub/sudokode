import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AuthStore } from '../../core/auth/auth-store';
import { BOARD_CELL_COUNT } from '../../core/engine/board.model';
import { ThemeStore } from '../../core/theme/theme-store';
import { SkeletonStatusCard } from './components/skeleton-status-card';

@Component({
  selector: 'app-hub-page',
  imports: [SkeletonStatusCard],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="mx-auto flex max-w-[72.5rem] items-center justify-center px-4 py-12 sm:px-6">
      <app-skeleton-status-card
        [theme]="themeStore.theme()"
        [isAuthenticated]="authStore.isAuthenticated()"
        [boardCells]="boardCells"
        (themeToggled)="themeStore.toggleTheme()"
      />
    </div>
  `,
})
export class HubPage {
  protected readonly themeStore = inject(ThemeStore);
  protected readonly authStore = inject(AuthStore);
  protected readonly boardCells = BOARD_CELL_COUNT;
}
