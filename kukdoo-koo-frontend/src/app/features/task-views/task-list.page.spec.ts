import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ApiError } from '../../core/error/api-error';
import { CategoryApi } from '../../data/category.api';
import { DataChanges } from '../../data/changes';
import { Task } from '../../data/models';
import { TaskApi } from '../../data/task.api';
import { aTask } from '../../testing';
import { TaskListPage } from './task-list.page';

describe('TaskListPage', () => {
  const list = vi.fn();
  const pageOf = (items: Task[], page = 0, totalItems = items.length) => of({ items, page, size: 25, totalItems });

  async function setup(inputs: Record<string, unknown>) {
    TestBed.configureTestingModule({
      imports: [TaskListPage],
      providers: [
        provideRouter([]),
        { provide: TaskApi, useValue: { list } },
        { provide: CategoryApi, useValue: { list: () => of([]) } },
        { provide: AuthService, useValue: { user: signal(null) } },
      ],
    });
    const fixture = TestBed.createComponent(TaskListPage);
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    for (const [key, value] of Object.entries(inputs)) fixture.componentRef.setInput(key, value);
    await fixture.whenStable();
    return { fixture, navigate, el: fixture.nativeElement as HTMLElement };
  }

  beforeEach(() => list.mockReset());

  it('loads its view and lists the tasks', async () => {
    list.mockReturnValue(pageOf([aTask(), aTask({ id: 't2', title: 'Second' })]));
    const { el } = await setup({ view: 'today', label: 'Today' });
    expect(list).toHaveBeenLastCalledWith(expect.objectContaining({ view: 'today', page: 0, status: undefined }));
    expect(el.querySelectorAll('kk-task-item').length).toBe(2);
    expect(el.textContent).toContain('2 tasks');
  });

  it('shows pending tasks by default in My Tasks, and every status on request', async () => {
    list.mockReturnValue(pageOf([]));
    const { fixture } = await setup({ view: 'all' });
    expect(list).toHaveBeenLastCalledWith(expect.objectContaining({ status: 'PENDING' }));
    fixture.componentRef.setInput('status', 'ALL');
    await fixture.whenStable();
    expect(list).toHaveBeenLastCalledWith(expect.objectContaining({ status: 'PENDING,COMPLETED,NOT_REQUIRED,CANCELLED' }));
  });

  it('reloads after any change', async () => {
    list.mockReturnValue(pageOf([aTask()]));
    const { fixture, el } = await setup({ view: 'overdue' });
    list.mockReturnValue(pageOf([]));
    TestBed.inject(DataChanges).notify();
    await fixture.whenStable();
    expect(el.querySelectorAll('kk-task-item').length).toBe(0);
    expect(el.textContent).toContain('Nothing is overdue');
  });

  it('tells "no matches" apart from "nothing here"', async () => {
    list.mockReturnValue(pageOf([]));
    const { el } = await setup({ view: 'all', q: 'zzz' });
    expect(el.textContent).toContain('No tasks match');
  });

  it('steps back when the last page becomes empty', async () => {
    list.mockReturnValue(pageOf([], 2, 50));
    const { navigate } = await setup({ view: 'all', page: '2' });
    expect(navigate).toHaveBeenCalledWith([], expect.objectContaining({ queryParams: { page: 1 } }));
  });

  it('explains a failed load', async () => {
    list.mockReturnValue(throwError(() => new ApiError(0, 'Offline', "Can't reach the server.")));
    const { el } = await setup({ view: 'all' });
    expect(el.querySelector('[role=alert]')?.textContent).toContain("Can't reach the server.");
  });
});
