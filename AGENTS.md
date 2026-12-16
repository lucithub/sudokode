# AGENTS.md — Sudokode

Authoritative repository guide for AI coding agents. Keep this file concise, stable, and free of session-specific status updates; every line should earn its place.

## Sources of Truth (Read Only What Your Task Needs)
- **Code & Architecture Invariants:** [`REVIEW.md`](./REVIEW.md) (Hexagonal/Screaming rules, error envelope, security/JPA/Flyway invariants).
- **Architecture & Decisions:** [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) and [`docs/adr/`](./docs/adr/).
- **Live Session Context, Roadmap & Design Tokens:** [`.planning/CONTEXT.md`](./.planning/CONTEXT.md) (links to `ROADMAP.md`, `PRODUCT_SPEC.md`, and Figma).
- **Persistent Memory:** Query `engram` (`project: "sudokode"`) when historical context is needed.

## Repository Layout
- `backend/` — Java 21 + Spring Boot 3.4.3 API (Maven Wrapper, Screaming + Hexagonal Architecture enforced by ArchUnit).
- `frontend/` — Angular 21 PWA (Signals, Tailwind CSS v4, `@angular/localize`, Vitest).
- `docs/` — Architecture documentation and ADRs.
- `.planning/` — Live session progress, product spec, and roadmap.

## Verification & Local Toolchain
- **Backend** (from `backend/`):
  - Format: `./mvnw spotless:apply`
  - Full verification (Spotless, JUnit 5, ArchUnit, Testcontainers PostgreSQL, JaCoCo): `./mvnw spotless:check verify`
- **Frontend** (from `frontend/`):
  - Format: `npm run format` / `npm run format:check`
  - Full verification: `npm run format:check && npm run check:contrast && npm run lint && npm run test:ci && npm run build:i18n`
- **Quality Gates:** SonarQube overall coverage `>= 80%`; JaCoCo domain line coverage `>= 85%`; Spotless must pass cleanly.
- **CI:** `.github/workflows/ci.yml` runs parallel `backend` / `frontend` / `docker` jobs on pushes to `main` and PRs; run the matching commands above locally before pushing.
- **Windows / Docker Backend Execution:**
  - Host OS is Windows with no local `java` or `mvn` in `PATH`.
  - Run Maven via Docker (`maven:3.9.9-eclipse-temurin-21`) using `--rm --name sudokode-build` and persistent cache `-v sudokode-m2-cache:/root/.m2`.
  - When tests use Testcontainers, also pass `-v /var/run/docker.sock:/var/run/docker.sock -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -e DOCKER_API_VERSION=1.44` (confirm Docker daemon is running first).

## Git & Workflow Conventions
- **Branching & PRs:** Create a short-lived branch from `main` per issue (`feat/<num>-<slug>`, `chore/<num>-<slug>`, `fix/<num>-<slug>`). Open PRs to `main` with `Closes #<num>`.
- **Commits:** Conventional commits only. Never add `Co-Authored-By` or AI attribution.
- **Approval Gate:** Always ask the user before running `git commit`, `git push`, or `gh pr create`.
- **Windows Sandbox Execution:** Run mutating/network Git commands (`git add`, `git commit`, `git push`, `git pull`, `git switch`) and `gh` CLI calls with `BypassSandbox: true` (local `credential.username` and `gh` CLI are configured as `lucithub`). Keep read-only Git checks (`git status`, `git diff`, `git log`) in the standard sandbox.
- **GitHub Project Board (`https://github.com/users/lucithub/projects/1`):** Do **not** update Project card statuses via API/CLI — the user moves cards manually.

## Gotchas & Learnings
> Add only verified, non-obvious traps discovered during development. Prune entries when they stop applying.

- **`backend/mvnw` permissions on Windows:** Keep executable mode `100755` in Git (`git update-index --chmod=+x backend/mvnw`) so Linux CI (`ubuntu-latest`) does not break.
- **Testcontainers inside Docker on Windows:** Fails without `TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal` and `DOCKER_API_VERSION=1.44` alongside the mounted Docker socket.
- **MapStruct strictness:** Configured with `unmappedTargetPolicy=ERROR` and `defaultComponentModel=spring` — every target field must be explicitly mapped or ignored.
