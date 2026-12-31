import { HttpContextToken } from '@angular/common/http';

/** Set to true on requests whose 401 is expected (e.g. probing the session) to skip the login redirect. */
export const SKIP_AUTH_REDIRECT = new HttpContextToken<boolean>(() => false);

/** Set to true when the caller shows its own error message (skips the global snackbar). */
export const SKIP_ERROR_TOAST = new HttpContextToken<boolean>(() => false);
