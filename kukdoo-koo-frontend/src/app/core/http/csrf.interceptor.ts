import {
  HttpBackend,
  HttpErrorResponse,
  HttpHandlerFn,
  HttpInterceptorFn,
  HttpRequest,
  HttpResponse,
} from '@angular/common/http';
import { inject } from '@angular/core';
import { Observable, catchError, filter, map, of, switchMap, take, throwError } from 'rxjs';
import { APP_CONFIG } from '../config/app-config';

const COOKIE = 'XSRF-TOKEN';
const HEADER = 'X-XSRF-TOKEN';
const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS']);

export function readCookie(name: string): string | null {
  const match = document.cookie.split('; ').find((c) => c.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.substring(name.length + 1)) : null;
}

/**
 * Spring Security uses cookie-based CSRF and rotates the token on login. Before every state-changing
 * API call this interceptor makes sure an XSRF-TOKEN cookie exists (fetching one if needed), sends it
 * as a header, and retries once with a fresh token if the server rejects a stale one (403).
 */
export const csrfInterceptor: HttpInterceptorFn = (req, next) => {
  const { apiBaseUrl } = inject(APP_CONFIG);
  const backend = inject(HttpBackend);
  if (SAFE_METHODS.has(req.method) || !req.url.startsWith(apiBaseUrl)) {
    return next(req);
  }

  const fetchToken = (): Observable<string | null> =>
    backend.handle(new HttpRequest('GET', `${apiBaseUrl}/auth/csrf`)).pipe(
      filter((event) => event instanceof HttpResponse), // skip the initial "Sent" event
      take(1),
      map(() => readCookie(COOKIE)),
      catchError(() => of(null)),
    );

  const send = (token: string | null, handler: HttpHandlerFn) =>
    handler(token ? req.clone({ setHeaders: { [HEADER]: token } }) : req);

  const existing = readCookie(COOKIE);
  const first$ = existing ? send(existing, next) : fetchToken().pipe(switchMap((t) => send(t, next)));

  return first$.pipe(
    catchError((err: unknown) =>
      err instanceof HttpErrorResponse && err.status === 403
        ? fetchToken().pipe(switchMap((t) => send(t, next)))
        : throwError(() => err),
    ),
  );
};
