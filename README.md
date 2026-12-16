# Sudokode

[![CI](https://github.com/lucithub/sudokode/actions/workflows/ci.yml/badge.svg)](https://github.com/lucithub/sudokode/actions/workflows/ci.yml)

Sudokode — A logic puzzle app built from scratch as a personal project. Play classic 9×9 Sudoku with clean UI, smart notes, and multiple difficulty levels. Designed to showcase frontend architecture, state management, and problem-solving skills.

---

## Highlights

- **Hybrid Game Modes:**
  - **Guest Demo Gate:** Play one full trial game without signing in; authenticate via OAuth2 (Google / GitHub) to unlock history, rankings, and unlimited sessions.
  - **Casual Mode (Offline-Ready PWA):** 100% client-side puzzle generation, validation, notes, and Undo/Redo backed by `IndexedDB`. Syncs completion stats when signed in.
  - **Ranked & Daily Challenge (Server-Authoritative):** Solutions never leave the server. Instant client-side structural checks paired with server-authoritative timing (`startedAt` / `finishedAt`), debounced auto-save, optimistic locking, and a global UTC midnight Daily Challenge.
- **Accessible & Responsive UX:** Mobile-first layout, Dark/Light themes, WCAG 2.1 AA compliance with full keyboard navigation, PWA support, and English/Spanish localization (`@angular/localize`).
- **Clean Architecture End-to-End:**
  - **Frontend:** Angular with native Signals, Tailwind CSS, Container-Presentational + simplified Atomic Design, functional guards/interceptors, and a framework-agnostic TypeScript puzzle engine.
  - **Backend:** Java + Spring Boot organized by feature (Screaming Architecture) using strict Hexagonal Architecture (Ports & Adapters) enforced by ArchUnit.
  - **Infrastructure:** Unified same-origin Nginx reverse proxy, multi-stage non-root Docker images, PostgreSQL + Flyway, Caffeine + Bucket4j rate limiting, and GitHub Actions CI/CD.

## Repository Layout

```text
sudokode/
├── backend/            # Spring Boot API (Hexagonal + Screaming Architecture)
├── frontend/           # Angular PWA (Signals + Tailwind CSS)
├── docs/               # Architecture, Design System & ADRs
├── docker-compose.yml  # Unified local & production-like container topology
└── .env.example        # Environment variable template
```

## Documentation

Architectural boundaries, security flows, data models, and Architecture Decision Records (ADRs) live in [`docs/`](./docs/) — see [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) and [`docs/DESIGN.md`](./docs/DESIGN.md).

## License

Released under the [MIT License](./LICENSE).
