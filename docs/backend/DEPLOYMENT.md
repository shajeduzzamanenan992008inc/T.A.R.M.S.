# T.A.R.M.S. Production Deployment Guide

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Deployment Artifact:** [`backend/Dockerfile`](../../backend/Dockerfile)

> **Honesty & Deployment Notice:** The backend service in `backend/` is implemented and verified locally with automated integration and SQLite tests, **but it is NOT deployed to a public cloud host by this workspace**. Production deployment requires owner infrastructure, secrets, and a public HTTPS domain.

---

## 1. Architecture Requirements

1. **TLS Termination:** Place a TLS 1.2/1.3 reverse proxy (Caddy, Nginx + Certbot, Cloud Run, Fly.io, or Railway) in front of container port `8443`. Never expose unencrypted `http://` directly to Android devices.
2. **Persistent Encrypted Storage:** Mount a persistent volume at `/data` and point `TARMS_DB_FILE=/data/tarms.db` so SQLite WAL/SHM files persist safely across container restarts.
3. **Secrets Injection:** Inject `TARMS_TOKEN_SECRET`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_WEBHOOK_SECRET`, and `TELEGRAM_ALLOWED_CHAT_IDS` via your platform secret manager—never inside Docker image layers or Git.

---

## 2. Container Build & Verification

```bash
docker build -t tarms-backend:1.0.0 ./backend
```

Run with persistent `/data` volume and environment file:

```bash
docker run -d \
  --name tarms-backend \
  -p 127.0.0.1:8443:8443 \
  -v tarms_data:/data \
  --env-file ./backend/.env \
  tarms-backend:1.0.0
```

Configure container health probes against:
- Liveness: `GET /v1/health` (HTTP `200`, `{"status":"OK"}`)
- Readiness: `GET /v1/ready` (HTTP `200`, confirms SQLite `integrity == "ok"` and applied migrations)

---

## 3. Reverse Proxy Example (Caddy)

```caddyfile
api.your-tarms-server.example {
    reverse_proxy 127.0.0.1:8443
    header {
        Strict-Transport-Security "max-age=31536000; includeSubDomains"
        X-Content-Type-Options "nosniff"
        -Server
    }
}
```

---

## 4. Telegram Webhook Registration (Once HTTPS Is Live)

```bash
curl -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook" \
  -H "Content-Type: application/json" \
  -d '{
    "url": "https://api.your-tarms-server.example/v1/telegram/webhook",
    "secret_token": "'"${TELEGRAM_WEBHOOK_SECRET}"'",
    "allowed_updates": ["message"]
  }'
```

---

## 5. Backup & Restore (SQLite)

Because `SqliteStore` runs with `PRAGMA journal_mode = WAL`, use SQLite's online `.backup` API rather than copying only `tarms.db` while running:

```bash
sqlite3 /data/tarms.db ".backup '/backups/tarms-$(date +%Y%m%d%H%M).db'"
```
