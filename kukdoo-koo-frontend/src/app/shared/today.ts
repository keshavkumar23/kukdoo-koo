import { Injectable, inject } from '@angular/core';
import { AuthService } from '../core/auth/auth.service';
import { Clock } from '../core/time/clock';
import { dateIn } from './schedule';

/** Today's date in the user's configured timezone, which can differ from the browser's. */
@Injectable({ providedIn: 'root' })
export class Today {
  private readonly clock = inject(Clock);
  private readonly user = inject(AuthService).user;

  date(): string {
    const timezone = this.user()?.timezone ?? Intl.DateTimeFormat().resolvedOptions().timeZone;
    return dateIn(timezone, this.clock.now());
  }
}
