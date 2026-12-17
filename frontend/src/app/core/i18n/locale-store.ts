import { DOCUMENT } from '@angular/common';
import { Injectable, LOCALE_ID, computed, inject } from '@angular/core';

export type SudokodeLocale = 'en' | 'es';

/**
 * Resolves the target URL when switching between localized builds (`/` for `en`, `/es/` for `es`).
 */
export function buildLocalizedPath(
  pathname: string,
  search: string,
  target: SudokodeLocale,
): string {
  const normalizedPath = `/${pathname.replace(/^\/+/, '')}`;
  const withoutEsPrefix =
    normalizedPath === '/es'
      ? '/'
      : normalizedPath.startsWith('/es/')
        ? `/${normalizedPath.slice(4).replace(/^\/+/, '')}`
        : normalizedPath;

  const targetPath =
    target === 'es'
      ? withoutEsPrefix === '/'
        ? '/es/'
        : `/es${withoutEsPrefix}`
      : withoutEsPrefix;

  return `${targetPath}${search}`;
}

/**
 * Locale helper for switching between the EN (root `/`) and ES (`/es/`) Angular localized bundles.
 */
@Injectable({ providedIn: 'root' })
export class LocaleStore {
  private readonly document = inject(DOCUMENT);
  private readonly localeId = inject(LOCALE_ID);

  readonly currentLocale = computed<SudokodeLocale>(() =>
    this.localeId.toLowerCase().startsWith('es') ? 'es' : 'en',
  );

  switchLocale(target: SudokodeLocale): void {
    if (target === this.currentLocale()) {
      return;
    }

    const win = this.document.defaultView;
    if (!win) {
      return;
    }

    const nextUrl = buildLocalizedPath(win.location.pathname, win.location.search, target);
    const resolved = new URL(nextUrl, win.location.origin);
    if (resolved.origin !== win.location.origin) {
      return;
    }

    this.navigate(`${resolved.pathname}${resolved.search}`);
  }

  toggleLocale(): void {
    this.switchLocale(this.currentLocale() === 'en' ? 'es' : 'en');
  }

  protected navigate(url: string): void {
    this.document.defaultView?.location.assign(url);
  }
}
