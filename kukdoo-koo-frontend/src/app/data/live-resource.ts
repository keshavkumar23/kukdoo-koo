import { Signal, computed, effect, inject, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Observable } from 'rxjs';
import { ApiError } from '../core/error/api-error';
import { DataChanges } from './changes';

export interface LiveResource<T> {
  /** Latest loaded data. Keeps the previous value while reloading, so lists don't flicker. */
  readonly value: Signal<T | undefined>;
  readonly loading: Signal<boolean>;
  readonly error: Signal<string | null>;
  reload(): void;
}

/** Loads data for the given parameters and reloads it after any write. Call in an injection context. */
export function liveResource<T, P>(params: () => P, load: (params: P) => Observable<T>): LiveResource<T> {
  const revision = inject(DataChanges).revision;
  const resource = rxResource({ params, stream: ({ params: p }) => load(p as P) });
  let seen = revision();
  effect(() => {
    const current = revision();
    if (current !== seen) {
      seen = current;
      resource.reload();
    }
  });
  return {
    value: linkedSignal<T | undefined, T | undefined>({
      source: () => (resource.hasValue() ? (resource.value() as T) : undefined),
      computation: (next, previous) => next ?? previous?.value,
    }).asReadonly(),
    loading: resource.isLoading,
    error: computed(() => {
      const err = resource.error() as (Error & { cause?: unknown }) | undefined;
      if (!err) return null;
      const cause = err instanceof ApiError ? err : err.cause;
      return cause instanceof ApiError ? cause.detail : 'Something went wrong. Please try again.';
    }),
    reload: () => void resource.reload(),
  };
}
