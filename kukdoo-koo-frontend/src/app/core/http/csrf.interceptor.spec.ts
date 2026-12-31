import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { csrfInterceptor } from './csrf.interceptor';

function setCookie(value: string | null): void {
  document.cookie = value === null ? 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/' : `XSRF-TOKEN=${value}; path=/`;
}

describe('csrfInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    setCookie(null);
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([csrfInterceptor])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    backend.verify();
    setCookie(null);
  });

  it('does not touch safe requests', () => {
    void firstValueFrom(http.get('/api/v1/auth/me'));
    expect(backend.expectOne('/api/v1/auth/me').request.headers.has('X-XSRF-TOKEN')).toBe(false);
  });

  it('sends the existing cookie value as a header on mutating API requests', () => {
    setCookie('abc123');
    void firstValueFrom(http.post('/api/v1/tasks', {}));
    expect(backend.expectOne('/api/v1/tasks').request.headers.get('X-XSRF-TOKEN')).toBe('abc123');
  });

  it('fetches a token first when the cookie is missing', () => {
    void firstValueFrom(http.post('/api/v1/auth/login', null));
    const csrf = backend.expectOne('/api/v1/auth/csrf');
    setCookie('fresh');
    csrf.flush(null, { status: 204, statusText: 'No Content' });
    expect(backend.expectOne('/api/v1/auth/login').request.headers.get('X-XSRF-TOKEN')).toBe('fresh');
  });

  it('retries once with a fresh token after a 403', async () => {
    setCookie('stale');
    const result = firstValueFrom(http.post<{ ok: boolean }>('/api/v1/tasks', {}));
    backend.expectOne('/api/v1/tasks').flush(null, { status: 403, statusText: 'Forbidden' });
    const csrf = backend.expectOne('/api/v1/auth/csrf');
    setCookie('rotated');
    csrf.flush(null, { status: 204, statusText: 'No Content' });
    const retry = backend.expectOne('/api/v1/tasks');
    expect(retry.request.headers.get('X-XSRF-TOKEN')).toBe('rotated');
    retry.flush({ ok: true });
    await expect(result).resolves.toEqual({ ok: true });
  });

  it('ignores non-API URLs', () => {
    void firstValueFrom(http.post('/other', {}));
    expect(backend.expectOne('/other').request.headers.has('X-XSRF-TOKEN')).toBe(false);
  });
});
