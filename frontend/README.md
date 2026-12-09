# Sudokode — Frontend (`/frontend`)

Standalone Angular 21 PWA (`strict: true`, zoneless Signals, Tailwind CSS v4, `@angular/localize` EN/ES, Vitest).

## Directory Architecture

```text
src/app/
├── core/
│   ├── auth/      # In-memory JWT Signals store & functional authInterceptor
│   ├── engine/    # Pure TypeScript Sudoku domain boundary (zero Angular imports)
│   ├── http/      # Typed ApiErrorResponse contracts, ApiErrorStore & apiErrorInterceptor
│   ├── storage/   # Local storage / IndexedDB boundary keys & adapters
│   └── theme/     # Reactive ThemeStore (Carbon Amber dark & Atelier Ink light)
├── shared/
│   └── ui/        # Presentational OnPush UI primitives (signal input/output)
└── features/
    └── hub/       # Lazy-loaded feature routes (Container-Presentational split)
```

## Quality & Build Commands

```bash
# Development server (proxies /api, /oauth2, /login/oauth2 to http://localhost:8081)
npm start

# Lint TypeScript & Angular templates
npm run lint

# Format check (Prettier)
npm run format:check

# Unit tests + V8 coverage (Vitest)
npm run test:ci

# Localized production PWA build (en at /, es at /es/, Service Worker enabled)
npm run build
```
