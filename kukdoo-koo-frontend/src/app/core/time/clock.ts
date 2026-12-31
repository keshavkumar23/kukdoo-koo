import { Injectable } from '@angular/core';

/** Injectable source of "now" so time-dependent UI can be tested with a fixed date. */
@Injectable({ providedIn: 'root' })
export class Clock {
  now(): Date {
    return new Date();
  }
}
