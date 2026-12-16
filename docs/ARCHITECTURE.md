# Sudokode — System Architecture

This document defines the end-to-end technical architecture, module boundaries, data contracts, security flows, and operational invariants of **Sudokode**.

---

## 1. Architectural Drivers & Principles

1. **Strict Separation of Domain & Infrastructure:** Core Sudoku rules, technique-based difficulty grading, and Ranked progression math live in framework-free domain modules—pure Java on the backend and pure TypeScript on the client.
2. **Mode-Appropriate Authority:** Casual mode runs 100% client-side and offline (`IndexedDB`), whereas Ranked and Daily Challenge modes are strictly **server-authoritative** (puzzle solutions never leave the backend, and elapsed time is measured exclusively on the server).
3. **Same-Origin Simplicity:** Serving the Angular PWA and proxying API/OAuth2 traffic behind a single unified Nginx reverse proxy eliminates CORS complexity and enables strict `HttpOnly; SameSite=Lax` cookie semantics.
4. **Zero Dark Patterns & Sub-Millisecond Ergonomics:** Board interactions (digit entry, candidate auto-pruning, structural row/column/box conflict checks, and Undo/Redo) execute synchronously in `< 1 ms` on the client without blocking network round-trips.

---

## 2. System Topology & Containers

All runtime components run inside a single `docker-compose.yml` topology using multi-stage, `non-root` container images.

```mermaid
flowchart LR
  Browser["Browser / Installed PWA"] -->|"HTTPS / HTTP Same-Origin"| Nginx["Nginx Reverse Proxy (non-root :8080)"]
  Nginx -->|"Static Assets + Service Worker (/)"| StaticPWA["Angular PWA Bundle"]
  Nginx -->|"Proxy /api/*, /oauth2/*, /login/oauth2/*"| API["Spring Boot API (non-root :8081)"]
  API -->|"JDBC + Flyway"| PG["PostgreSQL 17"]
  API -->|"In-Process Read/Rate Cache"| Caffeine["Caffeine Cache (JVM Memory)"]
  API -->|"OAuth2 Code Exchange"| IdP["Google & GitHub OAuth2"]
  Browser -.->|"Offline State & Undo/Redo"| IDB["Browser IndexedDB"]
```

### Runtime & Proxy Invariants
- **Unified Entrypoint (`Nginx`):**
  - Serves pre-built localized Angular static bundles (`en` default, `es`) with immutable cache headers on hashed assets and `no-cache` on `index.html` and `ngsw.json`.
  - Proxies `/api/*`, `/oauth2/*`, and `/login/oauth2/*` to the Spring Boot upstream, forwarding `X-Forwarded-For`, `X-Forwarded-Proto`, `X-Forwarded-Host`, and generating/propagating `X-Request-Id`.
  - Enforces edge IP rate limiting (`limit_req_zone`) on authentication and unauthenticated endpoints, plus strict security headers (`Content-Security-Policy`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`).
- **Backend Container (`Spring Boot`):**
  - Runs as an unprivileged user with `-XX:MaxRAMPercentage=75.0` and `server.forward-headers-strategy=framework`.
  - Environment behavior is isolated across three explicit Spring profiles: `dev`, `test` (Testcontainers), and `prod`.

---

## 3. Backend Architecture — Screaming + Hexagonal

The backend (`backend/`) is organized **first by business capability (Screaming Architecture)** and **internally by Hexagonal Architecture (Ports & Adapters)**.

```text
com.sudokode
├── game/                  # Core 9x9 engine, Ranked sessions, Valorant-style RP progression
│   ├── domain/            # Pure Java entities, value objects, solver, technique grader, RP math
│   ├── application/
│   │   ├── port/in/       # Use-case inbound interfaces (StartRankedGameUseCase, SubmitBoardUseCase...)
│   │   ├── port/out/      # Outbound interfaces (GameSessionRepositoryPort, PuzzlePoolPort...)
│   │   └── usecase/       # Pure application orchestration
│   └── adapter/
│       ├── in/web/        # REST controllers (/api/v1/games/*), request/response DTOs, MapStruct mappers
│       └── out/persistence/ # Spring Data JPA entities, repositories, persistence mappers
├── challenge/             # Global 00:00 UTC Daily Challenge, NYT weekly curve, daily percentiles
├── user/                  # OAuth2 provisioning, @username handles, JWT & rotating refresh tokens
├── profile/               # Public profiles (/u/:username), streaks, 52-week heatmap, 2-tab Leaderboards
└── shared/                # Cross-cutting infrastructure (MDC X-Request-Id, GlobalExceptionHandler,
                           # Bucket4j rate filter, ClockPort, SecurityConfig, OpenAPI config)
```

### Dependency Rule (Enforced by ArchUnit)

```mermaid
flowchart TD
  Web["adapter.in.web (REST Controllers + DTOs + MapStruct)"] --> PortIn["application.port.in (Inbound Ports)"]
  UseCase["application.usecase (Use-Case Orchestrators)"] -.->|"implements"| PortIn
  UseCase --> Domain["domain (Pure Java Entities, Solver, RP Rules)"]
  UseCase --> PortOut["application.port.out (Outbound Ports)"]
  Persistence["adapter.out.persistence / cache (JPA + Postgres + Caffeine)"] -.->|"implements"| PortOut
```

- **`domain` imports nothing outside standard Java (`java.*`).** Spring annotations, Jakarta Persistence (`@Entity`), Jackson, and HTTP constructs are forbidden in `domain` and fail the build via ArchUnit.
- **DTO Isolation:** REST controllers never expose domain objects or JPA entities. MapStruct maps between web DTOs, application commands/results, and persistence projections at adapter boundaries.
- **Error Contract:** A centralized `@RestControllerAdvice` translates domain and validation exceptions into a deterministic JSON envelope containing `timestamp`, `status`, `errorCode` (e.g., `GAME_VERSION_CONFLICT`, `DAILY_ATTEMPT_ALREADY_USED`, `INVALID_BOARD_SOLUTION`), `message`, `path`, and `requestId`.

---

## 4. Frontend Architecture — Angular + Signals + Pure TS Engine

The frontend (`frontend/`) uses standalone Angular components (`strict: true`), native **Signals** for reactive state, **Tailwind CSS** backed by CSS custom-property design tokens (see [`docs/DESIGN.md`](./DESIGN.md)), and a framework-agnostic TypeScript puzzle engine.

```text
frontend/src/app/
├── core/
│   ├── engine/            # Pure TypeScript (zero Angular imports): 0ms conflict check, Smart Notes
│   │                      # auto-prune, Undo/Redo stack, Logical Hint solver, offline generator
│   ├── auth/              # In-memory JWT Signals store, functional authInterceptor, authGuard
│   ├── storage/           # IndexedDB adapter (casual state, local Undo/Redo mirror, guest demo flag)
│   ├── theme/             # Carbon Amber (Dark) & Atelier Ink (Light) CSS variable controller
│   └── http/              # Strict manual TypeScript API contracts & centralized error handling
├── shared/
│   └── ui/                # Simplified Atomic Design primitives (buttons, badges, modal, Ctrl+K palette)
└── features/              # Lazy-loaded feature routes (Container-Presentational split)
    ├── hub/               # "/" Game Hub (Daily hero, Ranked RP card, Casual quick-start, Resume bar)
    ├── play/              # "/play/:mode" Smart session container + OnPush 9x9 board & tactile numpad
    ├── leaderboards/      # "/leaderboards" (Global Ranked RP tab & Today's Daily tab)
    ├── profile/           # "/u/:username" (Segmented 7-division bar, GitHub heatmap, personal bests)
    └── settings/          # "/settings" (Theme, EN/ES locale, keyboard & board preferences)
```

### Key Frontend Invariants
- **Container-Presentational Discipline:** Route-level *Container* components connect to Signals stores and services; child *Presentational* components (`ChangeDetectionStrategy.OnPush`) communicate strictly via signal `input()` and `output()`.
- **Main-Thread Pure Engine:** All 81-cell operations are `O(1)` / tiny fixed-bound bitmask operations (`< 0.2 ms`), running synchronously on the main thread without Web Worker serialization overhead.
- **Accessibility & Ergonomics:** Every interactive surface meets **WCAG 2.1 AA** contrast (`>= 4.5:1` text) and supports 100% keyboard operation (Arrow navigation, `1–9` placement, `N` note mode toggle, `Delete`/`Backspace` erase, `Z`/`Y` Undo/Redo, and instant zero-animation `Ctrl+K` Command Palette).

---

## 5. Game Modes, Authority & Concurrency Matrix

| Capability | Guest Demo | Casual (Offline-Ready) | Ranked (Competitive) | Daily Challenge (`00:00 UTC`) |
| :--- | :--- | :--- | :--- | :--- |
| **Authentication** | Anonymous (1 full game max) | Authenticated (after demo) | Authenticated (`OAuth2`) | Authenticated (`OAuth2`) |
| **Puzzle Source** | Client TS generator | Client TS generator | Backend pool/generator | Backend deterministic/warmed (`Caffeine`) |
| **Solution Visibility** | Client memory | Client memory | **Server-only (never sent)** | **Server-only (never sent)** |
| **Clock & Pause** | Free pause (hides digits) | Free pause (hides digits) | Continuous server clock (`startedAt` → `finishedAt`), **no pause**, 24h expiry | Continuous server clock, **no pause**, expires at `00:00 UTC` |
| **Validation & Hints** | `0 ms` structural conflicts + Reasoned Logical Hints | `0 ms` structural conflicts + Reasoned Logical Hints | `0 ms` structural conflicts; **hints disabled**; full 81-cell check on server | Same as Ranked |
| **Active Persistence** | `IndexedDB` | `IndexedDB` | Debounced `JSONB` auto-save in Postgres (`@Version`) + `IndexedDB` Undo/Redo | `UNIQUE (user_id, challenge_date)` + debounced `JSONB` auto-save (`@Version`) |
| **Completion Effect** | Triggers OAuth2 Gate modal | Optional verified submit (`< 1 ms` check) → credits Streak & Activity Grid | Updates RP & Division (`Candidate → Sudo`), Personal Bests, Streak, Activity Grid | Records Daily Leaderboard rank/percentile, Streak, Activity Grid + Share Card |

### Server-Authoritative Ranked & Daily Lifecycle

```mermaid
sequenceDiagram
  autonumber
  participant C as Angular Client (Signals + IDB)
  participant N as Nginx Reverse Proxy
  participant A as Spring Boot API
  participant DB as PostgreSQL

  C->>N: POST /api/v1/games/ranked (difficulty: HARD)
  N->>A: Forward + X-Request-Id + Bearer JWT
  A->>DB: Insert game_session (initial_board, started_at=now(), version=0)
  A-->>C: 201 Created (gameId, initialBoard, startedAt, parTimeSec, version=0)
  Note over A,C: Solution stays strictly on the server

  loop Gameplay (0ms local structural check + local IDB Undo/Redo)
    C->>N: PATCH /api/v1/games/{gameId}/snapshot (debounced: currentBoard, notes, version)
    N->>A: Forward
    A->>DB: UPDATE ... WHERE id = ? AND version = ?
    DB-->>A: Updated row (version + 1) or 0 rows (409 Conflict)
    A-->>C: 200 OK (newVersion)
  end

  C->>N: POST /api/v1/games/{gameId}/submit (finalBoard, conflictCount, version)
  N->>A: Forward
  A->>DB: Verify 81 cells == puzzle.solution, compute finished_at - started_at
  A->>DB: Update RP (with 0 RP division floor), personal best, streak & daily_activity
  A-->>C: 200 OK (durationMs, rpDelta, newRp, division, divisionProgressPct)
```

---

## 6. Data Model & Caching Strategy

### Core Relational Schema (PostgreSQL + Flyway)

```mermaid
erDiagram
  USERS ||--o{ OAUTH_ACCOUNTS : "links"
  USERS ||--o{ REFRESH_TOKENS : "rotates"
  USERS ||--o{ GAME_SESSIONS : "plays"
  USERS ||--o{ DAILY_ATTEMPTS : "attempts"
  USERS ||--o{ USER_DAILY_ACTIVITY : "logs"
  PUZZLES ||--o{ GAME_SESSIONS : "seeds"
  PUZZLES ||--o| DAILY_CHALLENGES : "featured_as"
  DAILY_CHALLENGES ||--o{ DAILY_ATTEMPTS : "tracks"

  USERS {
    uuid id PK
    text username UK
    text display_name
    text division
    bigint rank_points
    int current_streak
    int longest_streak
    date last_active_date
    timestamptz created_at
  }
  PUZZLES {
    uuid id PK
    text initial_board
    text solution_board
    text difficulty
    text max_technique
    int par_time_seconds
  }
  GAME_SESSIONS {
    uuid id PK
    uuid user_id FK
    uuid puzzle_id FK
    text mode
    text status
    text current_board
    jsonb notes
    int conflict_count
    bigint version
    timestamptz started_at
    timestamptz finished_at
    int rp_delta
  }
  DAILY_CHALLENGES {
    date challenge_date PK
    int challenge_number UK
    uuid puzzle_id FK
    text difficulty
  }
  DAILY_ATTEMPTS {
    uuid id PK
    date challenge_date FK
    uuid user_id FK
    text status
    text current_board
    jsonb notes
    bigint duration_ms
    int conflict_count
    bigint version
    timestamptz started_at
    timestamptz finished_at
  }
  USER_DAILY_ACTIVITY {
    uuid user_id PK
    date activity_date PK
    int solved_count
  }
```

### PostgreSQL Design Invariants
- **Types & Constraints:** `TIMESTAMPTZ` for all timestamps; `TEXT` paired with `CHECK` constraints for bounded strings/states (`difficulty IN ('EASY','MEDIUM','HARD','EXPERT')`, `division IN ('CANDIDATE','SOLVER','TACTICIAN','VIRTUOSO','SAVANT','GRANDMASTER','SUDO')`); compact 81-char `TEXT` strings (`0` for empty, `1`–`9` for digits) for boards; `JSONB` for sparse candidate notes.
- **Concurrency & Uniqueness:**
  - `@Version` (`bigint NOT NULL DEFAULT 0`) on `game_sessions` and `daily_attempts` prevents lost updates across tabs/devices (`409 GAME_VERSION_CONFLICT`).
  - `UNIQUE (user_id, challenge_date)` on `daily_attempts` guarantees one official Daily Challenge attempt per user at the database level.
  - Partial unique index on `game_sessions (user_id) WHERE status = 'IN_PROGRESS' AND mode = 'RANKED'` prevents parallel Ranked session farming.
  - Case-insensitive unique expression index `CREATE UNIQUE INDEX users_username_lower_idx ON users (LOWER(username))`.
- **High-ROI Read Indexes:**
  - `users (rank_points DESC, created_at ASC)` powers the Global Ranked Leaderboard in `< 1 ms`.
  - `daily_attempts (challenge_date, duration_ms ASC) WHERE status = 'COMPLETED'` powers Today's Daily Leaderboard and percentile calculation.
  - `user_daily_activity (user_id, activity_date DESC)` powers the 52-week GitHub-style contribution heatmap in a single range scan.

### Caffeine In-Memory Cache Strategy
1. `daily-puzzle`: Today's public Daily Challenge metadata (`challengeNumber`, `difficulty`, `initialBoard`—never `solutionBoard`), pre-warmed on startup and rolled over at `00:00 UTC`.
2. `leaderboard-ranked`: Top Global Ranked page (`TTL = 45s`).
3. `leaderboard-daily`: Today's Daily Challenge Top page (`TTL = 30s`).
4. `rate-limit-buckets`: Per-`userId` Bucket4j token buckets (`expireAfterAccess = 15m`).

---

## 7. Security & Anti-Abuse Architecture

```mermaid
sequenceDiagram
  autonumber
  participant B as Browser (Angular Memory)
  participant N as Nginx (Same-Origin)
  participant S as Spring Security
  participant P as OAuth2 Provider (Google/GitHub)

  B->>N: GET /oauth2/authorization/github
  N->>S: Forward (Nginx limit_req IP guard)
  S-->>B: 302 Redirect to GitHub OAuth2
  B->>P: User authorizes
  P-->>N: GET /login/oauth2/code/github?code=...
  N->>S: Exchange code, upsert User, issue Refresh Token
  S-->>B: 302 Redirect to /auth/callback + Set-Cookie: sk_refresh (HttpOnly; SameSite=Lax; Path=/api/v1/auth)
  B->>N: POST /api/v1/auth/refresh (sends sk_refresh cookie automatically)
  N->>S: Validate & rotate Refresh Token hash in PostgreSQL
  S-->>B: 200 OK { accessToken (15m TTL), user } + rotated Set-Cookie: sk_refresh
  Note over B: Access Token stored ONLY in Angular Signals memory (never localStorage)
  B->>N: API calls with Authorization: Bearer <accessToken>
```

- **XSS & CSRF Defense-in-Depth:**
  - **Access Token (`15 min` TTL):** Stored exclusively in JavaScript memory (Angular Signal). Never persisted to `localStorage` or `sessionStorage`. Sent via `Authorization: Bearer`, making API mutations inherently immune to CSRF.
  - **Refresh Token (`7 days` TTL):** Stored in an `HttpOnly; SameSite=Lax; Path=/api/v1/auth` cookie (`Secure` enabled in `prod`). Only a **SHA-256 hash** of the token is stored in PostgreSQL, rotated on every refresh with family-based reuse detection (presenting a revoked token revokes the entire token family).
- **Two-Tier Rate Limiting:**
  1. **Edge (IP-based):** Nginx `limit_req_zone` throttles `/oauth2/*`, `/login/oauth2/*`, `/api/v1/auth/*`, and anonymous reads before traffic reaches the JVM.
  2. **Application (User-based):** A Spring filter backed by **Bucket4j + Caffeine** enforces per-`userId` request budgets on game creation, debounced snapshots, Casual stat syncs, and board submissions.

---

## 8. Observability & Quality Gates

- **Health & Readiness:** Spring Boot Actuator exposes `/actuator/health` (restricted internal details) for container orchestration and Nginx upstream checks.
- **Structured Correlation Logging:** Every inbound request receives an `X-Request-Id` (preserved from Nginx or generated via `OncePerRequestFilter`), injected into SLF4J **MDC** and echoed in responses. `dev` emits readable console logs; `prod` emits structured **JSON** logs (`timestamp`, `level`, `requestId`, `userId`, `logger`, `message`).
- **Automated Quality Gates (GitHub Actions CI):** `.github/workflows/ci.yml` runs on every push to `main` and every pull request with three parallel jobs:
  - **Backend:** Spotless format check, pure JUnit 5 domain suite, JaCoCo minimum domain coverage gate, ArchUnit hexagonal boundary rules, Testcontainers integration tests against real PostgreSQL, and SonarQube Cloud scan.
  - **Frontend:** `angular-eslint`, Prettier format check, Vitest unit tests (engine + components), and localized production PWA build (`strict: true` + template type-checking).
  - **Containers:** `docker compose config --quiet` validation plus multi-stage backend/frontend image builds (BuildKit with GitHub Actions layer cache).

---

## 9. Architecture Decision Records (ADRs)

Detailed context, alternatives considered, and tradeoffs are recorded under [`docs/adr/`](./adr/):

- [`0001-same-origin-nginx-reverse-proxy.md`](./adr/0001-same-origin-nginx-reverse-proxy.md)
- [`0002-hexagonal-screaming-backend-architecture.md`](./adr/0002-hexagonal-screaming-backend-architecture.md)
- [`0003-hybrid-game-modes-and-server-authority.md`](./adr/0003-hybrid-game-modes-and-server-authority.md)
- [`0004-oauth2-jwt-and-refresh-cookie-security.md`](./adr/0004-oauth2-jwt-and-refresh-cookie-security.md)
- [`0005-technique-graded-engine-and-ranked-rp-progression.md`](./adr/0005-technique-graded-engine-and-ranked-rp-progression.md)
