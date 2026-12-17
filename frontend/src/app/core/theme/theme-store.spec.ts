import { TestBed } from '@angular/core/testing';
import { THEME_PREFERENCE_KEY } from '../storage/storage-keys.model';
import { ThemeStore } from './theme-store';

describe('ThemeStore', () => {
  beforeEach(() => {
    localStorage.clear();
    document.documentElement.classList.remove('dark');
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('defaults to carbon-amber and persists changes to localStorage', () => {
    const store = TestBed.inject(ThemeStore);
    TestBed.flushEffects();

    expect(store.theme()).toBe('carbon-amber');
    expect(store.isDark()).toBe(true);
    expect(document.documentElement.classList.contains('dark')).toBe(true);
    expect(localStorage.getItem(THEME_PREFERENCE_KEY)).toBe('carbon-amber');

    store.toggleTheme();
    TestBed.flushEffects();

    expect(store.theme()).toBe('atelier-ink');
    expect(store.isDark()).toBe(false);
    expect(document.documentElement.classList.contains('dark')).toBe(false);
    expect(localStorage.getItem(THEME_PREFERENCE_KEY)).toBe('atelier-ink');
  });

  it('restores saved theme preference from localStorage on initialization', () => {
    localStorage.setItem(THEME_PREFERENCE_KEY, 'atelier-ink');

    const store = TestBed.inject(ThemeStore);
    TestBed.flushEffects();

    expect(store.theme()).toBe('atelier-ink');
    expect(store.isDark()).toBe(false);
    expect(document.documentElement.classList.contains('dark')).toBe(false);
  });
});
