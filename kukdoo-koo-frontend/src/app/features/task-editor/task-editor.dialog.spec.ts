import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of } from 'rxjs';
import { ApiError } from '../../core/error/api-error';
import { CategoryApi } from '../../data/category.api';
import { TaskApi } from '../../data/task.api';
import { aTask } from '../../testing';
import { TaskEditorData, TaskEditorDialog } from './task-editor.dialog';

describe('TaskEditorDialog', () => {
  const api = { create: vi.fn(), update: vi.fn() };
  const ref = { close: vi.fn() };

  async function setup(data: TaskEditorData = {}) {
    vi.resetAllMocks();
    TestBed.configureTestingModule({
      imports: [TaskEditorDialog],
      providers: [
        { provide: TaskApi, useValue: api },
        { provide: CategoryApi, useValue: { list: () => of([{ id: 'c1', name: 'Work', color: '#2F6FED', pendingTasks: 0 }]) } },
        { provide: MatDialogRef, useValue: ref },
        { provide: MAT_DIALOG_DATA, useValue: data },
      ],
    });
    const fixture = TestBed.createComponent(TaskEditorDialog);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    return {
      el,
      type(name: string, value: string) {
        const input = el.querySelector<HTMLInputElement>(`[formcontrolname=${name}]`)!;
        input.value = value;
        input.dispatchEvent(new Event('input'));
      },
      async submit() {
        el.querySelector('form')!.dispatchEvent(new Event('submit'));
        await fixture.whenStable();
      },
    };
  }

  it('needs a title', async () => {
    const { type, submit } = await setup();
    type('title', '   ');
    await submit();
    expect(api.create).not.toHaveBeenCalled();
  });

  it('creates a task from just a title', async () => {
    const { type, submit } = await setup();
    api.create.mockResolvedValue(aTask());
    type('title', ' Call mum ');
    await submit();
    expect(api.create).toHaveBeenCalledWith({
      title: 'Call mum', description: null, notes: null, priority: 'MEDIUM', categoryId: null,
      scheduledDate: null, scheduledTime: null,
    });
    expect(ref.close).toHaveBeenCalledWith(aTask());
  });

  it('does not accept a time without a date, and recovers once a date is set', async () => {
    const { type, submit } = await setup();
    type('title', 'x');
    type('scheduledTime', '10:00');
    await submit();
    expect(api.create).not.toHaveBeenCalled();
    type('scheduledDate', '2027-01-05');
    await submit();
    expect(api.create).toHaveBeenCalledTimes(1);
  });

  it('fills in an existing task and clears fields with null', async () => {
    const task = aTask({ notes: 'old', scheduledDate: '2027-01-05', scheduledTime: '15:00', category: { id: 'c1', name: 'Work', color: '#2F6FED' } });
    const { type, submit } = await setup({ task });
    type('notes', '');
    await submit();
    expect(api.update).toHaveBeenCalledWith(task, expect.objectContaining({
      title: 'Pay bill', notes: null, categoryId: 'c1', scheduledDate: '2027-01-05', scheduledTime: '15:00',
    }));
  });

  it('stays open and explains when saving fails', async () => {
    const { el, type, submit } = await setup({ task: aTask() });
    api.update.mockRejectedValue(new ApiError(409, 'Conflict', 'This task was changed elsewhere.'));
    type('title', 'Mine');
    await submit();
    expect(ref.close).not.toHaveBeenCalled();
    expect(el.querySelector('[role=alert]')?.textContent).toContain('changed elsewhere');
    expect(el.querySelector<HTMLInputElement>('[formcontrolname=title]')!.value).toBe('Mine');
  });
});
