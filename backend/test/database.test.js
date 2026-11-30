import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import test from 'node:test';
import { createTarmsBackendApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { createLogger } from '../src/logger.js';
import { sha256Hex } from '../src/security.js';
import { SqliteStore } from '../src/store.js';

function createEcdsaDevice() {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const spkiDer = publicKey.export({ type: 'spki', format: 'der' });
  const digest = crypto.createHash('sha256').update(spkiDer).digest('hex');
  return {
    deviceId: `dev_${digest.slice(0, 24)}`,
    publicKeyBase64: spkiDer.toString('base64'),
    publicKeyFingerprint: digest.slice(0, 32).toUpperCase().match(/.{2}/g).join(':'),
    sign(payloadUtf8) {
      return crypto.sign('sha256', Buffer.from(payloadUtf8, 'utf8'), privateKey).toString('base64');
    },
  };
}

test('SQLite schema migrations, WAL mode, integrity probe, and restart persistence', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-sqlite-test-'));
  const dbPath = path.join(tmpDir, 'tarms.db');
  const legacyPath = path.join(tmpDir, 'legacy.json');

  try {
    // 1. First boot runs migrations and persists device/session/webhook state
    const clockMs = 1_750_100_000_000;
    const config = loadConfig({
      TARMS_DB_FILE: dbPath,
      TARMS_TOKEN_SECRET: 'fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210',
      TELEGRAM_WEBHOOK_SECRET: 'wh_sqlite_secret',
      TELEGRAM_ALLOWED_CHAT_IDS: '900111222',
    });

    const dev = createEcdsaDevice();
    let app1 = createTarmsBackendApp({ config, now: () => clockMs });
    await new Promise((resolve) => app1.server.listen(0, '127.0.0.1', resolve));
    const port1 = app1.server.address().port;

    const regRes = await fetch(`http://127.0.0.1:${port1}/v1/devices/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        requestId: 'sq-r1',
        idempotencyKey: 'sq-reg-1',
        deviceId: dev.deviceId,
        deviceModel: 'Pixel 9',
        androidRelease: '15',
        sdkInt: 35,
        devicePublicKeyBase64: dev.publicKeyBase64,
        publicKeyFingerprint: dev.publicKeyFingerprint,
      }),
    });
    assert.equal(regRes.status, 200);
    const regBody = await regRes.json();
    const devToken = regBody.deviceToken;

    const whRes = await fetch(`http://127.0.0.1:${port1}/v1/telegram/webhook`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Telegram-Bot-Api-Secret-Token': 'wh_sqlite_secret',
      },
      body: JSON.stringify({ update_id: 9001, message: { chat: { id: 900111222 }, text: '/help' } }),
    });
    assert.equal(whRes.status, 200);

    await new Promise((resolve) => app1.server.close(resolve));
    app1.close();

    // Verify raw SQLite tables & migrations directly
    const rawDb = new DatabaseSync(dbPath);
    const migrations = rawDb.prepare('SELECT version, name FROM schema_migrations ORDER BY version ASC').all();
    assert.equal(migrations.length, 3);
    assert.equal(migrations[0].version, '001');
    assert.equal(migrations[1].version, '002');
    assert.equal(migrations[2].version, '003');
    const deviceRows = rawDb.prepare('SELECT device_id, device_model, status FROM devices').all();
    assert.equal(deviceRows.length, 1);
    assert.equal(deviceRows[0].device_id, dev.deviceId);
    const journalRow = rawDb.prepare('PRAGMA journal_mode;').get();
    assert.equal(String(Object.values(journalRow)[0]).toLowerCase(), 'wal');
    rawDb.close();

    // 2. Restart backend against same SQLite file (idempotent re-migration + state preserved)
    const app2 = createTarmsBackendApp({ config, now: () => clockMs + 5_000 });
    await new Promise((resolve) => app2.server.listen(0, '127.0.0.1', resolve));
    const port2 = app2.server.address().port;

    const readyRes = await fetch(`http://127.0.0.1:${port2}/v1/ready`);
    assert.equal(readyRes.status, 200);
    const readyBody = await readyRes.json();
    assert.equal(readyBody.database.driver, 'node:sqlite');
    assert.equal(readyBody.database.migrationsApplied, 3);

    // Persisted device token and server signing public key survive restart
    const authRes = await fetch(`http://127.0.0.1:${port2}/v1/devices/${dev.deviceId}/authorization`, {
      headers: { Authorization: `Bearer ${devToken}` },
    });
    assert.equal(authRes.status, 200);
    const authBody = await authRes.json();
    assert.equal(authBody.registered, true);
    assert.equal(authBody.serverSigningPublicKeyBase64, regBody.serverSigningPublicKeyBase64);

    // Webhook replay protection survives restart
    const replayWh = await fetch(`http://127.0.0.1:${port2}/v1/telegram/webhook`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Telegram-Bot-Api-Secret-Token': 'wh_sqlite_secret',
      },
      body: JSON.stringify({ update_id: 9001, message: { chat: { id: 900111222 }, text: '/help' } }),
    });
    assert.equal(replayWh.status, 409);

    await new Promise((resolve) => app2.server.close(resolve));
    app2.close();

    // 3. Verify legacy JSON migration path on fresh DB
    fs.writeFileSync(
      legacyPath,
      JSON.stringify({
        devices: {
          [dev.deviceId]: {
            deviceId: dev.deviceId,
            deviceModel: 'Migrated Pixel',
            androidRelease: '15',
            sdkInt: 35,
            publicKeyAlgorithm: 'SHA256withECDSA',
            devicePublicKeyBase64: dev.publicKeyBase64,
            publicKeyFingerprint: dev.publicKeyFingerprint,
            appVersion: '1.0.0',
            deviceTokenHash: sha256Hex('tok_migrated'),
            pairedOperatorChatId: '',
            registeredAtEpochMs: clockMs,
            status: 'ACTIVE',
          },
        },
      }),
    );
    const migratedDbPath = path.join(tmpDir, 'migrated.db');
    const migratedStore = new SqliteStore(migratedDbPath, { legacyJsonPath: legacyPath, now: () => clockMs });
    assert.equal(migratedStore.state.devices[dev.deviceId].deviceModel, 'Migrated Pixel');
    migratedStore.close();
  } finally {
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('Structured logger redacts Telegram bot tokens and bearer secrets', () => {
  const lines = [];
  const logger = createLogger({ level: 'debug', sink: (line) => lines.push(line) });
  logger.warn('rejected_auth', {
    detail: 'Bearer st_secret_123 leaked /bot123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi',
  });
  assert.equal(lines.length, 1);
  assert.equal(lines[0].includes('123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi'), false);
  assert.equal(lines[0].includes('st_secret_123'), false);
  assert.ok(lines[0].includes('[REDACTED'));
});
