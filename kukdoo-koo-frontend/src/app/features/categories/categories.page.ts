import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiError } from '../../core/error/api-error';
import { NotifyService } from '../../core/notify/notify.service';
import { CategoryApi } from '../../data/category.api';
import { liveResource } from '../../data/live-resource';
import { Category } from '../../data/models';
import { ConfirmDialog } from '../../shared/dialogs/confirm.dialog';
import { CategoryDialog } from './category.dialog';

@Component({
  selector: 'kk-categories-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatIconModule, RouterLink],
  template: `
    <header>
      <h1>Categories</h1>
      <button mat-stroked-button (click)="edit(null)"><mat-icon>add</mat-icon>New category</button>
    </header>
    @if (categories.error(); as message) {
      <div class="empty" role="alert">
        <p>{{ message }}</p>
        <button mat-stroked-button (click)="categories.reload()">Try again</button>
      </div>
    } @else {
      <ul>
        @for (c of categories.value() ?? []; track c.id) {
          <li>
            <i class="dot" [style.background]="c.color"></i>
            <a routerLink="/tasks" [queryParams]="{ categoryId: c.id }">{{ c.name }}</a>
            <span class="count">{{ c.pendingTasks }} pending</span>
            <button mat-icon-button (click)="edit(c)" [attr.aria-label]="'Edit ' + c.name"><mat-icon>edit</mat-icon></button>
            <button mat-icon-button (click)="remove(c)" [attr.aria-label]="'Delete ' + c.name"><mat-icon>delete</mat-icon></button>
          </li>
        } @empty {
          @if (!categories.loading()) {
            <li class="empty">Group your tasks with categories like Work, Home or Bills.</li>
          }
        }
      </ul>
    }
  `,
  styles: `
    header { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 16px; }
    h1 { margin: 0; font-size: 1.6rem; font-weight: 700; letter-spacing: -0.02em; }
    ul { margin: 0; padding: 0; list-style: none; }
    li { display: flex; align-items: center; gap: 12px; padding: 4px 0; border-bottom: 1px solid var(--mat-sys-outline-variant); }
    li a { flex: 1; min-width: 0; color: inherit; font-weight: 500; overflow-wrap: anywhere; }
    .dot { flex: none; width: 14px; height: 14px; border-radius: 50%; }
    .count { font-size: 0.85rem; color: var(--mat-sys-on-surface-variant); }
    .empty { display: block; padding: 40px 24px; text-align: center; border-radius: var(--kk-radius);
      border: 1px dashed var(--mat-sys-outline-variant); color: var(--mat-sys-on-surface-variant); }
  `,
})
export class CategoriesPage {
  private readonly api = inject(CategoryApi);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  protected readonly categories = liveResource(() => ({}), () => this.api.list());

  protected edit(category: Category | null): void {
    this.dialog.open(CategoryDialog, { data: category, width: '420px', maxWidth: '95vw' });
  }

  protected async remove(category: Category): Promise<void> {
    const confirmed = await firstValueFrom(
      this.dialog
        .open(ConfirmDialog, {
          data: {
            title: 'Delete this category?',
            message: `Tasks in "${category.name}" are kept, without a category.`,
            confirmLabel: 'Delete',
          },
          maxWidth: '440px',
        })
        .afterClosed(),
    );
    if (!confirmed) return;
    try {
      await this.api.delete(category.id);
      this.notify.info('Category deleted');
    } catch (err) {
      if (!(err instanceof ApiError)) throw err;
      if (err.status === 404 || err.status === 409) this.notify.error(err.detail);
    }
  }
}
