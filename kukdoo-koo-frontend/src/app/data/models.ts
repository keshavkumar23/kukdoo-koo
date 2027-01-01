/** API shapes (docs/architecture.md §5). The backend leaves out fields that have no value. */
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type TaskStatus = 'INBOX' | 'PENDING' | 'COMPLETED' | 'NOT_REQUIRED' | 'CANCELLED';
export type TaskView =
  | 'all' | 'inbox' | 'today' | 'tomorrow' | 'upcoming' | 'overdue' | 'completed' | 'attention';
export type TaskSort = 'SCHEDULE' | 'PRIORITY' | 'TITLE' | 'NEWEST' | 'RECENTLY_COMPLETED';

export interface Task {
  id: string;
  title: string;
  description?: string;
  notes?: string;
  status: TaskStatus;
  priority?: Priority;
  category?: { id: string; name: string; color: string };
  /** YYYY-MM-DD in the task's timezone. */
  scheduledDate?: string;
  /** HH:mm, or missing for an all-day task. */
  scheduledTime?: string;
  timezone: string;
  dueAt?: string;
  overdue: boolean;
  carriedForward: boolean;
  repeatedlyPostponed: boolean;
  rescheduleCount: number;
  postponeCount: number;
  completedAt?: string;
  resolvedAt?: string;
  resolutionReason?: string;
  version: number;
  createdAt: string;
  updatedAt: string;
}

/** Editable fields. null clears a value. */
export interface TaskInput {
  title: string;
  description: string | null;
  notes: string | null;
  priority: Priority;
  categoryId: string | null;
  scheduledDate: string | null;
  scheduledTime: string | null;
}

export interface TaskPage {
  items: Task[];
  page: number;
  size: number;
  totalItems: number;
}

/** List filters in the form used by both the page URL and the API: lists are comma-separated. */
export interface TaskFilters {
  q?: string;
  priority?: string;
  categoryId?: string;
  status?: string;
  from?: string;
  to?: string;
  sort?: string;
}

export interface Category {
  id: string;
  name: string;
  color: string;
  pendingTasks: number;
}

export interface Section {
  total: number;
  items: Task[];
}

export interface Dashboard {
  summary: { total: number; completed: number; pending: number; overdue: number; inbox: number };
  today: Section;
  tomorrow: Section;
  upcoming: Section;
  overdue: Section;
  attention: Section;
  inbox: Section;
  completed: Section;
}

export const PRIORITIES: readonly { value: Priority; label: string; icon: string }[] = [
  { value: 'CRITICAL', label: 'Critical', icon: 'priority_high' },
  { value: 'HIGH', label: 'High', icon: 'keyboard_double_arrow_up' },
  { value: 'MEDIUM', label: 'Medium', icon: 'drag_handle' },
  { value: 'LOW', label: 'Low', icon: 'keyboard_arrow_down' },
];

export const CLOSED_STATUS_LABELS: Partial<Record<TaskStatus, string>> = {
  COMPLETED: 'Completed',
  NOT_REQUIRED: 'Not required',
  CANCELLED: 'Cancelled',
};
