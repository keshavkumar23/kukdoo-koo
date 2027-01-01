import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { aTask } from '../testing';
import { DataChanges } from './changes';
import { TaskInput } from './models';
import { TaskApi } from './task.api';

const input: TaskInput = {
  title: 'x', description: null, notes: null, priority: 'LOW', categoryId: null, scheduledDate: null, scheduledTime: null,
};

describe('TaskApi', () => {
  let api: TaskApi;
  let backend: HttpTestingController;
  let changes: DataChanges;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(TaskApi);
    backend = TestBed.inject(HttpTestingController);
    changes = TestBed.inject(DataChanges);
  });
  afterEach(() => backend.verify());

  it('sends only the filters that are set', () => {
    api.list({ view: 'all', page: 0, size: 25, q: 'a&b', priority: 'HIGH,LOW', from: '', status: undefined }).subscribe();
    const req = backend.expectOne((r) => r.url === '/api/v1/tasks');
    expect(req.request.params.keys().sort()).toEqual(['page', 'priority', 'q', 'size', 'view']);
    expect(req.request.params.get('q')).toBe('a&b');
    req.flush({ items: [], page: 0, size: 25, totalItems: 0 });
  });

  it('sends the edited version so stale edits are caught', async () => {
    const saved = api.update(aTask({ version: 7 }), input);
    const req = backend.expectOne('/api/v1/tasks/t1');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.headers.get('If-Match')).toBe('7');
    expect(req.request.body.description).toBeNull();
    req.flush(aTask());
    await saved;
  });

  it('announces successful writes only', async () => {
    const ok = api.complete(aTask());
    backend.expectOne('/api/v1/tasks/t1/complete').flush(aTask());
    await ok;
    expect(changes.revision()).toBe(1);

    const failed = api.complete(aTask());
    backend.expectOne('/api/v1/tasks/t1/complete').flush(null, { status: 409, statusText: 'Conflict' });
    await expect(failed).rejects.toBeTruthy();
    expect(changes.revision()).toBe(1);
  });
});
