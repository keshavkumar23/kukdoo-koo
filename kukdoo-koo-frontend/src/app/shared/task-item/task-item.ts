import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { CLOSED_STATUS_LABELS, PRIORITIES, Task } from '../../data/models';
import { scheduleLabel } from '../schedule';
import { TaskActions } from '../task-actions';
import { Today } from '../today';

/** One task in a list, with its actions. */
@Component({
  selector: 'kk-task-item',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatIconModule, MatMenuModule],
  templateUrl: './task-item.html',
  styleUrl: './task-item.scss',
})
export class TaskItem {
  readonly task = input.required<Task>();
  protected readonly actions = inject(TaskActions);
  private readonly today = inject(Today);

  protected readonly open = computed(() => ['INBOX', 'PENDING'].includes(this.task().status));
  protected readonly priority = computed(() => PRIORITIES.find((p) => p.value === this.task().priority));
  protected readonly closedLabel = computed(() => CLOSED_STATUS_LABELS[this.task().status]);
  protected readonly schedule = computed(() => {
    const { scheduledDate, scheduledTime } = this.task();
    return scheduledDate ? scheduleLabel(scheduledDate, scheduledTime, this.today.date()) : null;
  });
  protected readonly checkIcon = computed(() => {
    switch (this.task().status) {
      case 'COMPLETED': return 'check_circle';
      case 'NOT_REQUIRED': return 'do_not_disturb_on';
      case 'CANCELLED': return 'cancel';
      default: return 'radio_button_unchecked';
    }
  });
}
