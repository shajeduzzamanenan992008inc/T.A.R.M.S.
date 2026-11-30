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
