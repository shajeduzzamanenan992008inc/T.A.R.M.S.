-- T.A.R.M.S. Backend Relational Schema (SQLite 3)
-- Migration 001: Initial schema for devices, pairing challenges, sessions,
-- diagnostics, Telegram gateway connections, audit events, and idempotency cache.

CREATE TABLE IF NOT EXISTS schema_migrations (
  version TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  applied_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS devices (
  device_id TEXT PRIMARY KEY,
  device_model TEXT NOT NULL,
  android_release TEXT NOT NULL,
  sdk_int INTEGER NOT NULL DEFAULT 0,
  public_key_algorithm TEXT NOT NULL,
  device_public_key_base64 TEXT NOT NULL,
  public_key_fingerprint TEXT NOT NULL,
  app_version TEXT NOT NULL,
  device_token_hash TEXT NOT NULL DEFAULT '',
  paired_operator_chat_id TEXT NOT NULL DEFAULT '',
  registered_at_epoch_ms INTEGER NOT NULL,
  status TEXT NOT NULL CHECK (status IN ('ACTIVE', 'UNPAIRED'))
);

CREATE INDEX IF NOT EXISTS idx_devices_token_hash ON devices(device_token_hash);
CREATE INDEX IF NOT EXISTS idx_devices_operator_chat ON devices(paired_operator_chat_id);
CREATE INDEX IF NOT EXISTS idx_devices_status ON devices(status);

CREATE TABLE IF NOT EXISTS pairing_challenges (
  device_id TEXT PRIMARY KEY REFERENCES devices(device_id) ON DELETE CASCADE,
  pairing_request_id TEXT NOT NULL,
  code_hash TEXT NOT NULL,
  expires_at_epoch_ms INTEGER NOT NULL,
  attempts_used INTEGER NOT NULL DEFAULT 0,
  max_attempts INTEGER NOT NULL,
  locked_until_epoch_ms INTEGER NOT NULL DEFAULT 0,
  consumed INTEGER NOT NULL DEFAULT 0,
  issued_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_pairing_challenges_expires ON pairing_challenges(expires_at_epoch_ms);

CREATE TABLE IF NOT EXISTS consumed_code_hashes (
  code_hash TEXT PRIMARY KEY,
  consumed_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS sessions (
  session_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  pairing_session_id TEXT NOT NULL,
  operator_label TEXT NOT NULL,
  operator_chat_id TEXT NOT NULL DEFAULT '',
  session_token_hash TEXT NOT NULL,
  refresh_token_hash TEXT NOT NULL,
  granted_scopes_json TEXT NOT NULL,
  active_scopes_json TEXT NOT NULL,
  started_at_epoch_ms INTEGER NOT NULL,
  expires_at_epoch_ms INTEGER NOT NULL,
  token_expires_at_epoch_ms INTEGER NOT NULL,
  last_heartbeat_epoch_ms INTEGER NOT NULL,
  status TEXT NOT NULL,
  is_session_started INTEGER NOT NULL DEFAULT 0,
  revoked INTEGER NOT NULL DEFAULT 0,
  revocation_reason TEXT NOT NULL DEFAULT '',
  screen_share_active INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sessions_device_status ON sessions(device_id, status);
CREATE INDEX IF NOT EXISTS idx_sessions_token_hash ON sessions(session_token_hash);
CREATE INDEX IF NOT EXISTS idx_sessions_refresh_hash ON sessions(refresh_token_hash);
CREATE INDEX IF NOT EXISTS idx_sessions_expires ON sessions(expires_at_epoch_ms);

CREATE TABLE IF NOT EXISTS diagnostic_requests (
  request_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  session_id TEXT NOT NULL REFERENCES sessions(session_id) ON DELETE CASCADE,
  requested_scope TEXT NOT NULL,
  reason TEXT NOT NULL DEFAULT '',
  requested_by_operator TEXT NOT NULL DEFAULT '',
  issued_at_epoch_ms INTEGER NOT NULL DEFAULT 0,
  expires_at_epoch_ms INTEGER NOT NULL DEFAULT 0,
  completed_at_epoch_ms INTEGER,
  server_authorized INTEGER NOT NULL DEFAULT 1,
  status TEXT NOT NULL,
  snapshot_json TEXT
);

CREATE INDEX IF NOT EXISTS idx_diag_device_session_status ON diagnostic_requests(device_id, session_id, status);

CREATE TABLE IF NOT EXISTS telegram_connections (
  conn_hash TEXT PRIMARY KEY,
  encrypted_bot_token TEXT NOT NULL DEFAULT '',
  chat_id TEXT NOT NULL,
  chat_id_masked TEXT NOT NULL,
  bot_id INTEGER NOT NULL DEFAULT 0,
  bot_username TEXT NOT NULL DEFAULT '',
  bot_display_name TEXT NOT NULL DEFAULT '',
  chat_title TEXT NOT NULL DEFAULT '',
  chat_type TEXT NOT NULL DEFAULT 'private',
  created_at_epoch_ms INTEGER NOT NULL,
  verified_at_epoch_ms INTEGER NOT NULL,
  revoked INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_tg_connections_chat_revoked ON telegram_connections(chat_id, revoked);

CREATE TABLE IF NOT EXISTS processed_telegram_updates (
  update_key TEXT PRIMARY KEY,
  processed_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_tg_updates_processed_at ON processed_telegram_updates(processed_at_epoch_ms);

CREATE TABLE IF NOT EXISTS idempotency_records (
  idem_key TEXT PRIMARY KEY,
  status_code INTEGER NOT NULL,
  body_json TEXT NOT NULL,
  expires_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_idempotency_expires ON idempotency_records(expires_at_epoch_ms);

CREATE TABLE IF NOT EXISTS audit_events (
  id TEXT PRIMARY KEY,
  seq INTEGER NOT NULL,
  timestamp_epoch_ms INTEGER NOT NULL,
  category TEXT NOT NULL,
  severity TEXT NOT NULL,
  device_id TEXT NOT NULL DEFAULT '',
  session_id TEXT NOT NULL DEFAULT '',
  title TEXT NOT NULL,
  detail TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_device_time ON audit_events(device_id, timestamp_epoch_ms DESC, seq DESC);
