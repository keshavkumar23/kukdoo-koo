import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, firstValueFrom, tap } from 'rxjs';
import { APP_CONFIG } from '../core/config/app-config';
import { DataChanges } from './changes';
import { Dashboard, Task, TaskFilters, TaskInput, TaskPage, TaskView } from './models';

export interface TaskQuery extends TaskFilters {
  view: TaskView;
  page: number;
  size: number;
}

@Injectable({ providedIn: 'root' })
export class TaskApi {
  private readonly http = inject(HttpClient);
  private readonly changes = inject(DataChanges);
  private readonly base = inject(APP_CONFIG).apiBaseUrl;

  list(query: TaskQuery): Observable<TaskPage> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(query)) {
      if (value !== undefined && value !== '') {
        params = params.set(key, value);
      }
    }
    return this.http.get<TaskPage>(`${this.base}/tasks`, { params });
  }

  dashboard(): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${this.base}/dashboard`);
  }

  create(input: TaskInput): Promise<Task> {
    return this.write(this.http.post<Task>(`${this.base}/tasks`, input));
  }

  /** Sends the version being edited; the server answers 409 if the task has changed since. */
  update(task: Task, input: TaskInput): Promise<Task> {
    return this.write(
      this.http.patch<Task>(this.url(task), input, { headers: { 'If-Match': String(task.version) } }),
    );
  }

  complete(task: Task): Promise<Task> {
    return this.action(task, 'complete');
  }

  reopen(task: Task): Promise<Task> {
    return this.action(task, 'reopen');
  }

  duplicate(task: Task): Promise<Task> {
    return this.action(task, 'duplicate');
  }

  notRequired(task: Task, reason: string | null): Promise<Task> {
    return this.action(task, 'not-required', { reason });
  }

  cancel(task: Task, reason: string | null): Promise<Task> {
    return this.action(task, 'cancel', { reason });
  }

  reschedule(task: Task, date: string, time: string | null, reason: string | null): Promise<Task> {
    return this.action(task, 'reschedule', { date, time, reason });
  }

  delete(task: Task): Promise<void> {
    return this.write(this.http.delete<void>(this.url(task)));
  }

  private action(task: Task, name: string, body: object | null = null): Promise<Task> {
    return this.write(this.http.post<Task>(`${this.url(task)}/${name}`, body));
  }

  private url(task: Task): string {
    return `${this.base}/tasks/${task.id}`;
  }

  private write<T>(request: Observable<T>): Promise<T> {
    return firstValueFrom(request.pipe(tap(() => this.changes.notify())));
  }
}
