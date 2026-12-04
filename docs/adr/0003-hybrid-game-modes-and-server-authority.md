# ADR-0003: Hybrid Offline/Online Game Modes and Server Authority

- **Status:** Accepted
- **Date:** 2026-12-03

## Context

A great Sudoku PWA must let casual players solve offline on flights or subways with zero latency, while simultaneously guaranteeing anti-cheat integrity for competitive Ranked progression and global Daily Challenge leaderboards. Using a single persistence/validation model for both forces either broken offline support or trivially spoofable rankings.

## Decision

Split game execution along an explicit **authority boundary** while sharing a single client-side UI and `0 ms` structural engine:

1. **Casual & Guest Demo (Client-Authoritative, Offline-Ready):**
   - Generated, validated, paused, and persisted 100% locally in `IndexedDB` via a pure TypeScript engine, including **Reasoned Logical Hints** and local Undo/Redo.
   - Unauthenticated users receive **1 full Casual game** (Guest Demo Gate) before an OAuth2 prompt is shown.
   - When signed in, completed Casual boards may be submitted (`initialBoard`, `solvedBoard`, `durationMs`) with a `< 1 ms` server validity + rate-limit check solely to credit daily streaks and the 52-week activity heatmap—never Ranked RP or leaderboards.
2. **Ranked & Daily Challenge (Server-Authoritative, Online-Only):**
   - Puzzle solutions **never leave the backend**; hints and clock pausing are disabled.
   - Elapsed time is computed strictly from server `started_at` to `finished_at` (`24h` expiry in Ranked; `00:00 UTC` cutoff and `UNIQUE (user_id, challenge_date)` in Daily).
   - Client checks structural row/col/box conflicts in `0 ms`, mirrors Undo/Redo locally in `IndexedDB`, and syncs compact `JSONB` board/note snapshots via debounced `PATCH` requests guarded by JPA `@Version` optimistic locking.

## Alternatives Considered

- **Validating Every Cell Placement Against Server Solution ("3 Lives" Mobile Pattern):** Leaks solution bits cell-by-cell to automated probing, adds network latency to every keypress, and encourages guessing over deduction.
- **Client-Reported Elapsed Time in Ranked/Daily:** Trivially forged via browser DevTools, invalidating leaderboard trust.

## Consequences

- **Positive:** Instant `< 1 ms` tactile feel across all modes, genuine offline PWA play in Casual, and tamper-resistant timing and solutions in Ranked and Daily.
- **Tradeoffs:** Maintaining both Java and TypeScript Sudoku engines requires clear parity on board encoding (`81-char` string) and conflict rules, covered by shared test vectors.
