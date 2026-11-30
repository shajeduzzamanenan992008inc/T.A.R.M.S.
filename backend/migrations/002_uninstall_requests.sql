-- T.A.R.M.S. Backend Schema Migration 002
-- Adds durable owner-controlled uninstall request tracking (two-step Telegram confirmation,
-- short-lived signed request dispatch, replay protection) and server metadata storage.

CREATE TABLE IF NOT EXISTS uninstall_requests (
  request_id TEXT PRIMARY KEY,
  confirm_id TEXT NOT NULL UNIQUE,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  session_id TEXT NOT NULL REFERENCES sessions(session_id) ON DELETE CASCADE,
  requested_by_chat_id TEXT NOT NULL,
  requested_by_operator TEXT NOT NULL DEFAULT '',
  target_package_name TEXT NOT NULL DEFAULT 'com.tarms.app',
  reason TEXT NOT NULL DEFAULT '',
  nonce TEXT NOT NULL,
  issued_at_epoch_ms INTEGER NOT NULL,
  confirm_expires_at_epoch_ms INTEGER NOT NULL,
  expires_at_epoch_ms INTEGER NOT NULL DEFAULT 0,
  confirmed_at_epoch_ms INTEGER,
  completed_at_epoch_ms INTEGER,
  server_signature_base64 TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL,
  outcome_detail TEXT NOT NULL DEFAULT ''
);

CREATE INDEX IF NOT EXISTS idx_uninstall_confirm_id ON uninstall_requests(confirm_id);
CREATE INDEX IF NOT EXISTS idx_uninstall_device_session_status ON uninstall_requests(device_id, session_id, status);

CREATE TABLE IF NOT EXISTS server_metadata (
  meta_key TEXT PRIMARY KEY,
  meta_value TEXT NOT NULL
);
