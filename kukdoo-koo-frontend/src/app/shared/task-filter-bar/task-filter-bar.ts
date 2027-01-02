import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { debounceTime } from 'rxjs';
import { CategoryApi } from '../../data/category.api';
import { liveResource } from '../../data/live-resource';
import { PRIORITIES, TaskFilters } from '../../data/models';

/** Status value meaning "everything except the Inbox". */
export const ANY_STATUS = 'ALL';

/** Search box plus filters. Holds no state of its own: shows `filters` and emits the next ones. */
@Component({
  selector: 'kk-task-filter-bar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatIconModule, MatButtonModule,
  ],
  templateUrl: './task-filter-bar.html',
  styles: `
    .top { display: flex; align-items: center; gap: 12px; }
    .search { flex: 1; min-width: 0; }
    .panel {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 12px; align-items: center;
      margin-top: 12px; padding: 16px; border-radius: var(--kk-radius); background: var(--mat-sys-surface-container);
    }
  `,
})
export class TaskFilterBar {
  readonly filters = input<TaskFilters>({});
  readonly showStatus = input(false);
  readonly filtersChange = output<TaskFilters>();

  private readonly categoryApi = inject(CategoryApi);
  protected readonly categories = liveResource(() => ({}), () => this.categoryApi.list());
  protected readonly priorities = PRIORITIES;
  protected readonly statuses = [
    { value: 'PENDING', label: 'Pending' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'NOT_REQUIRED', label: 'Not required' },
    { value: 'CANCELLED', label: 'Cancelled' },
    { value: ANY_STATUS, label: 'Any status' },
  ];
  protected readonly sorts = [
    { value: '', label: 'Default' },
    { value: 'SCHEDULE', label: 'Date' },
    { value: 'PRIORITY', label: 'Priority' },
    { value: 'TITLE', label: 'Title' },
    { value: 'NEWEST', label: 'Newest first' },
  ];

  protected readonly expanded = signal(false);
  protected readonly search = new FormControl('', { nonNullable: true });
  protected readonly activeCount = computed(() => {
    const { q, ...rest } = this.filters();
    return Object.values(rest).filter(Boolean).length;
  });

  constructor() {
    effect(() => {
      const q = this.filters().q ?? '';
      if (q !== this.search.value.trim()) {
        this.search.setValue(q, { emitEvent: false });
      }
    });
    this.search.valueChanges.pipe(debounceTime(300), takeUntilDestroyed()).subscribe(() => this.applySearch());
  }

  protected applySearch(): void {
    const q = this.search.value.trim();
    if (q !== (this.filters().q ?? '')) {
      this.set('q', q);
    }
  }

  protected list(key: 'priority' | 'categoryId'): string[] {
    return this.filters()[key]?.split(',') ?? [];
  }

  protected setList(key: 'priority' | 'categoryId', values: string[]): void {
    this.set(key, values.join(','));
  }

  protected set(key: keyof TaskFilters, value: string): void {
    this.filtersChange.emit({ ...this.filters(), [key]: value || undefined });
  }

  protected clear(): void {
    this.filtersChange.emit({ q: this.filters().q });
  }
}
