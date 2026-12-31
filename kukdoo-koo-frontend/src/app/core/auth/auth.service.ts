import { HttpClient, HttpContext, HttpParams } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { APP_CONFIG } from '../config/app-config';
import { ApiError } from '../error/api-error';
import { SKIP_AUTH_REDIRECT, SKIP_ERROR_TOAST } from '../http/http-context';
import { UserProfile } from './auth.models';

/** Session state for the single kukdoo-koo user (session cookie + optional remember-me cookie). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly api = inject(APP_CONFIG).apiBaseUrl;

  private readonly currentUser = signal<UserProfile | null>(null);
  readonly user = this.currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this.currentUser() !== null);

  /** Restores an existing session (or remember-me login) at startup. Never throws. */
  async init(): Promise<void> {
    try {
      await this.refresh();
    } catch {
      this.currentUser.set(null);
    }
  }

  /** Loads the current user; resolves to null when not signed in. */
  async refresh(): Promise<UserProfile | null> {
    try {
      const me = await firstValueFrom(
        this.http.get<UserProfile>(`${this.api}/auth/me`, {
          context: new HttpContext().set(SKIP_AUTH_REDIRECT, true).set(SKIP_ERROR_TOAST, true),
        }),
      );
      this.currentUser.set(me);
      return me;
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        this.currentUser.set(null);
        return null;
      }
      throw err;
    }
  }

  async login(username: string, password: string, rememberMe: boolean): Promise<void> {
    const body = new HttpParams()
      .set('username', username)
      .set('password', password)
      .set('rememberMe', String(rememberMe));
    await firstValueFrom(
      this.http.post<void>(`${this.api}/auth/login`, body, {
        context: new HttpContext().set(SKIP_AUTH_REDIRECT, true).set(SKIP_ERROR_TOAST, true),
      }),
    );
    await this.refresh();
  }

  async logout(): Promise<void> {
    try {
      await firstValueFrom(
        this.http.post<void>(`${this.api}/auth/logout`, null, {
          context: new HttpContext().set(SKIP_AUTH_REDIRECT, true),
        }),
      );
    } finally {
      this.currentUser.set(null);
    }
  }

  /** Called when any API call reports an expired session. */
  markSignedOut(): void {
    this.currentUser.set(null);
  }
}
