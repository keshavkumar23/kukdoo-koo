import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../core/auth/auth.service';
import { Clock } from '../../core/time/clock';
import { Task } from '../../data/models';
import { aTask } from '../../testing';
import { TaskActions } from '../task-actions';
import { TaskItem } from './task-item';

describe('TaskItem', () => {
  const actions = { complete: vi.fn(), reopen: vi.fn(), openEditor: vi.fn() };

  async function render(task: Task) {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      imports: [TaskItem],
      providers: [
        { provide: TaskActions, useValue: actions },
        { provide: Clock, useValue: { now: () => new Date('2027-01-04T04:30:00Z') } },
        { provide: AuthService, useValue: { user: signal({ username: 'me', displayName: 'A', timezone: 'Asia/Kolkata' }) } },
      ],
    });
    const fixture = TestBed.createComponent(TaskItem);
    fixture.componentRef.setInput('task', task);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows schedule, priority, category and overdue state as text', async () => {
    const el = await render(aTask({
      scheduledDate: '2027-01-03', scheduledTime: '15:00', overdue: true, priority: 'HIGH',
      category: { id: 'c', name: 'Bills', color: '#12866F' },
    }));
    for (const text of ['Pay bill', 'Yesterday, 3:00 PM', 'Overdue', 'High', 'Bills']) {
      expect(el.textContent).toContain(text);
    }
  });

  it('marks carried-forward and repeatedly postponed tasks', async () => {
    const el = await render(aTask({ carriedForward: true, repeatedlyPostponed: true, postponeCount: 4 }));
    expect(el.textContent).toContain('Carried forward');
    expect(el.textContent).toContain('Postponed 4 times');
  });

  it('completes a pending task and opens the editor from the title', async () => {
    const el = await render(aTask());
    el.querySelector<HTMLButtonElement>('[aria-label="Complete Pay bill"]')!.click();
    expect(actions.complete).toHaveBeenCalled();
    el.querySelector<HTMLButtonElement>('button.title')!.click();
    expect(actions.openEditor).toHaveBeenCalled();
  });

  it('offers reopen, not edit, for a closed task and shows the reason', async () => {
    const el = await render(aTask({ status: 'NOT_REQUIRED', resolutionReason: 'Plans changed' }));
    expect(el.querySelector('button.title')).toBeNull();
    expect(el.textContent).toContain('Not required');
    expect(el.textContent).toContain('Plans changed');
    el.querySelector<HTMLButtonElement>('[aria-label="Reopen Pay bill"]')!.click();
    expect(actions.reopen).toHaveBeenCalled();
  });
});
