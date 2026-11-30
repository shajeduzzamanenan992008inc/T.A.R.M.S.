import crypto from 'node:crypto';
import path from 'node:path';

export const LEGACY_ENV_ALIASES = Object.freeze({
  TARMS_ADMIN_SECRET: ['TARMS_ADMIN_API_SECRET'],
  TELEGRAM_BOT_TOKEN: ['TARMS_TELEGRAM_BOT_TOKEN'],
  TELEGRAM_WEBHOOK_SECRET: ['TARMS_TELEGRAM_WEBHOOK_SECRET'],
  TELEGRAM_POLLING_ENABLED: ['TELEGRAM_ENABLE_POLLING'],
  TURN_URLS: ['TARMS_TURN_URLS'],
  TURN_SHARED_SECRET: ['TARMS_TURN_SHARED_SECRET'],
  STUN_URLS: ['TARMS_STUN_URLS'],
  PUBLIC_BASE_URL: ['TARMS_PUBLIC_BASE_URL'],
});

const PLACEHOLDER_RE = /^(changeme|replace_me|your[-_]|example|placeholder|todo|secret_here|insert_)/i;

function resolveEnv(env, canonicalKey) {
  const canonicalVal = String(env[canonicalKey] ?? '').trim();
  if (canonicalVal.length > 0) {
    return { value: canonicalVal, usedAlias: null, canonicalKey };
  }
  const aliases = LEGACY_ENV_ALIASES[canonicalKey] || [];
  for (const alias of aliases) {
    const aliasVal = String(env[alias] ?? '').trim();
    if (aliasVal.length > 0) {
      return { value: aliasVal, usedAlias: alias, canonicalKey };
    }
  }
  return { value: '', usedAlias: null, canonicalKey };
}

function isLikelyPlaceholder(value) {
  const trimmed = String(value || '').trim();
  if (!trimmed) return false;
  if (PLACEHOLDER_RE.test(trimmed)) return true;
  if (trimmed.startsWith('<') && trimmed.endsWith('>')) return true;
  return false;
}

export function loadConfig(overrides = {}) {
  const env = { ...process.env, ...overrides };
  const nodeEnv = String(env.TARMS_ENV || env.NODE_ENV || 'development').trim().toLowerCase() || 'development';
  const isProduction = nodeEnv === 'production';

  const legacyAliasesUsed = [];
  const take = (canonicalKey) => {
    const res = resolveEnv(env, canonicalKey);
    if (res.usedAlias) {
      legacyAliasesUsed.push({ canonical: canonicalKey, alias: res.usedAlias });
    }
    return res.value;
  };

  const allowedChatsRaw = String(env.TELEGRAM_ALLOWED_CHAT_IDS || '').trim();
  const allowedChatIds = allowedChatsRaw
    ? allowedChatsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    : [];

  const tokenSecret = String(env.TARMS_TOKEN_SECRET || '').trim();
  const hasExplicitTokenSecret = tokenSecret.length >= 16 && !isLikelyPlaceholder(tokenSecret);
  // Fail-closed in production: never silently synthesize an ephemeral signing/encryption key.
  const effectiveSecret = hasExplicitTokenSecret
    ? tokenSecret
    : isProduction
      ? ''
      : crypto.randomBytes(32).toString('hex');

  const rawDbFile = String(env.TARMS_DB_FILE || './data/tarms.db').trim();
  const dbFile = rawDbFile === ':memory:' ? ':memory:' : path.resolve(rawDbFile);
  const rawLegacyFile = String(env.TARMS_DATA_FILE || '').trim();
  const dataFile = rawLegacyFile ? path.resolve(rawLegacyFile) : null;

  const rawBackupDir = String(env.TARMS_BACKUP_DIR || './data/backups').trim();
  const backupDir = path.resolve(rawBackupDir);

  const stunUrlsRaw = take('STUN_URLS');
  const stunUrls = stunUrlsRaw
    ? stunUrlsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    : [];
  const turnUrlsRaw = take('TURN_URLS');
  const turnUrls = turnUrlsRaw
    ? turnUrlsRaw.split(',').map((s) => s.trim()).filter(Boolean)
    : [];

  const portNum = Number(env.PORT || 8443);

  return {
    nodeEnv,
    isProduction,
    port: Number.isFinite(portNum) ? Math.trunc(portNum) : 8443,
    host: String(env.HOST || '127.0.0.1').trim() || '127.0.0.1',
    publicBaseUrl: take('PUBLIC_BASE_URL').replace(/\/+$/, ''),
    dbFile,
    dataFile,
    backupDir,
    logLevel: String(env.TARMS_LOG_LEVEL || 'info').trim().toLowerCase(),
    tokenSecret: effectiveSecret,
    rawTokenSecretLength: tokenSecret.length,
    rawTokenSecretPlaceholder: isLikelyPlaceholder(tokenSecret),
    hasExplicitTokenSecret,
    adminApiSecret: take('TARMS_ADMIN_SECRET'),
    telegramBotToken: take('TELEGRAM_BOT_TOKEN'),
    telegramWebhookSecret: take('TELEGRAM_WEBHOOK_SECRET'),
    allowedChatIds,
    telegramPollingEnabled: (take('TELEGRAM_POLLING_ENABLED') || 'false').toLowerCase() === 'true',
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
    turnSharedSecret: take('TURN_SHARED_SECRET'),
    turnCredentialTtlSec: clampInt(env.TURN_CREDENTIAL_TTL_SEC, 600, 60, 3600),
    lowBatteryDefaultPct: clampInt(env.LOW_BATTERY_THRESHOLD_PCT, 20, 5, 50),
    offlineGraceDefaultMs: clampInt(env.OFFLINE_GRACE_MS, 180_000, 30_000, 3_600_000),
    commandTtlMs: clampInt(env.COMMAND_TTL_MS, 300_000, 30_000, 3_600_000),
    legacyAliasesUsed,
  };
}

export function validateConfig(config) {
  const errors = [];
  const warnings = [];

  for (const item of config.legacyAliasesUsed || []) {
    warnings.push(`Legacy environment alias ${item.alias} is active; migrate to canonical ${item.canonical}.`);
  }

  if (!Number.isInteger(config.port) || config.port < 1 || config.port > 65535) {
    errors.push('PORT must be an integer between 1 and 65535.');
  }

  if (!['error', 'warn', 'info', 'debug'].includes(config.logLevel)) {
    warnings.push('TARMS_LOG_LEVEL is unrecognized; defaulting behavior to info.');
  }

  if (Array.isArray(config.turnUrls) && config.turnUrls.length > 0 && !config.turnSharedSecret) {
    errors.push('TURN_SHARED_SECRET is required whenever TURN_URLS is configured.');
  }

  if (config.isProduction) {
    if (!config.hasExplicitTokenSecret || config.rawTokenSecretPlaceholder || config.tokenSecret.length < 32) {
      errors.push('TARMS_TOKEN_SECRET must be at least 32 characters (non-placeholder) when NODE_ENV=production.');
    }
    if (!config.publicBaseUrl || !config.publicBaseUrl.startsWith('https://')) {
      errors.push('PUBLIC_BASE_URL must be configured as an https:// origin when NODE_ENV=production.');
    }
    if (!Array.isArray(config.allowedChatIds) || config.allowedChatIds.length === 0) {
      errors.push('TELEGRAM_ALLOWED_CHAT_IDS must specify at least one numeric operator chat ID when NODE_ENV=production.');
    } else if (config.allowedChatIds.some((id) => !/^-?\d+$/.test(id))) {
      errors.push('TELEGRAM_ALLOWED_CHAT_IDS entries must be numeric Telegram chat IDs.');
    }
    if (!config.adminApiSecret || config.adminApiSecret.length < 16 || isLikelyPlaceholder(config.adminApiSecret)) {
      errors.push('TARMS_ADMIN_SECRET must be at least 16 characters (non-placeholder) when NODE_ENV=production.');
    }
    if (config.telegramPollingEnabled) {
      if (!config.telegramBotToken || isLikelyPlaceholder(config.telegramBotToken)) {
        errors.push('TELEGRAM_BOT_TOKEN must be configured when TELEGRAM_POLLING_ENABLED=true in production.');
      }
    } else if (!config.telegramWebhookSecret || config.telegramWebhookSecret.length < 16 || isLikelyPlaceholder(config.telegramWebhookSecret)) {
      errors.push('TELEGRAM_WEBHOOK_SECRET must be at least 16 characters when webhook mode is active in production.');
    }
    if (Array.isArray(config.turnUrls) && config.turnUrls.length > 0) {
      if (!config.turnSharedSecret || config.turnSharedSecret.length < 16 || isLikelyPlaceholder(config.turnSharedSecret)) {
        errors.push('TURN_SHARED_SECRET must be at least 16 characters when TURN_URLS is set in production.');
      }
    }
  }

  return {
    ok: errors.length === 0,
    errors,
    warnings,
  };
}

export function assertValidConfig(config) {
  const report = validateConfig(config);
  if (!report.ok) {
    const err = new Error(`Invalid T.A.R.M.S. configuration: ${report.errors.join(' ')}`);
    err.code = 'INVALID_CONFIGURATION';
    err.validationErrors = report.errors;
    throw err;
  }
  return report;
}

function clampInt(raw, fallback, min, max) {
  const n = Number(raw);
  if (!Number.isFinite(n)) return fallback;
  return Math.max(min, Math.min(max, Math.trunc(n)));
}
