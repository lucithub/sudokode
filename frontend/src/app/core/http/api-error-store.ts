import { Injectable, computed, signal } from '@angular/core';
import { NormalizedApiError } from './api-error.model';

@Injectable({ providedIn: 'root' })
export class ApiErrorStore {
  private readonly _lastError = signal<NormalizedApiError | null>(null);

  readonly lastError = this._lastError.asReadonly();
  readonly hasError = computed(() => this._lastError() !== null);

  record(error: NormalizedApiError): void {
    this._lastError.set(error);
  }

  clear(): void {
    this._lastError.set(null);
  }
}
