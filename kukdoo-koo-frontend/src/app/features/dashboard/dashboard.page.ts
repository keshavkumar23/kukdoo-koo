import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Clock } from '../../core/time/clock';
import { liveResource } from '../../data/live-resource';
import { Dashboard, TaskFilters } from '../../data/models';
import { TaskApi } from '../../data/task.api';
import { greetingFor } from '../../shared/greeting';
import { TaskActions } from '../../shared/task-actions';
import { TaskFilterBar } from '../../shared/task-filter-bar/task-filter-bar';
import { TaskItem } from '../../shared/task-item/task-item';

type SectionKey = Exclude<keyof Dashboard, 'summary'>;

const SECTIONS: readonly { key: SectionKey; title: string; link: string }[] = [
  { key: 'overdue', title: 'Overdue', link: '/overdue' },
  { key: 'today', title: 'Today', link: '/today' },
  { key: 'attention', title: 'Also needs attention', link: '/attention' },
  { key: 'tomorrow', title: 'Tomorrow', link: '/tomorrow' },
  { key: 'upcoming', title: 'Upcoming', link: '/upcoming' },
  { key: 'inbox', title: 'Inbox', link: '/inbox' },
  { key: 'completed', title: 'Recently completed', link: '/completed' },
];

@Component({
  selector: 'kk-dashboard-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatIconModule, RouterLink, TaskFilterBar, TaskItem],
  templateUrl: './dashboard.page.html',
  styleUrl: './dashboard.page.scss',
})
export class DashboardPage {
  private readonly api = inject(TaskApi);
  private readonly clock = inject(Clock);
  private readonly router = inject(Router);
  private readonly user = inject(AuthService).user;
  protected readonly actions = inject(TaskActions);

  protected readonly greeting = computed(() => `${greetingFor(this.clock.now())}, ${this.user()?.displayName ?? 'there'}`);
  protected readonly todayText = computed(() =>
    this.clock.now().toLocaleDateString('en-GB', {
      weekday: 'long', day: 'numeric', month: 'long', timeZone: this.user()?.timezone,
    }),
  );
  protected readonly cards: readonly {
    key: keyof Dashboard['summary']; label: string; icon: string; link: string; params?: TaskFilters;
  }[] = [
    { key: 'total', label: 'Total tasks', icon: 'checklist', link: '/tasks', params: { status: 'ALL' } },
    { key: 'completed', label: 'Completed', icon: 'task_alt', link: '/completed' },
    { key: 'pending', label: 'Pending', icon: 'pending_actions', link: '/tasks' },
    { key: 'overdue', label: 'Overdue', icon: 'schedule', link: '/overdue' },
    { key: 'inbox', label: 'Inbox', icon: 'inbox', link: '/inbox' },
  ];

  protected readonly data = liveResource(() => ({}), () => this.api.dashboard());

  protected readonly isEmpty = computed(() => {
    const summary = this.data.value()?.summary;
    return !!summary && summary.total + summary.inbox === 0;
  });
  /** Today always shows (unless there are no tasks at all); the other sections only when they have something. */
  protected readonly visibleSections = computed(() => {
    const data = this.data.value();
    if (!data || this.isEmpty()) return [];
    return SECTIONS.map((s) => ({ ...s, section: data[s.key] })).filter((s) => s.key === 'today' || s.section.total > 0);
  });

  /** Searching or filtering from the dashboard continues in My Tasks. */
  protected search(filters: TaskFilters): void {
    void this.router.navigate(['/tasks'], { queryParams: filters });
  }
}
