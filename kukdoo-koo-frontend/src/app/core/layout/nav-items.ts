export interface NavItem {
  readonly path: string;
  readonly label: string;
  readonly icon: string;
  /** Set while the screen is still a placeholder: the development phase that delivers it. */
  readonly phase?: number;
}

/** Main navigation (docs/requirements.md §14). Order is the order shown in the sidebar. */
export const NAV_ITEMS: readonly NavItem[] = [
  { path: 'dashboard', label: 'Dashboard', icon: 'space_dashboard' },
  { path: 'inbox', label: 'Inbox', icon: 'inbox', phase: 4 },
  { path: 'tasks', label: 'My Tasks', icon: 'checklist' },
  { path: 'today', label: 'Today', icon: 'today' },
  { path: 'upcoming', label: 'Upcoming', icon: 'event_upcoming' },
  { path: 'overdue', label: 'Overdue', icon: 'schedule' },
  { path: 'completed', label: 'Completed', icon: 'task_alt' },
  { path: 'categories', label: 'Categories', icon: 'label' },
  { path: 'settings', label: 'Settings', icon: 'settings', phase: 6 },
];
