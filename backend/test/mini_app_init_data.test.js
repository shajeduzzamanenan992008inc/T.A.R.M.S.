import test from 'node:test';
import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import { verifyTelegramWebAppInitData } from '../src/security.js';

function signInitData(fields, botToken) {
  const entries = Object.entries(fields).sort(([a], [b]) => a.localeCompare(b));
  const dataCheckString = entries.map(([k, v]) => `${k}=${v}`).join('\n');
  const secretKey = crypto.createHmac('sha256', 'WebAppData').update(botToken, 'utf8').digest();
  const hash = crypto.createHmac('sha256', secretKey).update(dataCheckString, 'utf8').digest('hex');
  const params = new URLSearchParams(fields);
  params.set('hash', hash);
  return params.toString();
}

test('verifyTelegramWebAppInitData accepts valid signature and rejects tampered/expired payloads', () => {
  const fakeToken = '123456789:TEST_ONLY_NON_PRODUCTION_TOKEN_VALUE_XYZ';
  const nowMs = 1_700_000_000_000;
  const authDate = String(Math.floor(nowMs / 1000) - 60);
  const valid = signInitData({ auth_date: authDate, user: JSON.stringify({ id: 42, first_name: 'Owner' }) }, fakeToken);

  const ok = verifyTelegramWebAppInitData(valid, fakeToken, { nowMs });
  assert.equal(ok.valid, true);
  assert.equal(ok.user.id, 42);

  const tampered = valid.replace('Owner', 'Evil');
  assert.equal(verifyTelegramWebAppInitData(tampered, fakeToken, { nowMs }).valid, false);

  const expired = signInitData({ auth_date: String(Math.floor(nowMs / 1000) - 100_000), user: '{}' }, fakeToken);
  assert.equal(verifyTelegramWebAppInitData(expired, fakeToken, { nowMs, maxAgeSeconds: 3600 }).valid, false);

  assert.equal(verifyTelegramWebAppInitData('', fakeToken, { nowMs }).valid, false);
});
