import crypto from 'node:crypto';

const PAIRING_ALPHABET = '23456789ABCDEFGHJKLMNPQRSTUVWXYZ';
const PAIRING_CODE_REGEX = /^[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{4}-[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{4}$/;
const TELEGRAM_BOT_TOKEN_REGEX = /\d{6,15}:[A-Za-z0-9_-]{20,}/g;
const TELEGRAM_BOT_PATH_REGEX = /\/bot\d{6,}:[A-Za-z0-9_-]+/g;
const BEARER_REGEX = /Bearer\s+[A-Za-z0-9._-]+/gi;
const CHAT_ID_JSON_REGEX = /"chatId"\s*:\s*"[^"]+"/g;

export function sha256Hex(input) {
  return crypto.createHash('sha256').update(input).digest('hex');
}

export function generateOpaqueToken(prefix = 'tok') {
  return `${prefix}_${crypto.randomBytes(24).toString('base64url')}`;
}

export function generatePairingCode() {
  let raw = '';
  for (let i = 0; i < 8; i += 1) {
    raw += PAIRING_ALPHABET[crypto.randomInt(0, PAIRING_ALPHABET.length)];
  }
  return `${raw.slice(0, 4)}-${raw.slice(4, 8)}`;
}

export function isValidPairingCode(code) {
  return PAIRING_CODE_REGEX.test(String(code || '').trim().toUpperCase());
}

export function timingSafeEqualStr(a, b) {
  const bufA = Buffer.from(String(a || ''), 'utf8');
  const bufB = Buffer.from(String(b || ''), 'utf8');
  if (bufA.length === 0 || bufA.length !== bufB.length) {
    return false;
  }
  return crypto.timingSafeEqual(bufA, bufB);
}

export function redactSecrets(input) {
  if (!input || typeof input !== 'string') return '';
  return input
    .replace(TELEGRAM_BOT_PATH_REGEX, '/bot[REDACTED]')
    .replace(TELEGRAM_BOT_TOKEN_REGEX, '[REDACTED_TOKEN]')
    .replace(BEARER_REGEX, 'Bearer [REDACTED]')
    .replace(CHAT_ID_JSON_REGEX, '"chatId":"[REDACTED]"');
}

export function deriveDeviceIdentityFromPublicKeyBase64(publicKeyBase64) {
  const der = Buffer.from(String(publicKeyBase64 || '').trim(), 'base64');
  if (der.length < 32) {
    throw new Error('Invalid ECDSA public key bytes.');
  }
  const keyObj = crypto.createPublicKey({ key: der, format: 'der', type: 'spki' });
  const digest = crypto.createHash('sha256').update(der).digest();
  const hex = digest.toString('hex');
  const fingerprint = Array.from(digest.subarray(0, 16))
    .map((b) => b.toString(16).padStart(2, '0').toUpperCase())
    .join(':');
  return {
    keyObj,
    deviceId: `dev_${hex.slice(0, 24)}`,
    publicKeyFingerprint: fingerprint,
  };
}

export function verifyEcdsaSha256Signature(payloadUtf8, signatureBase64, publicKeyBase64) {
  try {
    const der = Buffer.from(String(publicKeyBase64 || '').trim(), 'base64');
    const sig = Buffer.from(String(signatureBase64 || '').trim(), 'base64');
    if (der.length < 32 || sig.length < 16) return false;
    const keyObj = crypto.createPublicKey({ key: der, format: 'der', type: 'spki' });
    return crypto.verify('sha256', Buffer.from(payloadUtf8, 'utf8'), keyObj, sig);
  } catch {
    return false;
  }
}

export function generateEcdsaSigningKeyPair() {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const publicKeyBase64 = publicKey.export({ type: 'spki', format: 'der' }).toString('base64');
  const privateKeyPem = privateKey.export({ type: 'pkcs8', format: 'pem' }).toString();
  return { publicKey, privateKey, publicKeyBase64, privateKeyPem };
}

export function loadEcdsaSigningKeyPairFromPem(privateKeyPem) {
  const privateKey = crypto.createPrivateKey({ key: String(privateKeyPem || ''), format: 'pem' });
  const publicKey = crypto.createPublicKey(privateKey);
  const publicKeyBase64 = publicKey.export({ type: 'spki', format: 'der' }).toString('base64');
  return { publicKey, privateKey, publicKeyBase64, privateKeyPem: String(privateKeyPem) };
}

export function signPayloadEcdsaSha256(payloadUtf8, privateKey) {
  return crypto.sign('sha256', Buffer.from(String(payloadUtf8), 'utf8'), privateKey).toString('base64');
}

export function encryptSecretString(plaintext, secretMaterial) {
  const key = crypto.createHash('sha256').update(secretMaterial, 'utf8').digest();
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', key, iv);
  const encrypted = Buffer.concat([cipher.update(plaintext, 'utf8'), cipher.final()]);
  const tag = cipher.getAuthTag();
  return Buffer.concat([Buffer.from([1]), iv, tag, encrypted]).toString('base64');
}

export function decryptSecretString(sealedBase64, secretMaterial) {
  try {
    const raw = Buffer.from(String(sealedBase64 || ''), 'base64');
    if (raw.length < 1 + 12 + 16) return null;
    if (raw[0] !== 1) return null;
    const iv = raw.subarray(1, 13);
    const tag = raw.subarray(13, 29);
    const ciphertext = raw.subarray(29);
    const key = crypto.createHash('sha256').update(secretMaterial, 'utf8').digest();
    const decipher = crypto.createDecipheriv('aes-256-gcm', key, iv);
    decipher.setAuthTag(tag);
    return Buffer.concat([decipher.update(ciphertext), decipher.final()]).toString('utf8');
  } catch {
    return null;
  }
}

export function maskChatId(chatId) {
  const s = String(chatId || '').trim();
  if (s.length <= 4) return '••••';
  return `${s.slice(0, 3)}••••${s.slice(-2)}`;
}

export class SlidingWindowRateLimiter {
  constructor(windowMs, maxRequests) {
    this.windowMs = windowMs;
    this.maxRequests = maxRequests;
    this.buckets = new Map();
  }

  allow(key, nowMs) {
    const k = String(key || 'anonymous');
    const cutoff = nowMs - this.windowMs;
    const existing = (this.buckets.get(k) || []).filter((ts) => ts > cutoff);
    if (existing.length >= this.maxRequests) {
      this.buckets.set(k, existing);
      return false;
    }
    existing.push(nowMs);
    this.buckets.set(k, existing);
    return true;
  }
}

const BASE32_ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';

export function base32Encode(buf) {
  let bits = 0;
  let value = 0;
  let out = '';
  for (const byte of buf) {
    value = (value << 8) | byte;
    bits += 8;
    while (bits >= 5) {
      out += BASE32_ALPHABET[(value >>> (bits - 5)) & 31];
      bits -= 5;
    }
  }
  if (bits > 0) {
    out += BASE32_ALPHABET[(value << (5 - bits)) & 31];
  }
  return out;
}

export function base32Decode(str) {
  const cleaned = String(str || '').toUpperCase().replace(/[^A-Z2-7]/g, '');
  let bits = 0;
  let value = 0;
  const bytes = [];
  for (const ch of cleaned) {
    const idx = BASE32_ALPHABET.indexOf(ch);
    if (idx === -1) continue;
    value = (value << 5) | idx;
    bits += 5;
    if (bits >= 8) {
      bytes.push((value >>> (bits - 8)) & 0xff);
      bits -= 8;
    }
  }
  return Buffer.from(bytes);
}

export function generateTotpSecretBase32(bytes = 20) {
  return base32Encode(crypto.randomBytes(bytes));
}

export function buildOtpAuthUri({ secretBase32, accountLabel, issuer = 'T.A.R.M.S.' }) {
  const encIssuer = encodeURIComponent(issuer);
  const encLabel = encodeURIComponent(`${issuer}:${accountLabel}`);
  return `otpauth://totp/${encLabel}?secret=${encodeURIComponent(secretBase32)}&issuer=${encIssuer}&algorithm=SHA1&digits=6&period=30`;
}

export function computeTotpCode(secretBase32, nowMs = Date.now(), stepOffset = 0, periodSec = 30, digits = 6) {
  const key = base32Decode(secretBase32);
  const counter = Math.floor(nowMs / 1000 / periodSec) + stepOffset;
  const buf = Buffer.alloc(8);
  buf.writeBigUInt64BE(BigInt(counter), 0);
  const hmac = crypto.createHmac('sha1', key).update(buf).digest();
  const offset = hmac[hmac.length - 1] & 0x0f;
  const binary =
    ((hmac[offset] & 0x7f) << 24) |
    ((hmac[offset + 1] & 0xff) << 16) |
    ((hmac[offset + 2] & 0xff) << 8) |
    (hmac[offset + 3] & 0xff);
  const otp = binary % 10 ** digits;
  return String(otp).padStart(digits, '0');
}

export function verifyTotpCode(secretBase32, candidateCode, nowMs = Date.now(), windowSteps = 1) {
  const normalized = String(candidateCode || '').replace(/\s+/g, '');
  if (!/^\d{6}$/.test(normalized) || !secretBase32) return false;
  for (let step = -windowSteps; step <= windowSteps; step += 1) {
    const expected = computeTotpCode(secretBase32, nowMs, step);
    if (timingSafeEqualStr(normalized, expected)) {
      return true;
    }
  }
  return false;
}

export function generateBackupCodes(count = 6) {
  const codes = [];
  for (let i = 0; i < count; i += 1) {
    codes.push(crypto.randomBytes(4).toString('hex').toUpperCase());
  }
  return codes;
}

export function generateTurnRestCredentials({
  turnUrls = [],
  stunUrls = [],
  turnSharedSecret = '',
  subject = 'tarms',
  nowMs = Date.now(),
  ttlSec = 600,
}) {
  const iceServers = [];
  if (Array.isArray(stunUrls) && stunUrls.length > 0) {
    iceServers.push({ urls: stunUrls });
  }
  const hasTurn = Array.isArray(turnUrls) && turnUrls.length > 0 && Boolean(turnSharedSecret);
  let expiresAtEpochMs = nowMs + ttlSec * 1000;
  if (hasTurn) {
    const expiryEpochSec = Math.floor(nowMs / 1000) + ttlSec;
    expiresAtEpochMs = expiryEpochSec * 1000;
    const username = `${expiryEpochSec}:${String(subject || 'tarms').replace(/:/g, '_')}`;
    const credential = crypto.createHmac('sha256', turnSharedSecret).update(username).digest('base64');
    iceServers.push({
      urls: turnUrls,
      username,
      credential,
    });
  }
  return {
    turnConfigured: hasTurn,
    stunConfigured: Array.isArray(stunUrls) && stunUrls.length > 0,
    ttlSeconds: ttlSec,
    expiresAtEpochMs,
    iceServers,
  };
}

export function canonicalJsonStringify(value) {
  if (value === null || typeof value !== 'object') {
    return JSON.stringify(value);
  }
  if (Array.isArray(value)) {
    return `[${value.map((item) => canonicalJsonStringify(item)).join(',')}]`;
  }
  const keys = Object.keys(value).sort();
  return `{${keys
    .filter((k) => value[k] !== undefined)
    .map((k) => `${JSON.stringify(k)}:${canonicalJsonStringify(value[k])}`)
    .join(',')}}`;
}

/**
 * Verifies Telegram Mini App `initData` strictly per Telegram Bot API documentation:
 * secret_key = HMAC_SHA256("WebAppData", bot_token)
 * calculated_hash = HMAC_SHA256(secret_key, data_check_string).hex
 * Always uses constant-time comparison and checks auth_date freshness.
 */
export function verifyTelegramWebAppInitData(initData, botToken, { nowMs = Date.now(), maxAgeSeconds = 86_400 } = {}) {
  const raw = String(initData || '').trim();
  const token = String(botToken || '').trim();
  if (!raw || !token) {
    return { valid: false, reason: 'MISSING_INIT_DATA_OR_TOKEN' };
  }
  const params = new URLSearchParams(raw);
  const hash = params.get('hash');
  if (!hash || !/^[a-fA-F0-9]{64}$/.test(hash)) {
    return { valid: false, reason: 'INVALID_HASH_FORMAT' };
  }
  params.delete('hash');

  const pairs = [];
  for (const [k, v] of params.entries()) {
    pairs.push(`${k}=${v}`);
  }
  pairs.sort();
  const dataCheckString = pairs.join('\n');

  const secretKey = crypto.createHmac('sha256', 'WebAppData').update(token, 'utf8').digest();
  const expectedHash = crypto.createHmac('sha256', secretKey).update(dataCheckString, 'utf8').digest('hex');

  if (!timingSafeEqualStr(hash.toLowerCase(), expectedHash.toLowerCase())) {
    return { valid: false, reason: 'SIGNATURE_MISMATCH' };
  }

  const authDateSec = Number(params.get('auth_date') || 0);
  if (!Number.isFinite(authDateSec) || authDateSec <= 0) {
    return { valid: false, reason: 'MISSING_AUTH_DATE' };
  }
  const ageSec = Math.floor(nowMs / 1000) - authDateSec;
  if (ageSec > maxAgeSeconds || ageSec < -300) {
    return { valid: false, reason: 'AUTH_DATE_EXPIRED' };
  }

  let user = null;
  const userJson = params.get('user');
  if (userJson) {
    try {
      user = JSON.parse(userJson);
    } catch {
      return { valid: false, reason: 'INVALID_USER_JSON' };
    }
  }
  return { valid: true, user, authDateSec };
}
