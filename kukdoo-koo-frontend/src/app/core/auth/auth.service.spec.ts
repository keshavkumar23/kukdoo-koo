import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { NotifyService } from '../notify/notify.service';
import { apiErrorInterceptor } from '../http/api-error.interceptor';
import { AuthService } from './auth.service';

const me = { username: 'me', displayName: 'Friend', timezone: 'Asia/Kolkata' };

describe('AuthService', () => {
  let service: AuthService;
  let backend: HttpTestingController;
  const router = { url: '/', navigate: vi.fn() };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: router },
        { provide: NotifyService, useValue: { error: vi.fn(), info: vi.fn() } },
      ],
    });
    service = TestBed.inject(AuthService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('restores an existing session on init', async () => {
    const init = service.init();
    backend.expectOne('/api/v1/auth/me').flush(me);
    await init;
    expect(service.isAuthenticated()).toBe(true);
    expect(service.user()).toEqual(me);
  });

  it('stays signed out on init when there is no session, without redirecting', async () => {
    const init = service.init();
    backend.expectOne('/api/v1/auth/me').flush(null, { status: 401, statusText: 'Unauthorized' });
    await init;
    expect(service.isAuthenticated()).toBe(false);
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('stays signed out on init when the backend is unreachable', async () => {
    const init = service.init();
    backend.expectOne('/api/v1/auth/me').error(new ProgressEvent('error'), { status: 0 });
    await expect(init).resolves.toBeUndefined();
    expect(service.isAuthenticated()).toBe(false);
  });

  it('logs in with a form-encoded body, then loads the profile', async () => {
    const login = service.login('me', 'p@ss word', true);
    const req = backend.expectOne('/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.toString()).toBe('username=me&password=p@ss%20word&rememberMe=true');
    req.flush(null, { status: 204, statusText: 'No Content' });
    await Promise.resolve();
    backend.expectOne('/api/v1/auth/me').flush(me);
    await login;
    expect(service.user()).toEqual(me);
  });

  it('clears the user on logout even if the request fails', async () => {
    const init = service.init();
    backend.expectOne('/api/v1/auth/me').flush(me);
    await init;
    const logout = service.logout();
    backend.expectOne('/api/v1/auth/logout').flush(null, { status: 500, statusText: 'Error' });
    await logout.catch(() => undefined);
    expect(service.isAuthenticated()).toBe(false);
  });
});
