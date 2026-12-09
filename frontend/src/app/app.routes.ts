import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./features/hub/hub-page').then((m) => m.HubPage),
  },
  {
    path: '**',
    redirectTo: '',
  },
];
