export interface NavItem {
  readonly path: string;
  readonly label: string;
  readonly icon: string;
  /** Development phase that delivers this screen (shown on placeholder pages). */
  readonly phase: number;
}

/** Main navigation (docs/requirements.md §14). Order is the order shown in the sidebar. */
export const NAV_ITEMS: readonly NavItem[] = [
  { path: 'dashboard', label: 'Dashboard', icon: 'space_dashboard', phase: 3 },
  { path: 'inbox', label: 'Inbox', icon: 'inbox', phase: 4 },
  { path: 'tasks', label: 'My Tasks', icon: 'checklist', phase: 3 },
  { path: 'today', label: 'Today', icon: 'today', phase: 3 },
  { path: 'upcoming', label: 'Upcoming', icon: 'event_upcoming', phase: 3 },
  { path: 'overdue', label: 'Overdue', icon: 'schedule', phase: 3 },
  { path: 'completed', label: 'Completed', icon: 'task_alt', phase: 3 },
  { path: 'categories', label: 'Categories', icon: 'label', phase: 3 },
  { path: 'settings', label: 'Settings', icon: 'settings', phase: 6 },
];
