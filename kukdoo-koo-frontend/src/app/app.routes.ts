import { Route, Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guards';
import { NAV_ITEMS } from './core/layout/nav-items';
import { TaskView } from './data/models';

const placeholderRoutes: Routes = NAV_ITEMS.filter((item) => item.phase).map((item) => ({
  path: item.path,
  title: `${item.label} · kukdoo-koo`,
  data: { label: item.label, icon: item.icon, phase: item.phase },
  loadComponent: () => import('./features/coming-soon/coming-soon.page').then((m) => m.ComingSoonPage),
}));

const taskList = (path: string, view: TaskView, label: string, icon: string): Route => ({
  path,
  title: `${label} · kukdoo-koo`,
  data: { view, label, icon },
  loadComponent: () => import('./features/task-views/task-list.page').then((m) => m.TaskListPage),
});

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
      taskList('tasks', 'all', 'My Tasks', 'checklist'),
      taskList('today', 'today', 'Today', 'today'),
      taskList('tomorrow', 'tomorrow', 'Tomorrow', 'event'),
      taskList('upcoming', 'upcoming', 'Upcoming', 'event_upcoming'),
      taskList('overdue', 'overdue', 'Overdue', 'schedule'),
      taskList('completed', 'completed', 'Completed', 'task_alt'),
      taskList('attention', 'attention', 'Needs attention', 'notification_important'),
      {
        path: 'categories',
        title: 'Categories · kukdoo-koo',
        loadComponent: () => import('./features/categories/categories.page').then((m) => m.CategoriesPage),
      },
      ...placeholderRoutes,
    ],
  },
  { path: '**', redirectTo: '' },
];
