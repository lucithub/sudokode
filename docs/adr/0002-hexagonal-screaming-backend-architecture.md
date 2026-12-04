# ADR-0002: Screaming Feature Slices with Hexagonal Boundaries

- **Status:** Accepted
- **Date:** 2026-12-03

## Context

Sudokode combines pure combinatorial logic (Sudoku solving, uniqueness proof, logical technique grading, Ranked RP calculation) with stateful infrastructure concerns (PostgreSQL optimistic locking, OAuth2 providers, Caffeine caches, REST serialization). Traditional horizontal package layering (`controller/`, `service/`, `repository/`, `entity/`) encourages anemic domain models and leaks ORM/framework annotations into core business rules.

## Decision

Structure `backend/` **first by business capability (Screaming Architecture)**—`game/`, `challenge/`, `user/`, `profile/`, plus `shared/` for cross-cutting adapters—and **internally by Hexagonal Architecture (Ports & Adapters)**:

- `domain/`: Pure Java (`java.*` only). Holds entities, value objects, the 9×9 solver/grader, and Ranked RP rules.
- `application/`: Inbound use-case ports (`port.in`), outbound capability ports (`port.out`), and use-case orchestrators (`usecase`).
- `adapter/`: Inbound web controllers + DTOs + MapStruct mappers (`adapter.in.web`) and outbound JPA/PostgreSQL/Caffeine implementations (`adapter.out.*`).
- **Automated Enforcement:** **ArchUnit** tests run in CI to fail any build where `domain` depends on Spring, Jakarta Persistence, Jackson, or adapter packages, and **JaCoCo** enforces a strict minimum test-coverage gate on `domain`.

## Alternatives Considered

- **Classic 3-Tier Layered Architecture (`controller/service/repository`):** Faster initial boilerplate for trivial CRUD, but entangles Sudoku/RP rules with `@Entity` state and forces slow Spring context boot times for unit tests.
- **Separate Maven Multi-Modules per Layer:** Enforces boundaries via `javac`, but adds significant POM maintenance overhead for a single-team monorepo compared to package-level rules verified by ArchUnit.

## Consequences

- **Positive:** Domain rules execute in milliseconds under pure JUnit 5 with zero mocks or framework startup; infrastructure adapters (PostgreSQL via Testcontainers, Caffeine) can evolve independently.
- **Tradeoffs:** Requires explicit mapping between web DTOs, domain models, and JPA entities—kept low-friction and compile-time safe through **MapStruct**.
