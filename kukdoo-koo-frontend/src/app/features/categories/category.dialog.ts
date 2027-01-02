import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ApiError } from '../../core/error/api-error';
import { CategoryApi } from '../../data/category.api';
import { Category } from '../../data/models';

const COLORS = [
  { value: '#64748B', name: 'Grey' }, { value: '#2F6FED', name: 'Blue' }, { value: '#12866F', name: 'Green' },
  { value: '#D97706', name: 'Amber' }, { value: '#E8590C', name: 'Orange' }, { value: '#DC2626', name: 'Red' },
  { value: '#C026D3', name: 'Pink' }, { value: '#7C3AED', name: 'Purple' },
];

@Component({
  selector: 'kk-category-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>{{ category ? 'Edit category' : 'New category' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()" novalidate>
      <mat-dialog-content>
        <mat-form-field appearance="outline" class="wide">
          <mat-label>Name</mat-label>
          <input matInput formControlName="name" maxlength="60" autocomplete="off" required cdkFocusInitial />
          @if (form.controls.name.invalid) {
            <mat-error>Give the category a name</mat-error>
          }
        </mat-form-field>
        <fieldset>
          <legend>Colour</legend>
          @for (c of colors; track c.value) {
            <label [style.--swatch]="c.value">
              <input type="radio" formControlName="color" [value]="c.value" />
              <span class="kk-visually-hidden">{{ c.name }}</span>
            </label>
          }
        </fieldset>
        @if (errorMessage(); as message) {
          <p class="error" role="alert">{{ message }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancel</button>
        <button mat-flat-button type="submit" [disabled]="saving()">Save</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    mat-dialog-content { padding-top: 8px !important; }
    .wide { width: 100%; }
    fieldset { display: flex; flex-wrap: wrap; gap: 10px; margin: 0; padding: 0; border: 0; }
    legend { margin-bottom: 8px; font-size: 0.9rem; color: var(--mat-sys-on-surface-variant); }
    input[type='radio'] {
      appearance: none; display: block; width: 32px; height: 32px; margin: 0; border-radius: 50%; cursor: pointer;
      background: var(--swatch); border: 3px solid var(--mat-sys-surface-container-high);
    }
    input[type='radio']:checked { outline: 2px solid var(--mat-sys-on-surface); }
    input[type='radio']:focus-visible { outline: 3px solid var(--mat-sys-primary); }
    .error { margin: 12px 0 0; color: var(--mat-sys-error); }
  `,
})
export class CategoryDialog {
  private readonly api = inject(CategoryApi);
  private readonly ref = inject<MatDialogRef<CategoryDialog, Category>>(MatDialogRef);
  protected readonly category = inject<Category | null>(MAT_DIALOG_DATA);
  protected readonly colors = COLORS;
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly form = inject(NonNullableFormBuilder).group({
    name: [this.category?.name ?? '', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(60)]],
    color: [this.category?.color.toUpperCase() ?? COLORS[1].value],
  });

  protected async save(): Promise<void> {
    if (this.form.invalid || this.saving()) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.errorMessage.set(null);
    const { name, color } = this.form.getRawValue();
    const input = { name: name.trim(), color };
    try {
      this.ref.close(await (this.category ? this.api.update(this.category.id, input) : this.api.create(input)));
    } catch (err) {
      this.errorMessage.set(err instanceof ApiError ? err.detail : "Couldn't save. Please try again.");
    } finally {
      this.saving.set(false);
    }
  }
}
