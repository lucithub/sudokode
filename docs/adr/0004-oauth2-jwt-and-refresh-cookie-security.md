# ADR-0004: OAuth2 Login with In-Memory JWT and Rotating Refresh Cookie

- **Status:** Accepted
- **Date:** 2026-12-03

## Context

Sudokode requires frictionless authentication (after the 1-game Guest Demo) without storing user passwords, while protecting authenticated mutations (Ranked submissions, snapshot syncs, profile updates) against both Cross-Site Scripting (XSS) token theft and Cross-Site Request Forgery (CSRF).

## Decision

Combine **OAuth2 Authorization Code login (Google & GitHub)** with a **split Access/Refresh token lifecycle** reinforced by two-tier rate limiting:

1. **Identity:** Delegate primary authentication to Google and GitHub via Spring Security OAuth2 Client; no local password hashes exist.
2. **Short-Lived JWT Access Token (`15 min` TTL):** Returned in JSON payloads and held **exclusively in Angular Signals memory** (never written to `localStorage` or `sessionStorage`). Attached via `Authorization: Bearer <token>` by a functional HTTP interceptor, making API mutations immune to CSRF.
3. **Rotating Refresh Token (`7 days` TTL):** Issued in an `HttpOnly; SameSite=Lax; Path=/api/v1/auth` cookie (`Secure` in `prod`). PostgreSQL stores only its **SHA-256 hash** alongside a token-family ID; each `/api/v1/auth/refresh` call rotates the token and revokes the entire family if replay of an already-rotated token is detected.
4. **Anti-Abuse:** Nginx `limit_req` throttles auth/public routes per IP, and **Bucket4j over Caffeine** enforces per-`userId` budgets on authenticated endpoints.

## Alternatives Considered

- **JWT Stored in `localStorage`:** Survives page reloads without a refresh endpoint, but any XSS vector can exfiltrate long-lived credentials permanently.
- **Stateful Server Sessions (`JSESSIONID`) on Every Request:** Requires DB/session lookup on every API call and explicit CSRF token synchronization across SPA mutations.

## Consequences

- **Positive:** Strong resistance against both XSS persistence and CSRF; stateless JWT verification on hot gameplay endpoints; instant server-side revocation via refresh token families.
- **Tradeoffs:** Hard browser reloads trigger one lightweight silent `POST /api/v1/auth/refresh` round-trip to rehydrate the in-memory access token before guarded routes resolve.
