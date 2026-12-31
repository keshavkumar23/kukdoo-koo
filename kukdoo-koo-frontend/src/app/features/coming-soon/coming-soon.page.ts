import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** Placeholder for screens delivered in later phases. Inputs come from route data. */
@Component({
  selector: 'kk-coming-soon-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule],
  template: `
    <h1>{{ label() }}</h1>
    <div class="box">
      <mat-icon aria-hidden="true">{{ icon() }}</mat-icon>
      <p>This screen arrives in Phase {{ phase() }}.</p>
    </div>
  `,
  styles: `
    h1 { margin: 0 0 24px; font-size: 1.6rem; font-weight: 700; letter-spacing: -0.02em; }
    .box { padding: 40px 24px; text-align: center; border-radius: var(--kk-radius);
      border: 1px dashed var(--mat-sys-outline-variant); color: var(--mat-sys-on-surface-variant); }
    mat-icon { font-size: 40px; width: 40px; height: 40px; color: var(--kk-sunrise); }
  `,
})
export class ComingSoonPage {
  readonly label = input('');
  readonly icon = input('hourglass_empty');
  readonly phase = input(0);
}
