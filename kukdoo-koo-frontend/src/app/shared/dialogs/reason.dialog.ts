import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

export interface ReasonData {
  title: string;
  taskTitle: string;
  confirmLabel: string;
}

/** Closes with { reason } (reason may be null), or undefined when dismissed. */
@Component({
  selector: 'kk-reason-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>{{ data.title }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content>
        <p>{{ data.taskTitle }}</p>
        <mat-form-field appearance="outline" class="wide">
          <mat-label>Reason (optional)</mat-label>
          <input matInput formControlName="reason" maxlength="1000" autocomplete="off" />
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Back</button>
        <button mat-flat-button type="submit">{{ data.confirmLabel }}</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `p { margin: 0 0 16px; overflow-wrap: anywhere; } .wide { width: 100%; }`,
})
export class ReasonDialog {
  protected readonly data = inject<ReasonData>(MAT_DIALOG_DATA);
  private readonly ref = inject<MatDialogRef<ReasonDialog, { reason: string | null }>>(MatDialogRef);
  protected readonly form = inject(NonNullableFormBuilder).group({ reason: [''] });

  protected submit(): void {
    this.ref.close({ reason: this.form.getRawValue().reason.trim() || null });
  }
}
