-- T.A.R.M.S. Backend Schema Migration 003
-- Advanced Feature Expansion: Multi-device groups/tags, policy profiles, telemetry history,
-- app inventory, network diagnostics, command state machine & callback nonces,
-- alert rules & notification preferences, TOTP 2FA & security challenges,
-- time-limited access grants, maintenance windows, scheduled signed reports,
-- WebRTC signaling, session timeline, suspicious activity events, and backup verification.

CREATE TABLE IF NOT EXISTS device_groups (
  group_id TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  color_hex TEXT NOT NULL DEFAULT '#38BDF8',
  created_at_epoch_ms INTEGER NOT NULL,
  UNIQUE(owner_chat_id, name)
);

CREATE INDEX IF NOT EXISTS idx_device_groups_owner ON device_groups(owner_chat_id);

CREATE TABLE IF NOT EXISTS device_group_members (
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  group_id TEXT NOT NULL REFERENCES device_groups(group_id) ON DELETE CASCADE,
  added_at_epoch_ms INTEGER NOT NULL,
  PRIMARY KEY (device_id, group_id)
);

CREATE TABLE IF NOT EXISTS device_tags (
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  tag TEXT NOT NULL,
  created_at_epoch_ms INTEGER NOT NULL,
  PRIMARY KEY (device_id, tag)
);

CREATE TABLE IF NOT EXISTS device_policies (
  policy_id TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  max_session_minutes INTEGER NOT NULL DEFAULT 30,
  require_biometric INTEGER NOT NULL DEFAULT 0,
  require_totp_sensitive INTEGER NOT NULL DEFAULT 0,
  allow_diagnostics INTEGER NOT NULL DEFAULT 1,
  allow_screen_share INTEGER NOT NULL DEFAULT 1,
  allow_app_inventory INTEGER NOT NULL DEFAULT 0,
  low_battery_threshold_pct INTEGER NOT NULL DEFAULT 20,
  offline_grace_seconds INTEGER NOT NULL DEFAULT 180,
  maintenance_window_id TEXT NOT NULL DEFAULT '',
  updated_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_device_policies_owner ON device_policies(owner_chat_id);

CREATE TABLE IF NOT EXISTS device_policy_assignments (
  device_id TEXT PRIMARY KEY REFERENCES devices(device_id) ON DELETE CASCADE,
  policy_id TEXT NOT NULL REFERENCES device_policies(policy_id) ON DELETE CASCADE,
  assigned_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS device_telemetry_samples (
  sample_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  captured_at_epoch_ms INTEGER NOT NULL,
  battery_percent INTEGER NOT NULL DEFAULT -1,
  battery_health TEXT NOT NULL DEFAULT 'UNKNOWN',
  temperature_celsius REAL,
  is_charging INTEGER NOT NULL DEFAULT 0,
  ram_used_mb INTEGER NOT NULL DEFAULT 0,
  ram_total_mb INTEGER NOT NULL DEFAULT 0,
  storage_used_gb REAL NOT NULL DEFAULT 0,
  storage_total_gb REAL NOT NULL DEFAULT 0,
  network_transport TEXT NOT NULL DEFAULT 'NONE',
  uptime_ms INTEGER NOT NULL DEFAULT 0,
  android_release TEXT NOT NULL DEFAULT 'unknown',
  sdk_int INTEGER NOT NULL DEFAULT 0,
  stale INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_telemetry_device_time ON device_telemetry_samples(device_id, captured_at_epoch_ms DESC);

CREATE TABLE IF NOT EXISTS app_inventories (
  device_id TEXT PRIMARY KEY REFERENCES devices(device_id) ON DELETE CASCADE,
  captured_at_epoch_ms INTEGER NOT NULL,
  consent_granted INTEGER NOT NULL DEFAULT 0,
  apps_json TEXT NOT NULL DEFAULT '[]'
);

CREATE TABLE IF NOT EXISTS network_diagnostics (
  diag_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  captured_at_epoch_ms INTEGER NOT NULL,
  transport TEXT NOT NULL DEFAULT 'NONE',
  is_metered INTEGER NOT NULL DEFAULT 0,
  is_validated INTEGER NOT NULL DEFAULT 0,
  dns_ok INTEGER NOT NULL DEFAULT 0,
  dns_latency_ms INTEGER NOT NULL DEFAULT 0,
  backend_reachable INTEGER NOT NULL DEFAULT 0,
  backend_latency_ms INTEGER NOT NULL DEFAULT 0,
  details_json TEXT NOT NULL DEFAULT '{}'
);

CREATE INDEX IF NOT EXISTS idx_net_diag_device_time ON network_diagnostics(device_id, captured_at_epoch_ms DESC);

CREATE TABLE IF NOT EXISTS commands (
  command_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  session_id TEXT NOT NULL DEFAULT '',
  owner_chat_id TEXT NOT NULL DEFAULT '',
  command_type TEXT NOT NULL,
  source TEXT NOT NULL DEFAULT 'API',
  status TEXT NOT NULL,
  payload_json TEXT NOT NULL DEFAULT '{}',
  requires_approval INTEGER NOT NULL DEFAULT 1,
  requires_totp INTEGER NOT NULL DEFAULT 0,
  requires_biometric INTEGER NOT NULL DEFAULT 0,
  created_at_epoch_ms INTEGER NOT NULL,
  authorized_at_epoch_ms INTEGER,
  delivered_at_epoch_ms INTEGER,
  executed_at_epoch_ms INTEGER,
  expires_at_epoch_ms INTEGER NOT NULL,
  result_summary TEXT NOT NULL DEFAULT '',
  result_json TEXT,
  error_code TEXT NOT NULL DEFAULT ''
);

CREATE INDEX IF NOT EXISTS idx_commands_device_status ON commands(device_id, status, created_at_epoch_ms DESC);
CREATE INDEX IF NOT EXISTS idx_commands_owner_time ON commands(owner_chat_id, created_at_epoch_ms DESC);

CREATE TABLE IF NOT EXISTS telegram_callback_nonces (
  nonce TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL,
  action TEXT NOT NULL,
  payload_json TEXT NOT NULL DEFAULT '{}',
  expires_at_epoch_ms INTEGER NOT NULL,
  consumed_at_epoch_ms INTEGER
);

CREATE INDEX IF NOT EXISTS idx_cb_nonces_expires ON telegram_callback_nonces(expires_at_epoch_ms);

CREATE TABLE IF NOT EXISTS notification_preferences (
  pref_key TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL,
  device_id TEXT NOT NULL DEFAULT '*',
  alert_type TEXT NOT NULL,
  enabled INTEGER NOT NULL DEFAULT 1,
  battery_threshold_pct INTEGER NOT NULL DEFAULT 20,
  hysteresis_pct INTEGER NOT NULL DEFAULT 5,
  offline_grace_ms INTEGER NOT NULL DEFAULT 180000,
  daily_report_enabled INTEGER NOT NULL DEFAULT 0,
  weekly_report_enabled INTEGER NOT NULL DEFAULT 0,
  report_hour_utc INTEGER NOT NULL DEFAULT 8,
  updated_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS alert_events (
  alert_id TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  device_id TEXT REFERENCES devices(device_id) ON DELETE CASCADE,
  alert_type TEXT NOT NULL,
  severity TEXT NOT NULL,
  dedup_key TEXT NOT NULL DEFAULT '',
  title TEXT NOT NULL,
  message TEXT NOT NULL,
  state TEXT NOT NULL DEFAULT 'OPEN',
  dispatched_telegram INTEGER NOT NULL DEFAULT 0,
  retry_count INTEGER NOT NULL DEFAULT 0,
  created_at_epoch_ms INTEGER NOT NULL,
  resolved_at_epoch_ms INTEGER
);

CREATE INDEX IF NOT EXISTS idx_alerts_owner_time ON alert_events(owner_chat_id, created_at_epoch_ms DESC);
CREATE INDEX IF NOT EXISTS idx_alerts_dedup ON alert_events(dedup_key, state);

CREATE TABLE IF NOT EXISTS owner_security_factors (
  owner_chat_id TEXT PRIMARY KEY,
  totp_secret_encrypted TEXT NOT NULL DEFAULT '',
  totp_enabled INTEGER NOT NULL DEFAULT 0,
  totp_verified INTEGER NOT NULL DEFAULT 0,
  backup_codes_hashes_json TEXT NOT NULL DEFAULT '[]',
  failed_attempts INTEGER NOT NULL DEFAULT 0,
  locked_until_epoch_ms INTEGER NOT NULL DEFAULT 0,
  enrolled_at_epoch_ms INTEGER,
  updated_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS security_challenges (
  challenge_id TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL,
  device_id TEXT NOT NULL DEFAULT '',
  action_type TEXT NOT NULL,
  target_id TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'PENDING',
  expires_at_epoch_ms INTEGER NOT NULL,
  verified_at_epoch_ms INTEGER,
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS time_limited_grants (
  grant_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  scopes_json TEXT NOT NULL DEFAULT '[]',
  max_duration_ms INTEGER NOT NULL DEFAULT 900000,
  expires_at_epoch_ms INTEGER NOT NULL,
  revoked INTEGER NOT NULL DEFAULT 0,
  reason TEXT NOT NULL DEFAULT '',
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_grants_device ON time_limited_grants(device_id, expires_at_epoch_ms);

CREATE TABLE IF NOT EXISTS maintenance_windows (
  window_id TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  name TEXT NOT NULL,
  start_epoch_ms INTEGER NOT NULL,
  end_epoch_ms INTEGER NOT NULL,
  suppress_offline_alerts INTEGER NOT NULL DEFAULT 1,
  suppress_battery_alerts INTEGER NOT NULL DEFAULT 0,
  never_suppress_security INTEGER NOT NULL DEFAULT 1,
  active INTEGER NOT NULL DEFAULT 1,
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS scheduled_reports (
  report_id TEXT PRIMARY KEY,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  device_id TEXT NOT NULL DEFAULT '*',
  cadence TEXT NOT NULL,
  next_run_epoch_ms INTEGER NOT NULL,
  last_run_epoch_ms INTEGER,
  enabled INTEGER NOT NULL DEFAULT 1,
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS report_runs (
  run_id TEXT PRIMARY KEY,
  report_id TEXT NOT NULL DEFAULT '',
  owner_chat_id TEXT NOT NULL DEFAULT '',
  device_id TEXT NOT NULL DEFAULT '',
  cadence TEXT NOT NULL DEFAULT 'ON_DEMAND',
  status TEXT NOT NULL,
  summary_json TEXT NOT NULL,
  signed_digest_hex TEXT NOT NULL,
  signature_base64 TEXT NOT NULL,
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_report_runs_device_time ON report_runs(device_id, created_at_epoch_ms DESC);

CREATE TABLE IF NOT EXISTS webrtc_sessions (
  webrtc_id TEXT PRIMARY KEY,
  session_id TEXT NOT NULL REFERENCES sessions(session_id) ON DELETE CASCADE,
  device_id TEXT NOT NULL REFERENCES devices(device_id) ON DELETE CASCADE,
  owner_chat_id TEXT NOT NULL DEFAULT '',
  state TEXT NOT NULL,
  offer_sdp TEXT NOT NULL DEFAULT '',
  answer_sdp TEXT NOT NULL DEFAULT '',
  ice_config_json TEXT NOT NULL DEFAULT '{}',
  turn_configured INTEGER NOT NULL DEFAULT 0,
  created_at_epoch_ms INTEGER NOT NULL,
  updated_at_epoch_ms INTEGER NOT NULL,
  expires_at_epoch_ms INTEGER NOT NULL,
  closed_reason TEXT NOT NULL DEFAULT ''
);

CREATE INDEX IF NOT EXISTS idx_webrtc_session ON webrtc_sessions(session_id, state);

CREATE TABLE IF NOT EXISTS webrtc_ice_candidates (
  candidate_id TEXT PRIMARY KEY,
  webrtc_id TEXT NOT NULL REFERENCES webrtc_sessions(webrtc_id) ON DELETE CASCADE,
  sender_role TEXT NOT NULL,
  candidate_json TEXT NOT NULL,
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS session_timeline_events (
  event_id TEXT PRIMARY KEY,
  session_id TEXT NOT NULL DEFAULT '',
  device_id TEXT NOT NULL DEFAULT '',
  event_type TEXT NOT NULL,
  actor TEXT NOT NULL DEFAULT '',
  summary TEXT NOT NULL,
  metadata_json TEXT NOT NULL DEFAULT '{}',
  timestamp_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_timeline_session ON session_timeline_events(session_id, timestamp_epoch_ms ASC);
CREATE INDEX IF NOT EXISTS idx_timeline_device ON session_timeline_events(device_id, timestamp_epoch_ms DESC);

CREATE TABLE IF NOT EXISTS security_events (
  event_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL DEFAULT '',
  owner_chat_id TEXT NOT NULL DEFAULT '',
  rule_id TEXT NOT NULL,
  severity TEXT NOT NULL,
  title TEXT NOT NULL,
  explanation TEXT NOT NULL,
  evidence_json TEXT NOT NULL DEFAULT '{}',
  acknowledged INTEGER NOT NULL DEFAULT 0,
  created_at_epoch_ms INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_security_events_time ON security_events(created_at_epoch_ms DESC);

CREATE TABLE IF NOT EXISTS backup_verifications (
  backup_id TEXT PRIMARY KEY,
  file_hash_sha256 TEXT NOT NULL,
  size_bytes INTEGER NOT NULL,
  integrity_status TEXT NOT NULL,
  verified_tables_count INTEGER NOT NULL,
  created_at_epoch_ms INTEGER NOT NULL
);
