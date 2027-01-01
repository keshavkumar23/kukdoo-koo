import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, firstValueFrom, tap } from 'rxjs';
import { APP_CONFIG } from '../core/config/app-config';
import { DataChanges } from './changes';
import { Category } from './models';

export type CategoryInput = Pick<Category, 'name' | 'color'>;

@Injectable({ providedIn: 'root' })
export class CategoryApi {
  private readonly http = inject(HttpClient);
  private readonly changes = inject(DataChanges);
  private readonly url = `${inject(APP_CONFIG).apiBaseUrl}/categories`;

  list(): Observable<Category[]> {
    return this.http.get<Category[]>(this.url);
  }

  create(input: CategoryInput): Promise<Category> {
    return this.write(this.http.post<Category>(this.url, input));
  }

  update(id: string, input: CategoryInput): Promise<Category> {
    return this.write(this.http.patch<Category>(`${this.url}/${id}`, input));
  }

  delete(id: string): Promise<void> {
    return this.write(this.http.delete<void>(`${this.url}/${id}`));
  }

  private write<T>(request: Observable<T>): Promise<T> {
    return firstValueFrom(request.pipe(tap(() => this.changes.notify())));
  }
}
