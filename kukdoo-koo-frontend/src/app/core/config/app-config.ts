import { InjectionToken } from '@angular/core';

/** Centralised, app-wide configuration. Override in tests or bootstrap via the APP_CONFIG token. */
export interface AppConfig {
  readonly appName: string;
  readonly tagline: string;
  readonly apiBaseUrl: string;
}

export const DEFAULT_APP_CONFIG: AppConfig = {
  appName: 'kukdoo-koo',
  tagline: 'Your personal productivity companion. Never miss a thing!',
  apiBaseUrl: '/api/v1',
};

export const APP_CONFIG = new InjectionToken<AppConfig>('APP_CONFIG', {
  providedIn: 'root',
  factory: () => DEFAULT_APP_CONFIG,
});
