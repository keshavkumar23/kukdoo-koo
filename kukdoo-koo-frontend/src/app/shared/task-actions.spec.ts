import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { of } from 'rxjs';
import { AuthService } from '../core/auth/auth.service';
import { ApiError } from '../core/error/api-error';
import { NotifyService } from '../core/notify/notify.service';
import { Clock } from '../core/time/clock';
import { TaskApi } from '../data/task.api';
import { aTask } from '../testing';
import { TaskActions } from './task-actions';

describe('TaskActions', () => {
  const api = {
    complete: vi.fn(), reopen: vi.fn(), delete: vi.fn(), reschedule: vi.fn(), notRequired: vi.fn(), cancel: vi.fn(),
  };
  const notify = { info: vi.fn(), error: vi.fn(), undoable: vi.fn() };
  let dialogResult: unknown;
  let actions: TaskActions;

  beforeEach(() => {
    vi.resetAllMocks();
    dialogResult = undefined;
    TestBed.configureTestingModule({
      providers: [
        { provide: TaskApi, useValue: api },
        { provide: NotifyService, useValue: notify },
        { provide: MatDialog, useValue: { open: () => ({ afterClosed: () => of(dialogResult) }) } },
        { provide: Clock, useValue: { now: () => new Date('2027-01-04T04:30:00Z') } },
        { provide: AuthService, useValue: { user: signal({ username: 'me', displayName: 'A', timezone: 'Asia/Kolkata' }) } },
      ],
    });
    actions = TestBed.inject(TaskActions);
  });

  it('completes a task and can undo it', async () => {
    const done = aTask({ status: 'COMPLETED' });
    api.complete.mockResolvedValue(done);
    await actions.complete(aTask());
    notify.undoable.mock.calls[0][1]();
    expect(api.reopen).toHaveBeenCalledWith(done);
  });

  it('deletes only after confirmation', async () => {
    dialogResult = false;
    await actions.delete(aTask());
    expect(api.delete).not.toHaveBeenCalled();
    dialogResult = true;
    await actions.delete(aTask());
    expect(api.delete).toHaveBeenCalledTimes(1);
  });

  it('passes the optional reason, and does nothing when the dialog is dismissed', async () => {
    await actions.notRequired(aTask());
    expect(api.notRequired).not.toHaveBeenCalled();
    dialogResult = { reason: null };
    await actions.notRequired(aTask());
    expect(api.notRequired).toHaveBeenCalledWith(aTask(), null);
  });

  it('says where a task was moved', async () => {
    dialogResult = { date: '2027-01-05', time: '09:00', reason: null };
    api.reschedule.mockResolvedValue(aTask({ scheduledDate: '2027-01-05', scheduledTime: '09:00' }));
    await actions.reschedule(aTask());
    expect(notify.info).toHaveBeenCalledWith('Moved to Tomorrow, 9:00 AM');
  });

  it('shows why the server refused, but leaves network errors to the interceptor', async () => {
    api.complete.mockRejectedValue(new ApiError(409, 'Conflict', 'Reopen it first.'));
    await actions.complete(aTask());
    expect(notify.error).toHaveBeenCalledWith('Reopen it first.');
    notify.error.mockReset();
    api.complete.mockRejectedValue(new ApiError(0, 'Offline', 'x'));
    await actions.complete(aTask());
    expect(notify.error).not.toHaveBeenCalled();
  });
});
