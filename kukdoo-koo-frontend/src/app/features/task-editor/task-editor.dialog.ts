import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { catchError, of } from 'rxjs';
import { ApiError } from '../../core/error/api-error';
import { CategoryApi } from '../../data/category.api';
import { Category, PRIORITIES, Priority, Task } from '../../data/models';
import { TaskApi } from '../../data/task.api';

/** Pass a task to edit it, or a date (or nothing) to create one. */
export interface TaskEditorData {
  task?: Task;
  date?: string;
}

function notBlank(control: AbstractControl<string>): ValidationErrors | null {
  return control.value.trim() ? null : { required: true };
}

function timeNeedsDate(control: AbstractControl<string>): ValidationErrors | null {
  return control.value && !control.parent?.get('scheduledDate')?.value ? { needsDate: true } : null;
}

/** Create/edit form. Saves itself and stays open on failure, so nothing typed is lost. */
@Component({
  selector: 'kk-task-editor-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule,
  ],
  templateUrl: './task-editor.dialog.html',
  styles: `
    mat-dialog-content { padding-top: 8px !important; }
    .wide { width: 100%; }
    .row { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 0 12px; }
    .error { margin: 0; color: var(--mat-sys-error); }
  `,
})
export class TaskEditorDialog {
  private readonly api = inject(TaskApi);
  private readonly ref = inject<MatDialogRef<TaskEditorDialog, Task>>(MatDialogRef);
  private readonly data = inject<TaskEditorData>(MAT_DIALOG_DATA);

  protected readonly task = this.data.task;
  protected readonly priorities = PRIORITIES;
  protected readonly categories = toSignal(
    inject(CategoryApi).list().pipe(catchError(() => of<Category[]>([]))),
    { initialValue: this.initialCategories() },
  );
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly form = inject(NonNullableFormBuilder).group({
    title: [this.task?.title ?? '', [notBlank, Validators.maxLength(500)]],
    scheduledDate: [this.task?.scheduledDate ?? this.data.date ?? ''],
    scheduledTime: [this.task?.scheduledTime ?? '', timeNeedsDate],
    priority: [this.task?.priority ?? ('MEDIUM' as Priority)],
    categoryId: [this.task?.category?.id ?? ''],
    description: [this.task?.description ?? ''],
    notes: [this.task?.notes ?? ''],
  });

  constructor() {
    this.form.controls.scheduledDate.valueChanges.subscribe(() =>
      this.form.controls.scheduledTime.updateValueAndValidity(),
    );
  }

  protected async save(): Promise<void> {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.errorMessage.set(null);
    const v = this.form.getRawValue();
    const input = {
      title: v.title.trim(),
      description: v.description.trim() || null,
      notes: v.notes.trim() || null,
      priority: v.priority,
      categoryId: v.categoryId || null,
      scheduledDate: v.scheduledDate || null,
      scheduledTime: v.scheduledTime || null,
    };
    try {
      this.ref.close(await (this.task ? this.api.update(this.task, input) : this.api.create(input)));
    } catch (err) {
      this.errorMessage.set(err instanceof ApiError ? err.detail : "Couldn't save. Please try again.");
    } finally {
      this.saving.set(false);
    }
  }

  /** Shows the task's own category by name until the full list has loaded. */
  private initialCategories(): Category[] {
    const own = this.data.task?.category;
    return own ? [{ ...own, pendingTasks: 0 }] : [];
  }
}
