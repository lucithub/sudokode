import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { buildLocalizedPath, LocaleStore } from './locale-store';

describe('LocaleStore & buildLocalizedPath', () => {
  it('builds localized paths cleanly between EN and ES', () => {
    expect(buildLocalizedPath('/', '', 'es')).toBe('/es/');
    expect(buildLocalizedPath('/leaderboards', '', 'es')).toBe('/es/leaderboards');
    expect(buildLocalizedPath('/profile', '?tab=stats', 'es')).toBe('/es/profile?tab=stats');

    expect(buildLocalizedPath('/es/', '', 'en')).toBe('/');
    expect(buildLocalizedPath('/es', '', 'en')).toBe('/');
    expect(buildLocalizedPath('/es//evil.com', '', 'en')).toBe('/evil.com');
    expect(buildLocalizedPath('/es/leaderboards', '?page=2', 'en')).toBe('/leaderboards?page=2');
  });

  it('detects active locale from LOCALE_ID and navigates on switchLocale', () => {
    TestBed.configureTestingModule({
      providers: [{ provide: LOCALE_ID, useValue: 'en' }],
    });

    const store = TestBed.inject(LocaleStore);
    const navigateSpy = vi
      .spyOn(store as unknown as { navigate: (url: string) => void }, 'navigate')
      .mockImplementation(() => undefined);

    expect(store.currentLocale()).toBe('en');

    store.switchLocale('en');
    expect(navigateSpy).not.toHaveBeenCalled();

    store.switchLocale('es');
    expect(navigateSpy).toHaveBeenCalledWith(expect.stringMatching(/^\/es/));
  });
});
