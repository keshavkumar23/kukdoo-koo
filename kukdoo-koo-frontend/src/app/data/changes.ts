import { Injectable, signal } from '@angular/core';

/** Bumped after every successful write, so open lists know to reload. */
@Injectable({ providedIn: 'root' })
export class DataChanges {
  private readonly counter = signal(0);
  readonly revision = this.counter.asReadonly();

  notify(): void {
    this.counter.update((n) => n + 1);
  }
}
