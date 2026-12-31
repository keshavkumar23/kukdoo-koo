import { HttpErrorResponse } from '@angular/common/http';

/** Normalised API error built from RFC 9457 problem details (or a network failure). */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly title: string,
    readonly detail: string,
  ) {
    super(detail);
    this.name = 'ApiError';
  }

  get isNetworkError(): boolean {
    return this.status === 0;
  }
}

interface ProblemDetail {
  title?: string;
  detail?: string;
}

export function toApiError(error: HttpErrorResponse): ApiError {
  if (error.status === 0) {
    return new ApiError(0, 'Offline', "Can't reach the kukdoo-koo server. Check your connection.");
  }
  const body = (typeof error.error === 'object' && error.error !== null ? error.error : {}) as ProblemDetail;
  return new ApiError(
    error.status,
    body.title ?? error.statusText ?? 'Error',
    body.detail ?? 'Something went wrong. Please try again.',
  );
}
