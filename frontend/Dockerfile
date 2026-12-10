# syntax=docker/dockerfile:1

FROM node:22-alpine AS builder
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY .postcssrc.json angular.json tsconfig.json tsconfig.app.json ngsw-config.json ./
COPY public ./public
COPY locale ./locale
COPY src ./src

RUN npm run build:i18n

FROM nginxinc/nginx-unprivileged:1.27-alpine AS runtime

COPY nginx/security-headers.conf /etc/nginx/snippets/security-headers.conf
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
COPY --from=builder --chown=101:101 /app/dist/sudokode-web/browser /usr/share/nginx/html

USER 101:101
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://127.0.0.1:8080/healthz || exit 1
