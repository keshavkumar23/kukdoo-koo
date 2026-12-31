import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../auth/auth.service';
import { toApiError } from '../error/api-error';
import { NotifyService } from '../notify/notify.service';
import { SKIP_AUTH_REDIRECT, SKIP_ERROR_TOAST } from './http-context';

/**
 * Central HTTP error handling: converts errors to ApiError, sends the user to /login when the session
 * has expired, and shows a snackbar for network and server errors. 4xx details are left to the caller.
 */
export const apiErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const router = inject(Router);
  const auth = inject(AuthService);
  const notify = inject(NotifyService);

  return next(req).pipe(
    catchError((err: unknown) => {
      if (!(err instanceof HttpErrorResponse)) {
        return throwError(() => err);
      }
      const apiError = toApiError(err);
      if (err.status === 401 && !req.context.get(SKIP_AUTH_REDIRECT)) {
        auth.markSignedOut();
        void router.navigate(['/login'], { queryParams: { returnUrl: router.url } });
      } else if ((err.status === 0 || err.status >= 500) && !req.context.get(SKIP_ERROR_TOAST)) {
        notify.error(apiError.detail);
      }
      return throwError(() => apiError);
    }),
  );
};
