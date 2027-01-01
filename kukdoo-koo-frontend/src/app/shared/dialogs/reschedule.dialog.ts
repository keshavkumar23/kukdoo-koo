import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Task } from '../../data/models';
import { addDays } from '../schedule';
import { Today } from '../today';

export interface RescheduleResult {
  date: string;
  time: string | null;
  reason: string | null;
}

@Component({
  selector: 'kk-reschedule-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule, MatDialogModule, MatButtonModule, MatChipsModule, MatFormFieldModule, MatInputModule,
  ],
  template: `
    <h2 mat-dialog-title>Reschedule</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content>
        <p>{{ task.title }}</p>
        <mat-chip-set aria-label="Quick dates">
          @for (quick of quickDates; track quick.label) {
            <mat-chip-option [selectable]="false" (click)="form.controls.date.setValue(quick.date)">
              {{ quick.label }}
            </mat-chip-option>
          }
        </mat-chip-set>
        <div class="row">
          <mat-form-field appearance="outline">
            <mat-label>Date</mat-label>
            <input matInput type="date" formControlName="date" required />
            @if (form.controls.date.invalid) {
              <mat-error>Pick a date</mat-error>
            }
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Time (optional)</mat-label>
            <input matInput type="time" formControlName="time" />
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline" class="wide">
          <mat-label>Reason (optional)</mat-label>
          <input matInput formControlName="reason" maxlength="1000" autocomplete="off" />
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancel</button>
        <button mat-flat-button type="submit">Reschedule</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    p { margin: 0 0 12px; overflow-wrap: anywhere; }
    .row { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 0 12px; margin-top: 16px; }
    .wide { width: 100%; }
  `,
})
export class RescheduleDialog {
  protected readonly task = inject<Task>(MAT_DIALOG_DATA);
  private readonly ref = inject<MatDialogRef<RescheduleDialog, RescheduleResult>>(MatDialogRef);
  private readonly today = inject(Today).date();

  protected readonly quickDates = [
    { label: 'Today', date: this.today },
    { label: 'Tomorrow', date: addDays(this.today, 1) },
    { label: 'In a week', date: addDays(this.today, 7) },
  ];
  protected readonly form = inject(NonNullableFormBuilder).group({
    date: [this.task.scheduledDate ?? '', Validators.required],
    time: [this.task.scheduledTime ?? ''],
    reason: [''],
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { date, time, reason } = this.form.getRawValue();
    this.ref.close({ date, time: time || null, reason: reason.trim() || null });
  }
}
