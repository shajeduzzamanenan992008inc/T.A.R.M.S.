# T.A.R.M.S. Backend Setup Guide

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Directory:** [`backend/`](../../backend/)  
**Runtime Requirement:** Node.js `>=22.13.0` (built-in `node:sqlite`, `node:http`, `node:crypto`, `node:test`; zero external npm runtime dependencies)

---

## 1. Local Setup

```bash
cd backend
cp .env.example .env
```

Edit `backend/.env` (never commit `.env`):

| Variable | Required | Default | Purpose |
| :--- | :--- | :--- | :--- |
| `PORT` | No | `8443` | HTTP listen port behind TLS reverse proxy |
| `HOST` | No | `127.0.0.1` | Bind address (`0.0.0.0` in Docker/containers) |
| `PUBLIC_BASE_URL` | Prod Yes | `""` | Canonical `https://` public origin |
| `TARMS_DB_FILE` | No | `./data/tarms.db` | SQLite database file path (or `:memory:` for ephemeral tests) |
| `TARMS_DATA_FILE` | No | `""` | Optional Phase 3 JSON state path for automatic one-time import |
| `TARMS_LOG_LEVEL` | No | `info` | JSON structured logging threshold (`error`, `warn`, `info`, `debug`) |
| `TARMS_TOKEN_SECRET` | Prod Yes | Ephemeral random | 32+ byte hex secret for AES-256-GCM sealing of server-side Telegram tokens |
| `TELEGRAM_BOT_TOKEN` | Prod Proxy | `""` | Optional default bot token from `@BotFather` |
| `TELEGRAM_WEBHOOK_SECRET` | Prod Webhook | `""` | Secret verified with `timingSafeEqual` on `X-Telegram-Bot-Api-Secret-Token` |
| `TELEGRAM_ALLOWED_CHAT_IDS` | Prod Yes | `""` | Comma-separated numeric operator Telegram chat IDs |
| `TELEGRAM_POLLING_ENABLED` | No | `false` | Set `true` for long-polling (`getUpdates`) when webhook ingress is unavailable |
| `PAIRING_TTL_MS` | No | `300000` | Single-use pairing code expiry (5 minutes; clamped `60s..900s`) |
| `PAIRING_MAX_ATTEMPTS` | No | `3` | Maximum failed pairing verification attempts before lockout |
| `PAIRING_LOCKOUT_MS` | No | `60000` | Lockout duration after exhausting attempts |
| `SESSION_TTL_MS` | No | `1800000` | Maximum support session lifetime (30 minutes; clamped `60s..2h`) |
| `ACCESS_TOKEN_TTL_MS` | No | `900000` | Short-lived session access token TTL (15 minutes) |
| `RATE_LIMIT_WINDOW_MS` | No | `60000` | Sliding window for IP and per-chat rate limiters |
| `RATE_LIMIT_MAX_REQUESTS` | No | `120` | Max requests per IP per window |

---

## 2. Running Locally

```bash
# Verify Node.js syntax across all backend modules
npm --prefix backend run check

# Run backend unit, SQLite migration, and HTTP integration tests
npm --prefix backend test

# Start the backend server (runs SQLite migrations automatically on boot)
npm --prefix backend start
```

Verify liveness and database readiness:

```bash
curl -s http://127.0.0.1:8443/v1/health
curl -s http://127.0.0.1:8443/v1/ready
```

---

## 3. Connecting the Android App During Local Testing

Because T.A.R.M.S. enforces HTTPS-only transport (`usesCleartextTraffic="false"` and `HttpsEnforcementInterceptor`), local manual device testing requires terminating TLS in front of `127.0.0.1:8443` (e.g., via Caddy, Nginx with a trusted cert, or an encrypted HTTPS tunnel such as Cloudflare Tunnel / ngrok) and entering the `https://` URL on the Android **Connection Status** screen.
