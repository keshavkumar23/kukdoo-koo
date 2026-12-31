import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/auth/auth.service';
import { Clock } from '../../core/time/clock';
import { greetingFor } from '../../shared/greeting';

interface SummaryCard {
  readonly label: string;
  readonly icon: string;
}

@Component({
  selector: 'kk-dashboard-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule],
  templateUrl: './dashboard.page.html',
  styleUrl: './dashboard.page.scss',
})
export class DashboardPage {
  private readonly clock = inject(Clock);
  private readonly user = inject(AuthService).user;

  protected readonly greeting = computed(() => `${greetingFor(this.clock.now())}, ${this.user()?.displayName ?? 'there'}`);
  protected readonly today = this.clock.now();
  protected readonly cards: readonly SummaryCard[] = [
    { label: 'Total tasks', icon: 'checklist' },
    { label: 'Completed', icon: 'task_alt' },
    { label: 'Pending', icon: 'pending_actions' },
    { label: 'Overdue', icon: 'schedule' },
    { label: 'Inbox', icon: 'inbox' },
  ];
}
