# ADR-0001: Unified Same-Origin Topology via Nginx Reverse Proxy

- **Status:** Accepted
- **Date:** 2026-12-03

## Context

Sudokode ships an Angular Progressive Web App (`frontend/`) alongside a Spring Boot REST + OAuth2 backend (`backend/`). Deploying the SPA and API on separate origins (for example, `app.example.com` and `api.example.com`) introduces cross-origin `OPTIONS` preflight latency, complicates OAuth2 callback routing, and forces `SameSite=None` cookies—weakening CSRF posture and triggering third-party cookie restrictions in modern browsers.

## Decision

Expose the entire application behind a **single unprivileged (`non-root`) Nginx container** acting as both static asset server and reverse proxy on one origin:

1. `/` serves the localized Angular PWA bundle (`immutable` cache headers for hashed bundles; `no-cache` for `index.html` and `ngsw.json`).
2. `/api/*`, `/oauth2/*`, and `/login/oauth2/*` proxy directly to the internal Spring Boot container (`server.forward-headers-strategy=framework`).
3. Nginx enforces edge IP rate limiting (`limit_req_zone`) on auth and public routes, injects/propagates `X-Request-Id`, and sets hardened response headers (`Content-Security-Policy`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`).

## Alternatives Considered

- **Split Frontend CDN + Separate API Subdomain:** Simplifies static hosting independently, but requires permissive CORS configuration, adds preflight RTTs on authenticated requests, and degrades cookie security (`SameSite=None`).
- **Serving Static Assets Directly from Spring Boot (`src/main/resources/static`):** Eliminates Nginx, but couples frontend rebuilds to JVM container restarts and forfeits lightweight edge IP `limit_req` protection before requests hit JVM threads.

## Consequences

- **Positive:** Zero CORS configuration or preflight overhead; `HttpOnly; SameSite=Lax` refresh cookies work natively across all browsers; single portable `docker-compose.yml` mirrors production locally.
- **Tradeoffs:** Nginx routing rules (`/api/*`, `/oauth2/*`, `/login/oauth2/*`, SPA fallback) and `X-Forwarded-*` headers must stay synchronized with Spring Security paths, mitigated via end-to-end container smoke tests in CI.
