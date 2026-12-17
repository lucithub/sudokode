import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-leaderboards-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section
      class="mx-auto max-w-[72.5rem] px-4 py-8 sm:px-6"
      aria-labelledby="leaderboards-heading"
    >
      <div class="rounded-xl border border-border-subtle bg-bg-surface p-6 shadow-card">
        <h1
          id="leaderboards-heading"
          i18n="@@leaderboards.title"
          class="text-2xl font-bold tracking-tight text-text-primary"
        >
          Leaderboards
        </h1>
        <p i18n="@@leaderboards.placeholder" class="mt-2 text-sm text-text-muted">
          Global Ranked and Today's Daily standings will appear here in M9.
        </p>
      </div>
    </section>
  `,
})
export class LeaderboardsPage {}
