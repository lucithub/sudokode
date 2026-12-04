# ADR-0005: Technique-Graded Sudoku Engine and Floor-Protected Ranked RP

- **Status:** Accepted
- **Date:** 2026-12-03

## Context

Two design flaws plague typical Sudoku apps:
1. **Clue-Count Difficulty Grading:** Classifying puzzles solely by counting empty cells produces wildly inconsistent difficulty (a 46-empty-cell grid may require an X-Wing while a 54-empty-cell grid collapses via trivial Naked Singles).
2. **Purely Cumulative XP Leaderboards:** If competitive points only ever increase regardless of difficulty or performance, players can grind hundreds of Easy puzzles slowly to outrank skilled Expert solvers.

## Decision

1. **Logical Technique Classifier (`Easy`, `Medium`, `Hard`, `Expert`):**
   - Every generated puzzle must have a **provably unique solution** and is graded by a deterministic human-technique solver according to the **hardest deduction step required without guessing**:
     - `Easy`: *Naked Singles*
     - `Medium`: *Hidden Singles* (row/column/box)
     - `Hard`: *Pointing Pairs / Box-Line Reduction* and *Naked / Hidden Pairs*
     - `Expert`: *Triples* and *X-Wing*
   - The same technique engine powers Daily Challenge's **NYT-style weekly curve** (Monday approachable → Sunday showcase) and Casual mode's **Reasoned Logical Hints**.
2. **Valorant-Inspired 7-Division RP System (`Candidate → Solver → Tactician → Virtuoso → Savant → Grandmaster → Sudo`):**
   - Ranked RP awards scale by difficulty base + speed bonus (vs. technique-derived par time) + clean-solve bonus (`0` conflicts).
   - **Anti-Grind Difficulty Caps:** Lower difficulties (`Easy`, then `Medium`) yield `0 RP` once a player reaches higher divisions.
   - **Protected Division Floor:** Slow solves, heavy mistakes, or expired/abandoned sessions in upper divisions deduct RP, **clamped at the current division's `0 RP` floor** so players face real competitive stakes without frustrating rank demotions.

## Alternatives Considered

- **Random Hole-Digging Without Human Solver Simulation:** Cheaper CPU generation, but yields ungraded spikes and forces bifurcation/guessing.
- **Uncapped ELO With Full Division Demotions:** Purely zero-sum, but overly punishing in a solo logic puzzle where one interrupted session could erase a milestone rank.

## Consequences

- **Positive:** Predictable, fair puzzle calibration; prestigious Global Ranked leaderboard that rewards genuine speed and logical mastery while remaining motivating.
- **Tradeoffs:** Generating `Hard` and `Expert` boards takes more candidate iterations than naive hole-digging, mitigated on the backend via background pool pre-generation and Caffeine caching for Daily puzzles.
