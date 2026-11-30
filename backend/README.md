# T.A.R.M.S. Backend Service (`backend/`)

**Product:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Runtime:** Node.js 22.13+ (Zero external npm runtime dependencies; built on `node:http`, `node:crypto`, `node:sqlite`, and `node:test`)

---

## Capabilities Implemented

- **SQLite WAL Relational Storage (`migrations/001_initial_schema.sql` & `src/db.js`):**
  - 10 foreign-key-constrained tables (`schema_migrations`, `devices`, `pairing_challenges`, `consumed_code_hashes`, `sessions`, `diagnostic_requests`, `telegram_connections`, `processed_telegram_updates`, `idempotency_records`, `audit_events`) with `CHECK` constraints and indexes.
  - Configured with `PRAGMA foreign_keys = ON`, `PRAGMA journal_mode = WAL`, `PRAGMA synchronous = NORMAL`, and `PRAGMA busy_timeout = 5000`.
  - Automatic one-time migration from legacy JSON state files (`TARMS_DATA_FILE`) when upgrading an empty SQLite database.
- **Structured Secret-Redacting Logging (`src/logger.js`):**
  - Emits JSON logs with configurable `TARMS_LOG_LEVEL`, automatically redacting Telegram bot tokens, Bearer tokens, and Chat IDs.
- **Versioned HTTP API (`/v1/...`)** matching the Android `TarmsBackendApi` client contract:
  - `GET /v1/health` & `GET /v1/ready` — Liveness, Telegram bridge status, and SQLite readiness (`PRAGMA integrity_check` + applied migrations count).
  - `POST /v1/devices/register` — Verifies SPKI ECDSA P-256 public key & `dev_<sha256>` identity derivation; issues revocable device bearer token.
  - `POST /v1/pairing/initiate` & `POST /v1/pairing/verify` — Verifies ECDSA device signatures, enforces 5-minute TTL, single-use replay protection, 3-attempt lockout, and operator chat binding.
  - `GET /v1/devices/:deviceId/authorization` & `POST /v1/devices/unpair` — Authoritative status & idempotent unpairing.
  - `POST /v1/sessions`, `POST /v1/sessions/refresh`, `GET /v1/sessions/:sessionId`, `POST /v1/sessions/:sessionId/heartbeat`, `POST /v1/sessions/revoke` — Scoped session lifecycle, short-lived token refresh, clock-skew-safe expiry, and revocation propagation.
  - `POST /v1/diagnostics/request` & `POST /v1/diagnostics/report` — Owner-approved read-only diagnostics queue & signed snapshot upload.
  - `POST /v1/sessions/:sessionId/screenshare` — Guided `MediaProjection` active/stopped state synchronization (zero frame persistence).
  - `GET /v1/audit/events` — Redacted security audit trail scoped to the authenticated device.
- **Security Headers:** Every response sets `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Strict-Transport-Security`, `Cache-Control: no-store`, and `X-Request-Id`.
- **Telegram Bot Gateway (`src/telegramGateway.js`):**
  - `POST /v1/telegram/connect`, `POST /v1/telegram/verify`, `POST /v1/telegram/disconnect`, `POST /v1/telegram/gateway/events` (`BACKEND_PROXY` mode; seals bot tokens with AES-256-GCM using `TARMS_TOKEN_SECRET`).
  - `POST /v1/telegram/webhook` & `TelegramPoller` (`getUpdates`) with timing-safe `X-Telegram-Bot-Api-Secret-Token` validation, SQLite-backed `update_id` replay protection across restarts, per-chat sliding-window rate limiting, operator allowlisting, cross-device isolation, and allowlisted commands (`/start`, `/help`, `/devices`, `/status`, `/device_info`, `/diagnostics`, `/session`, `/revoke`).

## Local Verification

```bash
npm --prefix backend run check
npm --prefix backend test
```

See also:
- [Backend Setup Guide](../docs/backend/BACKEND-SETUP.md)
- [SQLite Database Schema](../docs/backend/DATABASE-SCHEMA.md)
- [HTTP API Contract](../docs/api/API-CONTRACT.md)
- [Deployment Guide](../docs/backend/DEPLOYMENT.md)

## Production Deployment Instructions (Owner Action Required)

> **Important:** The backend source code lives in `backend/` and is verified locally with automated integration tests, **but is NOT deployed to a public cloud host by this repository**.

1. Provision a TLS-terminated host (e.g., Cloud Run, Fly.io, Railway, or VPS behind Caddy/Nginx) so Android clients connect strictly over `https://`.
2. Copy `backend/.env.example` to `.env` (or inject container environment secrets):
   - Set `TARMS_TOKEN_SECRET` (`openssl rand -hex 32`).
   - Set `TELEGRAM_BOT_TOKEN` (from `@BotFather`), `TELEGRAM_WEBHOOK_SECRET`, and `TELEGRAM_ALLOWED_CHAT_IDS`.
3. Mount persistent encrypted storage at `/data` (`TARMS_DB_FILE=/data/tarms.db`).
4. Register your Telegram webhook once HTTPS is live:
   ```bash
   curl -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
     -H "Content-Type: application/json" \
     -d '{"url":"https://api.your-tarms-server.example/v1/telegram/webhook","secret_token":"'"${TELEGRAM_WEBHOOK_SECRET}"'"}'
   ```
5. Verify `GET https://api.your-tarms-server.example/v1/ready` returns `200`, then enter `https://api.your-tarms-server.example` in the T.A.R.M.S. Android app under **Connection Status**.
