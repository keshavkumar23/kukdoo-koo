import { HttpClient, HttpContext, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { ApiError } from '../error/api-error';
import { NotifyService } from '../notify/notify.service';
import { apiErrorInterceptor } from './api-error.interceptor';
import { SKIP_AUTH_REDIRECT } from './http-context';

describe('apiErrorInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  const auth = { markSignedOut: vi.fn() };
  const notify = { error: vi.fn() };
  const router = { url: '/today', navigate: vi.fn().mockResolvedValue(true) };

  beforeEach(() => {
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
        { provide: NotifyService, useValue: notify },
        { provide: Router, useValue: router },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  it('converts problem details into ApiError', async () => {
    const result = firstValueFrom(http.get('/api/v1/tasks/x'));
    backend.expectOne('/api/v1/tasks/x').flush(
      { title: 'Not found', detail: 'Task not found', status: 404 },
      { status: 404, statusText: 'Not Found' },
    );
    const err = await result.catch((e: unknown) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect(err).toMatchObject({ status: 404, title: 'Not found', detail: 'Task not found' });
    expect(notify.error).not.toHaveBeenCalled();
  });

  it('signs out and redirects to login on 401, keeping the current URL', async () => {
    const result = firstValueFrom(http.get('/api/v1/tasks'));
    backend.expectOne('/api/v1/tasks').flush(null, { status: 401, statusText: 'Unauthorized' });
    await result.catch(() => undefined);
    expect(auth.markSignedOut).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/today' } });
  });

  it('does not redirect when the caller expects a 401', async () => {
    const result = firstValueFrom(
      http.get('/api/v1/auth/me', { context: new HttpContext().set(SKIP_AUTH_REDIRECT, true) }),
    );
    backend.expectOne('/api/v1/auth/me').flush(null, { status: 401, statusText: 'Unauthorized' });
    await result.catch(() => undefined);
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('shows a message for server and network errors', async () => {
    const result = firstValueFrom(http.get('/api/v1/dashboard'));
    backend.expectOne('/api/v1/dashboard').error(new ProgressEvent('error'), { status: 0 });
    const err = await result.catch((e: unknown) => e);
    expect((err as ApiError).isNetworkError).toBe(true);
    expect(notify.error).toHaveBeenCalledWith(expect.stringContaining("Can't reach"));
  });
});
