import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guards';
import { NAV_ITEMS } from './core/layout/nav-items';

const placeholderRoutes: Routes = NAV_ITEMS.filter((item) => item.path !== 'dashboard').map((item) => ({
  path: item.path,
  title: `${item.label} · kukdoo-koo`,
  data: { label: item.label, icon: item.icon, phase: item.phase },
  loadComponent: () => import('./features/coming-soon/coming-soon.page').then((m) => m.ComingSoonPage),
}));

export const routes: Routes = [
  {
    path: 'login',
    title: 'Log in · kukdoo-koo',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login.page').then((m) => m.LoginPage),
  },
  {
    path: '',
    loadComponent: () => import('./core/layout/shell').then((m) => m.Shell),
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        title: 'Dashboard · kukdoo-koo',
        loadComponent: () => import('./features/dashboard/dashboard.page').then((m) => m.DashboardPage),
      },
      ...placeholderRoutes,
    ],
  },
  { path: '**', redirectTo: '' },
];
