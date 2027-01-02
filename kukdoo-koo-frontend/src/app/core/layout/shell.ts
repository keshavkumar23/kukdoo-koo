import { BreakpointObserver } from '@angular/cdk/layout';
import { ChangeDetectionStrategy, Component, computed, inject, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenav, MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { BrandLogo } from '../../shared/brand/brand-logo';
import { TaskActions } from '../../shared/task-actions';
import { AuthService } from '../auth/auth.service';
import { APP_CONFIG } from '../config/app-config';
import { NAV_ITEMS } from './nav-items';

@Component({
  selector: 'kk-shell',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterOutlet, RouterLink, RouterLinkActive, MatSidenavModule, MatToolbarModule,
    MatListModule, MatIconModule, MatButtonModule, MatMenuModule, BrandLogo,
  ],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly appName = inject(APP_CONFIG).appName;
  protected readonly actions = inject(TaskActions);
  protected readonly navItems = NAV_ITEMS;
  protected readonly user = this.auth.user;
  protected readonly isHandset = toSignal(
    inject(BreakpointObserver).observe('(max-width: 959.98px)').pipe(map((r) => r.matches)),
    { initialValue: false },
  );
  protected readonly initial = computed(() => this.user()?.displayName.charAt(0).toUpperCase() ?? '?');
  protected readonly sidenav = viewChild.required(MatSidenav);

  protected onNavigate(): void {
    if (this.isHandset()) {
      void this.sidenav().close();
    }
  }

  protected async logout(): Promise<void> {
    await this.auth.logout();
    await this.router.navigate(['/login']);
  }
}
