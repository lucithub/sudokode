# Sudokode — Design System Specification

Authoritative visual design specification for **Sudokode**. Derived from the approved Figma visual system (`00 · Design System & Tokens`) and implemented via CSS custom properties integrated with Tailwind CSS v4 in [`frontend/src/styles.css`](../frontend/src/styles.css).

---

## 1. Design Principles

1. **Monkeytype Minimalism × Subtle Developer Craft:** Generous whitespace, restrained chromatic noise, crisp typographic hierarchy, and zero dark-pattern clutter (no ads, no energy bars, no decorative fluff).
2. **One Primary Accent per Theme:** Warm amber carries primary actions, focus states, and Ranked progression. Everything else stays neutral so the 9×9 Sudoku grid commands immediate focus.
3. **Strict Semantic Separation:** Ranked progression (amber) and daily habit/streak momentum (green) never share a color hue. Conflict/error states (red) are reserved exclusively for structural Sudoku conflicts and destructive/error feedback.
4. **Zero-Shift Typography:** `Plus Jakarta Sans` and `JetBrains Mono` are self-hosted as local WOFF2 variable fonts with preloads and metric-adjusted fallback `@font-face` rules to eliminate Cumulative Layout Shift (CLS).
5. **Keyboard-First & WCAG 2.1 AA by Construction:** Every text/surface combination across both themes meets or exceeds a **4.5:1** contrast ratio (`>= 3:1` for non-text UI components and borders), verified automatically in CI via `npm run check:contrast`.

---

## 2. Themes

Sudokode ships two first-class themes controlled by the `.dark` class on `<html>` (managed by `ThemeStore` in `frontend/src/app/core/theme/theme-store.ts`):

- **`Carbon Amber` (Dark — Default):** Deep charcoal canvas (`#16171A`), elevated slate surfaces (`#1E2025` / `#262930`), warm amber accent (`#E2B714`). Activated by default (`<html class="dark">`).
- **`Atelier Ink` (Light — Warm Paper):** High-contrast warm paper canvas (`#F6F5F1`), crisp white cards (`#FFFFFF`), warm stone elevated wells (`#ECEAE3`), ochre amber accent (`#B87D00` for fills/borders; `#7D5300` for AA-compliant text).

> **Why separate fill and text semantic tokens in Light mode?**
> On warm paper (`#F6F5F1`) and stone (`#ECEAE3`), Figma's accent fill (`#B87D00`, `3.22:1` on canvas / `2.92:1` on elevated), conflict fill (`#D63B3B`, `4.23:1`), and streak fill (`#1F883D`, `4.14:1`) pass WCAG 2.1 AA for non-text fills on canvas/surface (`>= 3:1`) but fall below `4.5:1` for normal body text. Dedicated `*-text` tokens (`#7D5300`, `#C42B2B`, `#187932`) preserve the exact Figma fills while guaranteeing `>= 4.5:1` contrast for all text; `--sk-focus-ring` (`#A67000` in Light, `>= 3.53:1`) and `--sk-border-strong` (`#6E778A` in Dark, `>= 3.04:1`) are tuned independently so focus rings and 3×3 structural borders pass `>= 3:1` across every surface including `bg-elevated` and `bg-selected`.

---

## 3. Color Token Reference

Raw CSS variables use the `--sk-*` namespace under `:root` (`Atelier Ink`) and `.dark` (`Carbon Amber`), mapped into Tailwind v4 via `@theme`.

### 3.1 Surfaces & Borders

| CSS Variable | Tailwind Token | Carbon Amber (Dark) | Atelier Ink (Light) | Usage |
| :--- | :--- | :---: | :---: | :--- |
| `--sk-bg-canvas` | `bg-bg-canvas` | `#16171A` | `#F6F5F1` | Page viewport background |
| `--sk-bg-surface` | `bg-bg-surface` | `#1E2025` | `#FFFFFF` | Cards, board container, modals, command palette |
| `--sk-bg-elevated` | `bg-bg-elevated` | `#262930` | `#ECEAE3` | Hover wells, Sudoku peer highlights, digit keycaps, empty heatmap cells |
| `--sk-bg-selected` | `bg-bg-selected` | `#332D1E` | `#FBF0C9` | Active Sudoku cell and active selection tint |
| `--sk-border-subtle` | `border-border-subtle` | `#2C3038` | `#DFDDD4` | Card outlines, section dividers, 1×1 inner grid lines |
| `--sk-border-strong` | `border-border-strong` | `#6E778A` | `#2B2E36` | 3×3 Sudoku box boundaries, high-emphasis dividers |

### 3.2 Foreground / Text

| CSS Variable | Tailwind Token | Carbon Amber (Dark) | Atelier Ink (Light) | Usage |
| :--- | :--- | :---: | :---: | :--- |
| `--sk-text-primary` | `text-text-primary` | `#EDEFF2` | `#181A1F` | Headings, primary copy, immutable given board digits |
| `--sk-text-muted` | `text-text-muted` | `#9AA1AE` | `#575C66` | Secondary descriptions, metadata, candidate notes, subtle labels |
| `--sk-text-on-accent` | `text-text-on-accent` | `#16171A` | `#181A1F` | Text and icons placed directly on `--sk-accent-amber` fills |

### 3.3 Semantic Accents & Strict Domain Separation

| Domain | CSS Variable | Tailwind Token | Carbon Amber (Dark) | Atelier Ink (Light) | Usage |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **Ranked & Focus** | `--sk-accent-amber` | `accent-amber` | `#E2B714` | `#B87D00` | Primary CTA fills, active borders, Ranked division bar fills, icons (non-text) |
| **Ranked & Focus** | `--sk-accent-amber-text` | `accent-amber-text` | `#E2B714` | `#7D5300` | AA-safe text: player digits, RP counters, active nav links, highlighted labels |
| **Focus Ring** | `--sk-focus-ring` | `focus-ring` | `#E2B714` | `#A67000` | Keyboard `:focus-visible` outlines (`2px solid`, `2px` offset) |
| **Streaks & Habit** | `--sk-streak-green` | `streak-green` | `#3FB950` | `#1F883D` | Streak status dot, habit icons, non-text badges |
| **Streaks & Habit** | `--sk-streak-green-text` | `streak-green-text` | `#3FB950` | `#187932` | AA-safe streak counts (`19d streak`) and habit copy |
| **Success** | `--sk-success` | `success` | `#3FB950` | `#187932` | Clean-solve confirmation and verified status text |
| **Conflict / Error** | `--sk-danger` | `danger` | `#F06A6A` | `#D63B3B` | Structural conflict cell borders and error indicators (non-text) |
| **Conflict / Error** | `--sk-danger-text` | `danger-text` | `#F06A6A` | `#C42B2B` | AA-safe conflicting digits, validation errors, destructive action labels |

**Semantic Separation Rules (Non-Negotiable):**
- **Green is ONLY for Streaks, Contribution Heatmap, and Verified Success.** Never use green for Ranked divisions, primary CTAs, or active cell focus.
- **Amber is ONLY for Ranked Progression, Selection/Focus, and Primary CTAs.** Never use amber for habit streaks or heatmap cells.
- **Red is ONLY for Structural Sudoku Conflicts and Errors.**

### 3.4 Contribution Heatmap Scale (52-Week Activity Grid)

GitHub-inspired 5-step green intensity scale strictly bound to daily puzzle counts:

| Level | CSS Variable | Tailwind Token | Carbon Amber (Dark) | Atelier Ink (Light) | Daily Puzzles |
| :---: | :--- | :--- | :---: | :---: | :--- |
| `0` | `--sk-heatmap-0` | `bg-heatmap-0` | `#262930` | `#ECEAE3` | `0` |
| `1` | `--sk-heatmap-1` | `bg-heatmap-1` | `#0E4429` | `#9BE9A8` | `1` |
| `2` | `--sk-heatmap-2` | `bg-heatmap-2` | `#006D32` | `#40C463` | `2–3` |
| `3` | `--sk-heatmap-3` | `bg-heatmap-3` | `#26A641` | `#30A14E` | `4–6` |
| `4` | `--sk-heatmap-4` | `bg-heatmap-4` | `#39D353` | `#216E39` | `7+` |

---

## 4. Typography

### 4.1 Font Families & Strict Domain Split

| Family | Tailwind Class | Weights | Strictly Used For |
| :--- | :--- | :--- | :--- |
| **`Plus Jakarta Sans`** | `font-sans` | `400–800` (Variable) | Navigation, headings, mode descriptions, settings, modals, logical hint prose |
| **`JetBrains Mono`** | `font-mono` | `400–700` (Variable) | 1–9 grid digits, 3×3 candidate notes, live clocks/timers, RP values, percentages, leaderboard times, keyboard shortcuts (`Ctrl+K`) |

Never mix these roles: prose must never render in `JetBrains Mono`, and numeric gameplay metrics/board digits must always render in `JetBrains Mono` with `font-variant-numeric: tabular-nums` so ticking clocks and RP counters never jitter horizontally.

### 4.2 Self-Hosting & Zero Layout Shift

- Font files are self-hosted in `frontend/public/fonts/` (`plus-jakarta-sans-latin.woff2`, `plus-jakarta-sans-latin-ext.woff2`, `jetbrains-mono-latin.woff2`, `jetbrains-mono-latin-ext.woff2`) with no external Google Fonts requests.
- `frontend/src/index.html` preloads the two primary `latin` variable WOFF2 files (`<link rel="preload" as="font" type="font/woff2" crossorigin>`).
- `frontend/src/styles.css` defines metric-adjusted fallback `@font-face` rules (`Plus Jakarta Sans Fallback` and `JetBrains Mono Fallback` using `size-adjust`, `ascent-override`, `descent-override`, and `line-gap-override`) paired with `font-display: swap`.
- Angular Service Worker (`frontend/ngsw-config.json`) prefetches `/fonts/**` for instant offline PWA rendering.

### 4.3 Type Scale

| Role | Size / Line-Height | Weight | Tracking | Font |
| :--- | :--- | :---: | :---: | :--- |
| Page Title | `1.75rem` (`28px`) / `1.25` | `700` | `-0.02em` | `font-sans` |
| Card Heading | `1.25rem` (`20px`) / `1.3` | `600` | `-0.015em` | `font-sans` |
| Section Label | `0.875rem` (`14px`) / `1.4` | `600` | `0` | `font-sans` |
| Body Prose | `0.875rem` (`14px`) / `1.55` | `400` | `0` | `font-sans` |
| Micro / Caption | `0.75rem` (`12px`) / `1.4` | `500` | `0.01em` | `font-sans` |
| Board Digit (Desktop) | `1.625rem` (`26px`) / `1` | `600` | `0` | `font-mono tabular-nums` |
| Candidate Note | `0.6875rem` (`11px`) / `1` | `500` | `0` | `font-mono tabular-nums` |
| Metric / Timer / RP | `0.9375rem` (`15px`) / `1.2` | `600` | `0` | `font-mono tabular-nums` |
| Shortcut Keycap | `0.75rem` (`12px`) / `1` | `500` | `0.02em` | `font-mono` |

---

## 5. Spacing, Radii, Elevation & Focus

### 5.1 Spacing System (`4px` Base Unit)

Tailwind's default `0.25rem` (`4px`) spacing base (`--spacing: 0.25rem`) governs all layout rhythm:

- **Micro (`4px`–`8px` / `gap-1`–`gap-2`):** Keycap padding, icon-to-label gap, heatmap cell spacing (`3px`–`4px`).
- **Component (`12px`–`16px` / `p-3`–`p-4`):** Compact cards, banners, pill badges, form controls.
- **Module (`24px`–`32px` / `p-6`–`p-8`):** Primary hub bento cards, modal bodies, page section separation.
- **Stage Max Width:** `1160px` (`max-w-[72.5rem]`) centered desktop container matching Figma's `1440px` frame (`140px` outer margins).

### 5.2 Border Radii

| Token | Value | Usage |
| :--- | :---: | :--- |
| `--radius-xs` (`rounded-xs`) | `0.1875rem` (`3px`) | Heatmap squares |
| `--radius-sm` (`rounded-sm`) | `0.375rem` (`6px`) | Keycaps, inline badges, compact pills |
| `--radius-md` (`rounded-md`) | `0.5rem` (`8px`) | Buttons, inputs, weekly day tiles |
| `--radius-lg` (`rounded-lg`) | `0.75rem` (`12px`) | Banners, secondary cards, command palette |
| `--radius-xl` (`rounded-xl`) | `1rem` (`16px`) | Primary hub bento modules, board frame |

### 5.3 Elevation & Shadows

Sudokode relies primarily on **tonal surface layering** (`bg-canvas` → `bg-surface` → `bg-elevated`) and `1px` crisp borders (`border-border-subtle`) rather than heavy drop shadows:

| Token | Carbon Amber (Dark) | Atelier Ink (Light) | Usage |
| :--- | :--- | :--- | :--- |
| `--sk-shadow-card` (`shadow-card`) | `0 1px 2px 0 rgb(0 0 0 / 0.35)` | `0 1px 2px 0 rgb(24 26 31 / 0.06)` | Resting cards & board frame |
| `--sk-shadow-overlay` (`shadow-overlay`) | `0 16px 40px -8px rgb(0 0 0 / 0.65)` | `0 16px 40px -8px rgb(24 26 31 / 0.14)` | Modals, `Ctrl+K` command palette, tooltips |

### 5.4 Focus Ring Standard

All keyboard-focusable elements must show a high-visibility `:focus-visible` indicator without removing browser focus semantics:

```css
focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring
```

For `Ctrl+K` command palette and gameplay interactions, transitions stay instant or subtle (`<= 120ms` color-only transitions) and always respect `@media (prefers-reduced-motion: reduce)`.

---

## 6. WCAG 2.1 AA Contrast Matrix

Every foreground/surface text pair below is verified programmatically via `npm run check:contrast` (`frontend/scripts/check-contrast.mjs`). Minimum threshold: **4.50:1** (WCAG 2.1 AA normal text).

### 6.1 Carbon Amber (Dark Theme)

| Foreground Token | Hex | vs `bg-canvas` (`#16171A`) | vs `bg-surface` (`#1E2025`) | vs `bg-elevated` (`#262930`) | vs `bg-selected` (`#332D1E`) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `--sk-text-primary` | `#EDEFF2` | **15.56:1** (AAA) | **14.15:1** (AAA) | **12.64:1** (AAA) | **11.88:1** (AAA) |
| `--sk-text-muted` | `#9AA1AE` | **6.90:1** (AA) | **6.27:1** (AA) | **5.60:1** (AA) | **5.27:1** (AA) |
| `--sk-accent-amber-text` | `#E2B714` | **9.40:1** (AAA) | **8.55:1** (AAA) | **7.64:1** (AAA) | **7.18:1** (AAA) |
| `--sk-streak-green-text` / `--sk-success` | `#3FB950` | **7.06:1** (AAA) | **6.42:1** (AA) | **5.73:1** (AA) | **5.39:1** (AA) |
| `--sk-danger-text` | `#F06A6A` | **5.95:1** (AA) | **5.41:1** (AA) | **4.84:1** (AA) | **4.54:1** (AA) |
| `--sk-text-on-accent` vs `--sk-accent-amber` | `#16171A` / `#E2B714` | **9.40:1** (AAA) | — | — | — |

### 6.2 Atelier Ink (Light Theme)

| Foreground Token | Hex | vs `bg-canvas` (`#F6F5F1`) | vs `bg-surface` (`#FFFFFF`) | vs `bg-elevated` (`#ECEAE3`) | vs `bg-selected` (`#FBF0C9`) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `--sk-text-primary` | `#181A1F` | **15.96:1** (AAA) | **17.41:1** (AAA) | **14.46:1** (AAA) | **15.26:1** (AAA) |
| `--sk-text-muted` | `#575C66` | **6.15:1** (AA) | **6.71:1** (AA) | **5.58:1** (AA) | **5.89:1** (AA) |
| `--sk-accent-amber-text` | `#7D5300` | **6.19:1** (AA) | **6.75:1** (AA) | **5.61:1** (AA) | **5.92:1** (AA) |
| `--sk-streak-green-text` / `--sk-success` | `#187932` | **5.04:1** (AA) | **5.50:1** (AA) | **4.57:1** (AA) | **4.82:1** (AA) |
| `--sk-danger-text` | `#C42B2B` | **5.16:1** (AA) | **5.63:1** (AA) | **4.68:1** (AA) | **4.94:1** (AA) |
| `--sk-text-on-accent` vs `--sk-accent-amber` | `#181A1F` / `#B87D00` | **4.95:1** (AA) | — | — | — |

---

## 7. Tailwind v4 Usage Examples

Always consume semantic utility classes — never hardcode raw hex values in templates or components.

```html
<!-- Primary surface card -->
<section class="rounded-xl border border-border-subtle bg-bg-surface p-6 shadow-card">
  <h2 class="text-lg font-semibold text-text-primary">Daily Challenge</h2>
  <p class="mt-1 text-sm text-text-muted">One official attempt. Resets at 00:00 UTC.</p>

  <!-- Primary CTA button (amber fill + guaranteed AA dark ink text) -->
  <button
    type="button"
    class="mt-4 rounded-md bg-accent-amber px-4 py-2 text-sm font-semibold text-text-on-accent focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-focus-ring"
  >
    Start puzzle
  </button>
</section>

<!-- Ranked metric (amber text + JetBrains Mono tabular digits) -->
<span class="font-mono text-sm font-semibold tabular-nums text-accent-amber-text">1,840 RP</span>

<!-- Streak badge (strictly green, never amber) -->
<span class="inline-flex items-center gap-2 rounded-sm border border-border-subtle bg-bg-surface px-2.5 py-1 font-mono text-xs text-streak-green-text">
  <span class="size-2 rounded-full bg-streak-green" aria-hidden="true"></span>
  19d streak
</span>
```
