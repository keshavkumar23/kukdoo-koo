import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { firstValueFrom } from 'rxjs';
import { ApiError } from '../core/error/api-error';
import { NotifyService } from '../core/notify/notify.service';
import { Task } from '../data/models';
import { TaskApi } from '../data/task.api';
import type { TaskEditorData } from '../features/task-editor/task-editor.dialog';
import { ConfirmDialog } from './dialogs/confirm.dialog';
import { ReasonDialog } from './dialogs/reason.dialog';
import { RescheduleDialog } from './dialogs/reschedule.dialog';
import { scheduleLabel } from './schedule';
import { Today } from './today';

/** What the user can do to a task, including the dialogs and messages around it. */
@Injectable({ providedIn: 'root' })
export class TaskActions {
  private readonly api = inject(TaskApi);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  private readonly today = inject(Today);

  async openEditor(data: TaskEditorData = {}): Promise<void> {
    const { TaskEditorDialog } = await import('../features/task-editor/task-editor.dialog');
    const saved = await firstValueFrom(
      this.dialog
        .open<unknown, TaskEditorData, Task>(TaskEditorDialog, { data, width: '560px', maxWidth: '95vw' })
        .afterClosed(),
    );
    if (saved) {
      this.notify.info(data.task ? 'Task saved' : 'Task added');
    }
  }

  complete(task: Task): Promise<void> {
    return this.run(async () => {
      const done = await this.api.complete(task);
      this.notify.undoable('Task completed', () => void this.reopen(done));
    });
  }

  reopen(task: Task): Promise<void> {
    return this.run(async () => {
      await this.api.reopen(task);
      this.notify.info('Task reopened');
    });
  }

  duplicate(task: Task): Promise<void> {
    return this.run(async () => {
      const copy = await this.api.duplicate(task);
      this.notify.info(`Created "${copy.title}"`);
    });
  }

  async reschedule(task: Task): Promise<void> {
    const result = await firstValueFrom(
      this.dialog.open(RescheduleDialog, { data: task, width: '460px', maxWidth: '95vw' }).afterClosed(),
    );
    if (result) {
      await this.run(async () => {
        const moved = await this.api.reschedule(task, result.date, result.time, result.reason);
        this.notify.info(`Moved to ${scheduleLabel(moved.scheduledDate!, moved.scheduledTime, this.today.date())}`);
      });
    }
  }

  async notRequired(task: Task): Promise<void> {
    const answer = await this.askReason(task, 'Mark as not required?', 'Not required');
    if (answer) {
      await this.run(async () => {
        const closed = await this.api.notRequired(task, answer.reason);
        this.notify.undoable('Marked as not required', () => void this.reopen(closed));
      });
    }
  }

  async cancel(task: Task): Promise<void> {
    const answer = await this.askReason(task, 'Cancel this task?', 'Cancel task');
    if (answer) {
      await this.run(async () => {
        const closed = await this.api.cancel(task, answer.reason);
        this.notify.undoable('Task cancelled', () => void this.reopen(closed));
      });
    }
  }

  async delete(task: Task): Promise<void> {
    const confirmed = await firstValueFrom(
      this.dialog
        .open(ConfirmDialog, {
          data: {
            title: 'Delete this task?',
            message: `"${task.title}" will be permanently deleted. This can't be undone.`,
            confirmLabel: 'Delete',
          },
          maxWidth: '440px',
        })
        .afterClosed(),
    );
    if (confirmed) {
      await this.run(async () => {
        await this.api.delete(task);
        this.notify.info('Task deleted');
      });
    }
  }

  private askReason(task: Task, title: string, confirmLabel: string) {
    return firstValueFrom(
      this.dialog
        .open(ReasonDialog, { data: { title, taskTitle: task.title, confirmLabel }, width: '440px', maxWidth: '95vw' })
        .afterClosed(),
    );
  }

  /** Network and server errors are already announced by the HTTP interceptor; this covers the rest. */
  private async run(action: () => Promise<void>): Promise<void> {
    try {
      await action();
    } catch (err) {
      if (!(err instanceof ApiError)) throw err;
      if (err.status >= 400 && err.status < 500 && err.status !== 401) {
        this.notify.error(err.detail);
      }
    }
  }
}
