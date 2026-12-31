import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'kk-brand-logo',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<img src="brand/logo.svg" [width]="size()" [height]="size()" [attr.alt]="decorative() ? '' : 'kukdoo-koo'" />`,
  styles: `:host { display: inline-flex; } img { display: block; }`,
})
export class BrandLogo {
  readonly size = input(40);
  readonly decorative = input(true);
}
