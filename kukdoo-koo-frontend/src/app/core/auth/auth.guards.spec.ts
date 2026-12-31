import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { authGuard, guestGuard } from './auth.guards';

describe('auth guards', () => {
  let authenticated = false;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { isAuthenticated: () => authenticated } }],
    });
  });

  const run = (guard: typeof authGuard, url = '/today') =>
    TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, { url } as RouterStateSnapshot));

  it('authGuard lets signed-in users through', () => {
    authenticated = true;
    expect(run(authGuard)).toBe(true);
  });

  it('authGuard redirects to /login with returnUrl', () => {
    authenticated = false;
    const result = run(authGuard) as UrlTree;
    expect(result.toString()).toBe('/login?returnUrl=%2Ftoday');
  });

  it('guestGuard sends signed-in users to the dashboard', () => {
    authenticated = true;
    expect((run(guestGuard) as UrlTree).toString()).toBe('/dashboard');
  });

  it('guestGuard allows anonymous users to see login', () => {
    authenticated = false;
    expect(run(guestGuard)).toBe(true);
  });
});
