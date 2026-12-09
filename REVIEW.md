# Sudokode Code Review Guidelines

Reviewers (human and automated) should verify every PR against these repository invariants:

## Architecture & Boundaries
- Follow [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) and [`docs/adr/`](./docs/adr/).
- **Backend (`backend/`):** Screaming + Hexagonal Architecture (ADR-0002):
  - `..domain..` must remain pure Java (`java.*` only) — no Spring, JPA, Jackson, Servlet, or `shared` dependencies.
  - Web adapters (`..adapter.in.web..`) must go through `..application..` ports and never call `..adapter.out..` directly.
  - Never expose JPA entities directly in REST controllers; use DTOs and MapStruct.
- **Frontend (`frontend/`):** Container-Presentational + Signals + Pure TS Engine:
  - Keep `core/engine` 100% framework-free TypeScript (zero `@angular/*` imports).
  - Enforce `ChangeDetectionStrategy.OnPush`, native `input()` / `output()` signals, and zero explicit `any`.
  - Keep JWT access tokens strictly in memory (`AuthStore` Signals) — never persist tokens in `localStorage` or `sessionStorage`.
- **Error Handling:** All HTTP/domain/MVC errors must flow through `GlobalExceptionHandler` and return the `ApiErrorResponse` envelope (`timestamp`, `status`, `errorCode`, `message`, `path`, `requestId`, `fieldErrors`). Avoid letting MVC 4xx exceptions fall into a catch-all `500` handler.

## Security & Configuration
- Never commit secrets or default production credentials (`application-prod.yml` must require env vars).
- Keep `spring.jpa.open-in-view: false`, `spring.jpa.hibernate.ddl-auto: validate`, and `spring.flyway.baseline-on-migrate: false`.
- Sanitize inbound correlation headers (`X-Request-Id`) against log injection.

## Quality & Tooling
- Linux executable scripts (`backend/mvnw`) must keep `100755` permissions in Git.
- Backend PRs must pass `./mvnw spotless:check verify` (Spotless, JUnit 5, ArchUnit, Testcontainers PostgreSQL, JaCoCo domain coverage gate).
