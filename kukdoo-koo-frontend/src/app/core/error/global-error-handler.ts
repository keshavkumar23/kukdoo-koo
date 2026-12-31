import { ErrorHandler, Injectable, NgZone, inject } from '@angular/core';
import { NotifyService } from '../notify/notify.service';
import { ApiError } from './api-error';

/** Last-resort handler for uncaught errors. API errors are already surfaced by the HTTP interceptor. */
@Injectable()
export class GlobalErrorHandler implements ErrorHandler {
  private readonly notify = inject(NotifyService);
  private readonly zone = inject(NgZone);

  handleError(error: unknown): void {
    const cause = (error as { rejection?: unknown })?.rejection ?? error;
    console.error(cause);
    if (cause instanceof ApiError) {
      return;
    }
    this.zone.run(() => this.notify.error('Something went wrong. Please try again.'));
  }
}
