import { ChangeDetectionStrategy, Component, computed, effect, inject, input, numberAttribute } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { liveResource } from '../../data/live-resource';
import { TaskFilters, TaskView } from '../../data/models';
import { TaskApi } from '../../data/task.api';
import { ANY_STATUS, TaskFilterBar } from '../../shared/task-filter-bar/task-filter-bar';
import { TaskItem } from '../../shared/task-item/task-item';

const PAGE_SIZE = 25;
const ALL_STATUSES = 'PENDING,COMPLETED,NOT_REQUIRED,CANCELLED';

const EMPTY_TEXT: Partial<Record<TaskView, string>> = {
  all: 'No pending tasks. Use Add task to create one.',
  today: 'Nothing planned for today.',
  tomorrow: 'Nothing planned for tomorrow.',
  upcoming: 'Nothing coming up.',
  overdue: 'Nothing is overdue. Nice work!',
  completed: 'Tasks you complete will show up here.',
  attention: 'Nothing needs your attention.',
};

/**
 * One page for My Tasks, Today, Upcoming, Overdue and so on. `view`, `label` and `icon` come from
 * route data; filters and the page number live in the URL, so Back and bookmarks work.
 */
@Component({
  selector: 'kk-task-list-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatIconModule, MatPaginatorModule, MatProgressBarModule, TaskFilterBar, TaskItem],
  templateUrl: './task-list.page.html',
  styles: `
    header { display: flex; align-items: baseline; gap: 12px; margin-bottom: 16px; }
    h1 { margin: 0; font-size: 1.6rem; font-weight: 700; letter-spacing: -0.02em; }
    .count { color: var(--mat-sys-on-surface-variant); }
    mat-progress-bar { margin-top: 12px; }
    .idle { visibility: hidden; }
    .empty { margin-top: 24px; padding: 40px 24px; text-align: center; border-radius: var(--kk-radius);
      border: 1px dashed var(--mat-sys-outline-variant); color: var(--mat-sys-on-surface-variant); }
    .empty mat-icon { font-size: 40px; width: 40px; height: 40px; color: var(--kk-sunrise); }
    mat-paginator { background: transparent; }
  `,
})
export class TaskListPage {
  private readonly api = inject(TaskApi);
  private readonly router = inject(Router);

  readonly view = input<TaskView>('all');
  readonly label = input('');
  readonly icon = input('checklist');

  readonly q = input<string>();
  readonly priority = input<string>();
  readonly categoryId = input<string>();
  readonly status = input<string>();
  readonly from = input<string>();
  readonly to = input<string>();
  readonly sort = input<string>();
  readonly page = input(0, { transform: (v: unknown) => Math.max(0, numberAttribute(v, 0)) });

  protected readonly filters = computed<TaskFilters>(() => ({
    q: this.q(), priority: this.priority(), categoryId: this.categoryId(), status: this.status(),
    from: this.from(), to: this.to(), sort: this.sort(),
  }));
  protected readonly filtered = computed(() => Object.values(this.filters()).some(Boolean));
  protected readonly emptyText = computed(() => EMPTY_TEXT[this.view()] ?? 'Nothing here.');

  protected readonly tasks = liveResource(
    () => ({
      ...this.filters(),
      status: this.view() === 'all' ? this.effectiveStatus() : undefined,
      view: this.view(), page: this.page(), size: PAGE_SIZE,
    }),
    (query) => this.api.list(query),
  );

  constructor() {
    // Completing or deleting the last task on the last page leaves it empty: step back.
    effect(() => {
      const loaded = this.tasks.value();
      if (loaded && loaded.page === this.page() && loaded.page > 0 && !loaded.items.length) {
        this.goTo(Math.max(0, Math.ceil(loaded.totalItems / loaded.size) - 1));
      }
    });
  }

  protected apply(filters: TaskFilters): void {
    void this.router.navigate([], { queryParams: filters, replaceUrl: true });
  }

  protected goTo(page: number): void {
    void this.router.navigate([], { queryParams: { page: page || null }, queryParamsHandling: 'merge' });
  }

  private effectiveStatus(): string {
    const status = this.status() ?? 'PENDING';
    return status === ANY_STATUS ? ALL_STATUSES : status;
  }
}
