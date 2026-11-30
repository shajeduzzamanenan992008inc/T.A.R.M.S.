import crypto from 'node:crypto';
import path from 'node:path';

export function loadConfig(overrides = {}) {
  const env = { ...process.env, ...overrides };
  const allowedChatsRaw = String(env.TELEGRAM_ALLOWED_CHAT_IDS || '').trim();
  const allowedChatIds = allowedChatsRaw
    ? allowedChatsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    : [];

  const tokenSecret = String(env.TARMS_TOKEN_SECRET || '').trim();
  const effectiveSecret =
    tokenSecret.length >= 16
      ? tokenSecret
      : crypto.randomBytes(32).toString('hex');

  const rawDbFile = String(env.TARMS_DB_FILE || './data/tarms.db').trim();
  const dbFile = rawDbFile === ':memory:' ? ':memory:' : path.resolve(rawDbFile);
  const rawLegacyFile = String(env.TARMS_DATA_FILE || '').trim();
  const dataFile = rawLegacyFile ? path.resolve(rawLegacyFile) : null;

  const rawBackupDir = String(env.TARMS_BACKUP_DIR || './data/backups').trim();
  const backupDir = path.resolve(rawBackupDir);
  const stunUrlsRaw = String(env.STUN_URLS || '').trim();
  const stunUrls = stunUrlsRaw
    ? stunUrlsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    : [];
  const turnUrlsRaw = String(env.TURN_URLS || '').trim();
  const turnUrls = turnUrlsRaw
    ? turnUrlsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    : [];

  return {
    port: Number(env.PORT || 8443),
    host: String(env.HOST || '127.0.0.1'),
    publicBaseUrl: String(env.PUBLIC_BASE_URL || '').trim().replace(/\/+$/, ''),
    dbFile,
    dataFile,
    backupDir,
    logLevel: String(env.TARMS_LOG_LEVEL || 'info').trim().toLowerCase(),
    tokenSecret: effectiveSecret,
    hasExplicitTokenSecret: tokenSecret.length >= 16,
    adminApiSecret: String(env.TARMS_ADMIN_SECRET || '').trim(),
    telegramBotToken: String(env.TELEGRAM_BOT_TOKEN || '').trim(),
    telegramWebhookSecret: String(env.TELEGRAM_WEBHOOK_SECRET || '').trim(),
    allowedChatIds,
    telegramPollingEnabled: String(env.TELEGRAM_POLLING_ENABLED || 'false').toLowerCase() === 'true',
    pairingTtlMs: clampInt(env.PAIRING_TTL_MS, 300_000, 60_000, 900_000),
    pairingMaxAttempts: clampInt(env.PAIRING_MAX_ATTEMPTS, 3, 1, 10),
    pairingLockoutMs: clampInt(env.PAIRING_LOCKOUT_MS, 60_000, 5_000, 600_000),
    sessionTtlMs: clampInt(env.SESSION_TTL_MS, 1_800_000, 60_000, 7_200_000),
    accessTokenTtlMs: clampInt(env.ACCESS_TOKEN_TTL_MS, 900_000, 60_000, 3_600_000),
    rateLimitWindowMs: clampInt(env.RATE_LIMIT_WINDOW_MS, 60_000, 1_000, 300_000),
    rateLimitMaxRequests: clampInt(env.RATE_LIMIT_MAX_REQUESTS, 120, 5, 10_000),
    maxBodyBytes: clampInt(env.MAX_BODY_BYTES, 65_536, 1024, 1_048_576),
    trustProxy: String(env.TRUST_PROXY || 'true').toLowerCase() === 'true',
    stunUrls,
    turnUrls,
    turnSharedSecret: String(env.TURN_SHARED_SECRET || '').trim(),
    turnCredentialTtlSec: clampInt(env.TURN_CREDENTIAL_TTL_SEC, 600, 60, 3600),
    lowBatteryDefaultPct: clampInt(env.LOW_BATTERY_THRESHOLD_PCT, 20, 5, 50),
    offlineGraceDefaultMs: clampInt(env.OFFLINE_GRACE_MS, 180_000, 30_000, 3_600_000),
    commandTtlMs: clampInt(env.COMMAND_TTL_MS, 300_000, 30_000, 3_600_000),
  };
}

function clampInt(raw, fallback, min, max) {
  const n = Number(raw);
  if (!Number.isFinite(n)) return fallback;
  return Math.max(min, Math.min(max, Math.trunc(n)));
}
