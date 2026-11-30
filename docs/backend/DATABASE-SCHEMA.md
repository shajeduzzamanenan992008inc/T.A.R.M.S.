# T.A.R.M.S. Backend Database Schema

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Engine:** SQLite 3 (Node.js built-in `node:sqlite`, `DatabaseSync`)  
**Migration File:** [`backend/migrations/001_initial_schema.sql`](../../backend/migrations/001_initial_schema.sql)  
**Database Runner:** [`backend/src/db.js`](../../backend/src/db.js)

---

## 1. Engine Configuration & Reliability Pragmas

When `TARMS_DB_FILE` points to a filesystem path (default: `./data/tarms.db`):

- `PRAGMA foreign_keys = ON;` — Enforces referential integrity across `devices`, `pairing_challenges`, `sessions`, and `diagnostic_requests`.
- `PRAGMA journal_mode = WAL;` — Write-Ahead Logging for concurrent read durability and crash safety.
- `PRAGMA synchronous = NORMAL;` — Balanced durability under WAL mode.
- `PRAGMA busy_timeout = 5000;` — Prevents transient lock contention failures.
- `PRAGMA integrity_check;` — Evaluated live by `GET /v1/ready` to confirm database health.

All persistence commits occur inside explicit `BEGIN IMMEDIATE ... COMMIT` transactions with automatic `ROLLBACK` on failure.

---

## 2. Tables & Relationships

### `schema_migrations`
Tracks applied SQL migrations in version order.
- `version TEXT PRIMARY KEY` (`001`, ...)
- `name TEXT NOT NULL`
- `applied_at_epoch_ms INTEGER NOT NULL`

### `devices`
Registered Android devices bound to Keystore-backed ECDSA P-256 public keys.
- `device_id TEXT PRIMARY KEY` (`dev_<24_hex_sha256_of_spki>`)
- `device_model TEXT NOT NULL`
- `android_release TEXT NOT NULL`
- `sdk_int INTEGER NOT NULL DEFAULT 0`
- `public_key_algorithm TEXT NOT NULL` (`SHA256withECDSA`)
- `device_public_key_base64 TEXT NOT NULL`
- `public_key_fingerprint TEXT NOT NULL`
- `app_version TEXT NOT NULL`
- `device_token_hash TEXT NOT NULL DEFAULT ''` (SHA-256 hex; plaintext bearer tokens never stored)
- `paired_operator_chat_id TEXT NOT NULL DEFAULT ''`
- `registered_at_epoch_ms INTEGER NOT NULL`
- `status TEXT NOT NULL CHECK (status IN ('ACTIVE', 'UNPAIRED'))`
- Indexes: `idx_devices_token_hash`, `idx_devices_operator_chat`, `idx_devices_status`

### `pairing_challenges`
Single-use pairing challenges with attempt counters and lockout timestamps.
- `device_id TEXT PRIMARY KEY REFERENCES devices(device_id) ON DELETE CASCADE`
- `pairing_request_id TEXT NOT NULL`
- `code_hash TEXT NOT NULL` (SHA-256 of pairing code)
- `expires_at_epoch_ms INTEGER NOT NULL`
- `attempts_used INTEGER NOT NULL DEFAULT 0`
- `max_attempts INTEGER NOT NULL`
- `locked_until_epoch_ms INTEGER NOT NULL DEFAULT 0`
- `consumed INTEGER NOT NULL DEFAULT 0`
- `issued_at_epoch_ms INTEGER NOT NULL`
- Index: `idx_pairing_challenges_expires`

### `consumed_code_hashes`
Permanent replay-prevention ledger for consumed or locked-out pairing codes.
- `code_hash TEXT PRIMARY KEY`
- `consumed_at_epoch_ms INTEGER NOT NULL`

### `sessions`
Time-limited, scope-restricted support sessions with short-lived access/refresh token hashes.
- `session_id TEXT PRIMARY KEY`
- `device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE`
- `pairing_session_id TEXT NOT NULL`
- `operator_label TEXT NOT NULL`
- `operator_chat_id TEXT NOT NULL DEFAULT ''`
- `session_token_hash TEXT NOT NULL`
- `refresh_token_hash TEXT NOT NULL`
- `granted_scopes_json TEXT NOT NULL`
- `active_scopes_json TEXT NOT NULL`
- `started_at_epoch_ms INTEGER NOT NULL`
- `expires_at_epoch_ms INTEGER NOT NULL`
- `token_expires_at_epoch_ms INTEGER NOT NULL`
- `last_heartbeat_epoch_ms INTEGER NOT NULL`
- `status TEXT NOT NULL` (`PAIRED`, `ACTIVE`, `REVOKED`, `EXPIRED`, `UNPAIRED`)
- `is_session_started INTEGER NOT NULL DEFAULT 0`
- `revoked INTEGER NOT NULL DEFAULT 0`
- `revocation_reason TEXT NOT NULL DEFAULT ''`
- `screen_share_active INTEGER NOT NULL DEFAULT 0`
- Indexes: `idx_sessions_device_status`, `idx_sessions_token_hash`, `idx_sessions_refresh_hash`, `idx_sessions_expires`

### `diagnostic_requests`
Owner-gated diagnostic health check requests and signed read-only snapshots.
- `request_id TEXT PRIMARY KEY`
- `device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE`
- `session_id TEXT NOT NULL REFERENCES sessions(session_id) ON DELETE CASCADE`
- `requested_scope TEXT NOT NULL`
- `reason TEXT NOT NULL DEFAULT ''`
- `requested_by_operator TEXT NOT NULL DEFAULT ''`
- `issued_at_epoch_ms INTEGER NOT NULL DEFAULT 0`
- `expires_at_epoch_ms INTEGER NOT NULL DEFAULT 0`
- `completed_at_epoch_ms INTEGER`
- `server_authorized INTEGER NOT NULL DEFAULT 1`
- `status TEXT NOT NULL` (`PENDING_OWNER_APPROVAL`, `APPROVED`)
- `snapshot_json TEXT`
- Index: `idx_diag_device_session_status`

### `telegram_connections`
Backend-proxy Telegram bot connections with AES-256-GCM encrypted bot tokens (`TARMS_TOKEN_SECRET`).
- `conn_hash TEXT PRIMARY KEY`
- `encrypted_bot_token TEXT NOT NULL DEFAULT ''`
- `chat_id TEXT NOT NULL`
- `chat_id_masked TEXT NOT NULL`
- `bot_id INTEGER NOT NULL DEFAULT 0`
- `bot_username TEXT NOT NULL DEFAULT ''`
- `bot_display_name TEXT NOT NULL DEFAULT ''`
- `chat_title TEXT NOT NULL DEFAULT ''`
- `chat_type TEXT NOT NULL DEFAULT 'private'`
- `created_at_epoch_ms INTEGER NOT NULL`
- `verified_at_epoch_ms INTEGER NOT NULL`
- `revoked INTEGER NOT NULL DEFAULT 0`
- Index: `idx_tg_connections_chat_revoked`

### `processed_telegram_updates`
Telegram `update_id` replay prevention table (persisted across backend restarts).
- `update_key TEXT PRIMARY KEY`
- `processed_at_epoch_ms INTEGER NOT NULL`
- Index: `idx_tg_updates_processed_at`

### `idempotency_records`
Bounded response cache keyed by `pathname:Idempotency-Key` with expiry timestamps.
- `idem_key TEXT PRIMARY KEY`
- `status_code INTEGER NOT NULL`
- `body_json TEXT NOT NULL`
- `expires_at_epoch_ms INTEGER NOT NULL`
- Index: `idx_idempotency_expires`

### `audit_events`
Secret-redacted security and activity log scoped by `device_id` and `session_id`.
- `id TEXT PRIMARY KEY`
- `seq INTEGER NOT NULL`
- `timestamp_epoch_ms INTEGER NOT NULL`
- `category TEXT NOT NULL`
- `severity TEXT NOT NULL`
- `device_id TEXT NOT NULL DEFAULT ''`
- `session_id TEXT NOT NULL DEFAULT ''`
- `title TEXT NOT NULL`
- `detail TEXT NOT NULL`
- Index: `idx_audit_device_time`

---

## 3. Legacy JSON Migration

If `TARMS_DATA_FILE` points to an existing Phase 3 JSON state file and the SQLite database has zero devices and zero Telegram connections, `SqliteStore.maybeImportLegacyJson` imports existing state atomically on first startup.
