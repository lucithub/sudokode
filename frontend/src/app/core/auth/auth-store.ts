import { Injectable, computed, signal } from '@angular/core';

export interface AuthenticatedUser {
  readonly id: string;
  readonly username: string;
  readonly displayName: string;
}

/**
 * In-memory authentication store (ADR-0004).
 * Access tokens live exclusively in Signals memory and are never persisted to Web Storage.
 * Silent refresh rotation arrives in M6.2.
 */
@Injectable({ providedIn: 'root' })
export class AuthStore {
  private readonly _accessToken = signal<string | null>(null);
  private readonly _currentUser = signal<AuthenticatedUser | null>(null);

  readonly accessToken = this._accessToken.asReadonly();
  readonly currentUser = this._currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this._accessToken() !== null);

  setSession(accessToken: string, user: AuthenticatedUser): void {
    const trimmedToken = accessToken.trim();
    if (!trimmedToken) {
      this.clearSession();
      return;
    }
    this._accessToken.set(trimmedToken);
    this._currentUser.set(user);
  }

  clearSession(): void {
    this._accessToken.set(null);
    this._currentUser.set(null);
  }
}
