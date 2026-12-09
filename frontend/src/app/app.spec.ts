import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { App } from './app';
import { routes } from './app.routes';
import { ThemeStore } from './core/theme/theme-store';

describe('App & HubPage walking skeleton', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter(routes)],
    }).compileComponents();
  });

  it('creates the root application shell', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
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
});
