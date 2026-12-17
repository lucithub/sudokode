import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AuthStore } from '../../core/auth/auth-store';

@Component({
  selector: 'app-profile-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-[72.5rem] px-4 py-8 sm:px-6" aria-labelledby="profile-heading">
      <div class="rounded-xl border border-border-subtle bg-bg-surface p-6 shadow-card">
        <h1
          id="profile-heading"
          i18n="@@profile.title"
          class="text-2xl font-bold tracking-tight text-text-primary"
        >
          Profile
        </h1>
        @if (authStore.isAuthenticated() && authStore.currentUser(); as user) {
          <p class="mt-2 font-mono text-sm text-accent-amber-text">&#64;{{ user.username }}</p>
        } @else {
          <p i18n="@@profile.placeholder" class="mt-2 text-sm text-text-muted">
            Sign in with Google or GitHub in M6 to track Ranked RP, streaks, and your 52-week
            activity heatmap.
          </p>
        }
      </div>
    </section>
  `,
})
export class ProfilePage {
  protected readonly authStore = inject(AuthStore);
}
