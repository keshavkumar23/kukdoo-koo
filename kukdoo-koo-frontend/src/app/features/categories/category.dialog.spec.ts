import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { ApiError } from '../../core/error/api-error';
import { CategoryApi } from '../../data/category.api';
import { CategoryDialog } from './category.dialog';

describe('CategoryDialog', () => {
  const api = { create: vi.fn(), update: vi.fn() };
  const ref = { close: vi.fn() };

  async function save(data: unknown, name: string) {
    TestBed.configureTestingModule({
      imports: [CategoryDialog],
      providers: [
        { provide: CategoryApi, useValue: api },
        { provide: MatDialogRef, useValue: ref },
        { provide: MAT_DIALOG_DATA, useValue: data },
      ],
    });
    const fixture = TestBed.createComponent(CategoryDialog);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    const input = el.querySelector<HTMLInputElement>('[formcontrolname=name]')!;
    input.value = name;
    input.dispatchEvent(new Event('input'));
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    return el;
  }

  beforeEach(() => vi.resetAllMocks());

  it('creates with a trimmed name and a default colour', async () => {
    await save(null, ' Work ');
    expect(api.create).toHaveBeenCalledWith({ name: 'Work', color: '#2F6FED' });
  });

  it('keeps the colour when renaming', async () => {
    await save({ id: 'c1', name: 'Work', color: '#dc2626', pendingTasks: 0 }, 'Office');
    expect(api.update).toHaveBeenCalledWith('c1', { name: 'Office', color: '#DC2626' });
  });

  it('rejects a blank name and shows a duplicate-name error', async () => {
    await save(null, '  ');
    expect(api.create).not.toHaveBeenCalled();
    TestBed.resetTestingModule();
    api.create.mockRejectedValue(new ApiError(409, 'Conflict', 'You already have a category called "Work".'));
    const el = await save(null, 'work');
    expect(el.querySelector('[role=alert]')?.textContent).toContain('already have');
    expect(ref.close).not.toHaveBeenCalled();
  });
});
