import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { routes } from '../../../app.routes';
import { ThemeStore } from '../../../core/theme/theme-store';
import { CommandPalette } from './command-palette';
import { CommandPaletteStore } from './command-palette-store';

describe('CommandPalette', () => {
  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [CommandPalette],
      providers: [provideRouter(routes)],
    }).compileComponents();
  });

  it('opens on Ctrl+K / Cmd+K and closes on Escape', async () => {
    const fixture = TestBed.createComponent(CommandPalette);
    const paletteStore = TestBed.inject(CommandPaletteStore);
    fixture.detectChanges();

    expect(paletteStore.isOpen()).toBe(false);
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', ctrlKey: true }));
    fixture.detectChanges();
    await fixture.whenStable();

    expect(paletteStore.isOpen()).toBe(true);
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).not.toBeNull();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();

    expect(paletteStore.isOpen()).toBe(false);
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', metaKey: true }));
    fixture.detectChanges();
    expect(paletteStore.isOpen()).toBe(true);
  });

  it('navigates commands with ArrowDown / ArrowUp / Enter and toggles theme', () => {
    const fixture = TestBed.createComponent(CommandPalette);
    const paletteStore = TestBed.inject(CommandPaletteStore);
    const themeStore = TestBed.inject(ThemeStore);

    paletteStore.open();
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector(
      '[data-testid="palette-search-input"]',
    ) as HTMLInputElement;
    expect(input).not.toBeNull();

    input.value = 'Atelier';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    const options = fixture.nativeElement.querySelectorAll('[role="option"]');
    expect(options.length).toBe(1);
    expect(options[0].getAttribute('data-command-id')).toBe('pref-theme');

    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    fixture.detectChanges();

    expect(themeStore.theme()).toBe('atelier-ink');
    expect(paletteStore.isOpen()).toBe(false);
  });

  it('supports ArrowDown wrapping and opens the keyboard shortcuts cheat-sheet', () => {
    const fixture = TestBed.createComponent(CommandPalette);
    const paletteStore = TestBed.inject(CommandPaletteStore);

    paletteStore.open();
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector(
      '[data-testid="palette-search-input"]',
    ) as HTMLInputElement;

    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowUp' }));
    fixture.detectChanges();

    const activeId = input.getAttribute('aria-activedescendant');
    expect(activeId).toBe('cmd-opt-help-shortcuts');

    input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    fixture.detectChanges();

    expect(paletteStore.isOpen()).toBe(true);
    expect(paletteStore.view()).toBe('shortcuts');
    expect(
      fixture.nativeElement.querySelector('[data-testid="palette-shortcuts-list"]'),
    ).not.toBeNull();

    const backBtn = fixture.nativeElement.querySelector(
      '[data-testid="palette-back-button"]',
    ) as HTMLButtonElement;
    backBtn.click();
    fixture.detectChanges();

    expect(paletteStore.view()).toBe('commands');
  });

  it('navigates to leaderboards when selecting the leaderboards command', async () => {
    const fixture = TestBed.createComponent(CommandPalette);
    const paletteStore = TestBed.inject(CommandPaletteStore);
    const router = TestBed.inject(Router);
    const navigateSpy = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    paletteStore.open();
    fixture.detectChanges();

    const leaderboardsBtn = fixture.nativeElement.querySelector(
      '[data-command-id="nav-leaderboards"] button',
    ) as HTMLButtonElement;
    leaderboardsBtn.click();
    fixture.detectChanges();

    expect(navigateSpy).toHaveBeenCalledWith(['/leaderboards'], undefined);
    expect(paletteStore.isOpen()).toBe(false);
  });

  it('contains Tab focus within the open palette in both views', async () => {
    const fixture = TestBed.createComponent(CommandPalette);
    const paletteStore = TestBed.inject(CommandPaletteStore);

    paletteStore.open();
    fixture.detectChanges();
    await fixture.whenStable();

    const searchInput = fixture.nativeElement.querySelector(
      '[data-testid="palette-search-input"]',
    ) as HTMLInputElement;
    const tabEvent = new KeyboardEvent('keydown', { key: 'Tab', shiftKey: true, cancelable: true });
    document.dispatchEvent(tabEvent);
    fixture.detectChanges();

    expect(tabEvent.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(searchInput);

    paletteStore.showShortcuts();
    fixture.detectChanges();
    await fixture.whenStable();

    const backBtn = fixture.nativeElement.querySelector(
      '[data-testid="palette-back-button"]',
    ) as HTMLButtonElement;
    const tabShortcutsEvent = new KeyboardEvent('keydown', { key: 'Tab', cancelable: true });
    document.dispatchEvent(tabShortcutsEvent);
    fixture.detectChanges();

    expect(tabShortcutsEvent.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(backBtn);
  });
});
