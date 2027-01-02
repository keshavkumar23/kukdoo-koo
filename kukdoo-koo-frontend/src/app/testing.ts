import { Task } from './data/models';

/** Test helper: a pending task with sensible defaults. */
export function aTask(overrides: Partial<Task> = {}): Task {
  return {
    id: 't1', title: 'Pay bill', status: 'PENDING', priority: 'MEDIUM', timezone: 'Asia/Kolkata',
    overdue: false, carriedForward: false, repeatedlyPostponed: false, rescheduleCount: 0, postponeCount: 0,
    version: 0, createdAt: '2027-01-01T00:00:00Z', updatedAt: '2027-01-01T00:00:00Z', ...overrides,
  };
}
