import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./features/hub/hub-page').then((m) => m.HubPage),
  },
  {
    path: 'leaderboards',
    loadComponent: () =>
      import('./features/leaderboards/leaderboards-page').then((m) => m.LeaderboardsPage),
  },
  {
    path: 'profile',
    loadComponent: () => import('./features/profile/profile-page').then((m) => m.ProfilePage),
  },
  {
    path: '**',
    redirectTo: '',
  },
];
