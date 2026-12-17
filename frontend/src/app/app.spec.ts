import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { App } from './app';
import { routes } from './app.routes';
import { AuthStore } from './core/auth/auth-store';
import { LocaleStore } from './core/i18n/locale-store';
import { ThemeStore } from './core/theme/theme-store';

describe('App shell, navigation & HubPage', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes)],
    }).compileComponents();
  });

  it('creates the root application shell with TopBar and Footer', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(fixture.componentInstance).toBeTruthy();
    expect(el.querySelector('header nav')).not.toBeNull();
    expect(el.querySelector('[data-testid="streak-pill"]')?.textContent).toContain('0d');
    expect(el.querySelector('[data-testid="user-pill"]')?.textContent).toContain('guest');

    const cafecitoLink = el.querySelector(
      'footer a[href="https://cafecito.app/lvcafecito"]',
    ) as HTMLAnchorElement | null;
    expect(cafecitoLink).not.toBeNull();
    expect(cafecitoLink?.rel).toContain('noopener');
  });

  it('displays authenticated username in TopBar when signed in', () => {
    const authStore = TestBed.inject(AuthStore);
    authStore.setSession('mock-jwt', {
      id: '1',
      username: 'lucas',
      displayName: 'Lucas',
    });

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const userPill = fixture.nativeElement.querySelector('[data-testid="user-pill"]');
    expect(userPill?.textContent).toContain('@lucas');
  });

  it('wires Footer EN / ES switcher to LocaleStore', () => {
    const localeStore = TestBed.inject(LocaleStore);
    const switchSpy = vi.spyOn(localeStore, 'switchLocale').mockImplementation(() => undefined);

    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const esButton = fixture.nativeElement.querySelector(
      '[data-testid="locale-es"]',
    ) as HTMLButtonElement;
    esButton.click();

    expect(switchSpy).toHaveBeenCalledWith('es');
  });

  it('renders the lazy-loaded HubPage and toggles Signals theme state', async () => {
    const harness = await RouterTestingHarness.create();
    const themeStore = TestBed.inject(ThemeStore);

    await harness.navigateByUrl('/');
    harness.detectChanges();

    const rootElement = harness.routeNativeElement;
    expect(rootElement).not.toBeNull();
    expect(rootElement?.querySelector('h1')?.textContent).toContain('sudokode');
    expect(rootElement?.textContent).toContain('81');
    expect(themeStore.theme()).toBe('carbon-amber');
    expect(document.documentElement.classList.contains('dark')).toBe(true);

    const toggleButton = rootElement?.querySelector('button');
    expect(toggleButton).not.toBeNull();
    toggleButton?.click();
    await harness.fixture.whenStable();

    expect(themeStore.theme()).toBe('atelier-ink');
    expect(document.documentElement.classList.contains('dark')).toBe(false);

    themeStore.setTheme('carbon-amber');
    await harness.fixture.whenStable();
    expect(themeStore.isDark()).toBe(true);
  });

  it('navigates to /leaderboards and /profile routes', async () => {
    const harness = await RouterTestingHarness.create();

    await harness.navigateByUrl('/leaderboards');
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('h1')?.textContent).toContain('Leaderboards');

    await harness.navigateByUrl('/profile');
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('h1')?.textContent).toContain('Profile');
  });

  it('focuses #main-content on skip link click without leaving the current route', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    const skipLink = el.querySelector('a[href="#main-content"]') as HTMLAnchorElement;
    const main = el.querySelector('#main-content') as HTMLElement;
    const focusSpy = vi.spyOn(main, 'focus');

    const clickEvent = new MouseEvent('click', { cancelable: true });
    skipLink.dispatchEvent(clickEvent);

    expect(clickEvent.defaultPrevented).toBe(true);
    expect(focusSpy).toHaveBeenCalled();
  });
});
