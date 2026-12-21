import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import { createTarmsBackendApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { sha256Hex } from '../src/security.js';
import { SqliteStore } from '../src/store.js';
import { TelegramPoller } from '../src/telegramGateway.js';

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

function createFakeTelegramFetch() {
  const sentMessages = [];
  const callbackAnswers = [];
  const fetchFn = async (url, opts = {}) => {
    if (url.endsWith('/getMe')) {
      return { ok: true, status: 200, json: { ok: true, result: { id: 777001, is_bot: true, first_name: 'TARMS Bot', username: 'tarms_prod_bot' } } };
    }
    if (url.includes('/getChat?')) {
      return { ok: true, status: 200, json: { ok: true, result: { id: 900111222, type: 'private', first_name: 'Enan' } } };
    }
    if (url.endsWith('/sendChatAction')) {
      return { ok: true, status: 200, json: { ok: true, result: true } };
    }
    if (url.endsWith('/answerCallbackQuery')) {
      const payload = JSON.parse(opts.body || '{}');
      callbackAnswers.push({ url, payload });
      return { ok: true, status: 200, json: { ok: true, result: true } };
    }
    if (url.endsWith('/sendMessage')) {
      const payload = JSON.parse(opts.body || '{}');
      sentMessages.push(payload);
      return { ok: true, status: 200, json: { ok: true, result: { message_id: sentMessages.length } } };
    }
    return { ok: false, status: 404, json: { ok: false, description: 'Not Found' } };
  };
  return { fetchFn, sentMessages, callbackAnswers };
}

async function startTestBackend(overrides = {}) {
  let clockMs = 1_750_000_000_000;
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-backend-test-'));
  const dbFile = path.join(tmpDir, 'tarms.db');
  const config = loadConfig({
    TARMS_DB_FILE: dbFile,
    TARMS_TOKEN_SECRET: '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef',
    TELEGRAM_WEBHOOK_SECRET: 'wh_secret_123456',
    TELEGRAM_ALLOWED_CHAT_IDS: '900111222',
    PAIRING_MAX_ATTEMPTS: '2',
    PAIRING_LOCKOUT_MS: '60000',
    RATE_LIMIT_MAX_REQUESTS: '200',
    ...overrides,
  });
  const telegram = createFakeTelegramFetch();
  const store = new SqliteStore(config.dbFile, { now: () => clockMs });
  const app = createTarmsBackendApp({
    config,
    store,
    now: () => clockMs,
    telegramFetch: telegram.fetchFn,
  });
  await new Promise((resolve) => app.server.listen(0, '127.0.0.1', resolve));
  const addr = app.server.address();
  const baseUrl = `http://127.0.0.1:${addr.port}`;
  return {
    baseUrl,
    app,
    telegram,
    advanceClock(ms) { clockMs += ms; },
    async req(method, p, body = null, headers = {}) {
      const res = await fetch(`${baseUrl}${p}`, {
        method,
        headers: { 'Content-Type': 'application/json', ...headers },
        body: body !== null ? JSON.stringify(body) : undefined,
      });
      const json = await res.json();
      return { status: res.status, json, headers: res.headers };
    },
    async close() {
      await new Promise((resolve) => app.server.close(resolve));
      app.close();
      fs.rmSync(tmpDir, { recursive: true, force: true });
    },
  };
}

test('full pairing, ECDSA verification, replay guard, lockout, session refresh, heartbeat, diagnostics & screenshare lifecycle', async () => {
  const ctx = await startTestBackend();
  try {
    const dev = createEcdsaDevice();
    const health = await ctx.req('GET', '/v1/health');
    assert.equal(health.status, 200);
    assert.equal(health.json.status, 'OK');

    const ready = await ctx.req('GET', '/v1/ready');
    assert.equal(ready.status, 200);
    assert.equal(ready.json.status, 'READY');
    assert.equal(ready.json.database.integrity, 'ok');
    assert.ok(ready.json.database.migrationsApplied >= 1);

    // Device ID mismatch rejected
    const badReg = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'r0',
      idempotencyKey: 'k0',
      deviceId: 'dev_spoofed',
      devicePublicKeyBase64: dev.publicKeyBase64,
    });
    assert.equal(badReg.status, 400);
    assert.equal(badReg.json.code, 'DEVICE_IDENTITY_MISMATCH');

    // Valid registration + idempotency replay check
    const regPayload = {
      requestId: 'r1',
      idempotencyKey: 'reg-1',
      deviceId: dev.deviceId,
      deviceModel: 'Pixel 9 Pro',
      androidRelease: '15',
      sdkInt: 35,
      devicePublicKeyBase64: dev.publicKeyBase64,
      publicKeyFingerprint: dev.publicKeyFingerprint,
    };
    const reg = await ctx.req('POST', '/v1/devices/register', regPayload, { 'Idempotency-Key': 'reg-1' });
    assert.equal(reg.status, 200);
    assert.equal(reg.json.registered, true);
    const devBearer = `Bearer ${reg.json.deviceToken}`;
    const regDup = await ctx.req('POST', '/v1/devices/register', regPayload, { 'Idempotency-Key': 'reg-1' });
    assert.equal(regDup.json.deviceToken, reg.json.deviceToken);

    // Initiate pairing with ECDSA signature
    const code = 'KLMN-7892';
    const codeHash = sha256Hex(code);
    const expiresAt = 1_750_000_000_000 + 300_000;
    const initSig = dev.sign(`INITIATE|${dev.deviceId}|${codeHash}|${expiresAt}`);
    const initRes = await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'p1',
      deviceId: dev.deviceId,
      pairingCode: code,
      expiresAtEpochMs: expiresAt,
      deviceSignatureBase64: initSig,
    }, { Authorization: devBearer });
    assert.equal(initRes.status, 200);
    assert.equal(initRes.json.accepted, true);

    // Wrong code attempt 1 & attempt 2 -> temporary lockout
    for (const wrong of ['AAAA-2222', 'BBBB-3333']) {
      const ts = 1_750_000_001_000;
      const badSig = dev.sign(`VERIFY|${dev.deviceId}|${sha256Hex(wrong)}|${ts}`);
      const failRes = await ctx.req('POST', '/v1/pairing/verify', {
        requestId: 'v-bad',
        deviceId: dev.deviceId,
        pairingCode: wrong,
        operatorHint: 'Enan',
        clientTimestampEpochMs: ts,
        deviceSignatureBase64: badSig,
      }, { Authorization: devBearer });
      assert.equal(failRes.status, 401);
    }
    const lockedRes = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'v-lock',
      deviceId: dev.deviceId,
      pairingCode: code,
      operatorHint: 'Enan',
      clientTimestampEpochMs: 1_750_000_002_000,
      deviceSignatureBase64: dev.sign(`VERIFY|${dev.deviceId}|${codeHash}|1750000002000`),
    }, { Authorization: devBearer });
    assert.equal(lockedRes.status, 429);
    assert.equal(lockedRes.json.code, 'PAIRING_LOCKED_OUT');

    // Advance past lockout & issue fresh challenge -> verify succeeds
    ctx.advanceClock(70_000);
    const code2 = 'WXYZ-4567';
    const code2Hash = sha256Hex(code2);
    const exp2 = 1_750_000_070_000 + 300_000;
    assert.equal((await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'p2',
      deviceId: dev.deviceId,
      pairingCode: code2,
      expiresAtEpochMs: exp2,
      deviceSignatureBase64: dev.sign(`INITIATE|${dev.deviceId}|${code2Hash}|${exp2}`),
    }, { Authorization: devBearer })).status, 200);

    const vTs = 1_750_000_071_000;
    const verifyRes = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'v-ok',
      deviceId: dev.deviceId,
      pairingCode: code2,
      operatorHint: 'Enan',
      operatorChatId: '900111222',
      clientTimestampEpochMs: vTs,
      deviceSignatureBase64: dev.sign(`VERIFY|${dev.deviceId}|${code2Hash}|${vTs}`),
    }, { Authorization: devBearer });
    assert.equal(verifyRes.status, 200);
    assert.equal(verifyRes.json.authorized, true);
    const { sessionId, refreshToken } = verifyRes.json;
    const sessBearer = `Bearer ${verifyRes.json.sessionToken}`;

    // Single-use replay of code2 rejected
    const replayRes = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'v-replay',
      deviceId: dev.deviceId,
      pairingCode: code2,
      operatorHint: 'Attacker',
      clientTimestampEpochMs: vTs,
      deviceSignatureBase64: dev.sign(`VERIFY|${dev.deviceId}|${code2Hash}|${vTs}`),
    }, { Authorization: devBearer });
    assert.equal(replayRes.status, 409);
    assert.equal(replayRes.json.code, 'PAIRING_CODE_REPLAY');

    // Create active support session (and block duplicate session)
    const scTs = 1_750_000_072_000;
    const scScopes = ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC', 'GUIDED_SCREEN_SHARE'];
    const createSess = await ctx.req('POST', '/v1/sessions', {
      requestId: 's1',
      deviceId: dev.deviceId,
      pairingSessionId: sessionId,
      requestedScopes: scScopes,
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: scTs,
      deviceSignatureBase64: dev.sign(`SESSION_CREATE|${dev.deviceId}|${sessionId}|${scScopes.join(',')}|${scTs}`),
    }, { Authorization: sessBearer });
    assert.equal(createSess.status, 200);
    const activeBearer = `Bearer ${createSess.json.sessionToken}`;

    const dupSess = await ctx.req('POST', '/v1/sessions', {
      requestId: 's-dup',
      deviceId: dev.deviceId,
      pairingSessionId: sessionId,
      requestedScopes: scScopes,
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: scTs,
      deviceSignatureBase64: dev.sign(`SESSION_CREATE|${dev.deviceId}|${sessionId}|${scScopes.join(',')}|${scTs}`),
    }, { Authorization: activeBearer });
    assert.equal(dupSess.status, 409);

    // Refresh short-lived session token
    const refreshed = await ctx.req('POST', '/v1/sessions/refresh', { sessionId, refreshToken });
    assert.equal(refreshed.status, 200);
    const refreshedBearer = `Bearer ${refreshed.json.sessionToken}`;

    // ScreenShare state sync
    const ssRes = await ctx.req('POST', `/v1/sessions/${sessionId}/screenshare`, { active: true }, { Authorization: refreshedBearer });
    assert.equal(ssRes.status, 200);
    assert.equal(ssRes.json.screenShareActive, true);

    // Request diagnostics -> heartbeat receives pending request -> owner-approved upload succeeds -> non-approved rejected
    const diagQueue = await ctx.req('POST', '/v1/diagnostics/request', { sessionId, reason: 'Check battery' }, { Authorization: refreshedBearer });
    assert.equal(diagQueue.status, 200);
    const hbTs = 1_750_000_075_000;
    const hb = await ctx.req('POST', `/v1/sessions/${sessionId}/heartbeat`, {
      requestId: 'hb1',
      deviceId: dev.deviceId,
      sessionId,
      clientTimestampEpochMs: hbTs,
      activeScopes: scScopes,
      deviceSignatureBase64: dev.sign(`HEARTBEAT|${dev.deviceId}|${sessionId}|${hbTs}`),
    }, { Authorization: refreshedBearer });
    assert.equal(hb.status, 200);
    assert.equal(hb.json.pendingDiagnosticRequest.requestId, diagQueue.json.requestId);

    const unapproved = await ctx.req('POST', '/v1/diagnostics/report', {
      requestId: diagQueue.json.requestId,
      deviceId: dev.deviceId,
      sessionId,
      approvedByOwner: false,
      snapshot: { capturedAtEpochMs: hbTs },
    }, { Authorization: refreshedBearer });
    assert.equal(unapproved.status, 403);

    const diagUpload = await ctx.req('POST', '/v1/diagnostics/report', {
      requestId: diagQueue.json.requestId,
      deviceId: dev.deviceId,
      sessionId,
      approvedByOwner: true,
      scope: 'DIAGNOSTICS_READ_ONLY',
      deviceSignatureBase64: dev.sign(`DIAG|${diagQueue.json.requestId}|${dev.deviceId}|${sessionId}|${hbTs}`),
      snapshot: {
        manufacturer: 'Google',
        model: 'Pixel 9 Pro',
        androidRelease: '15',
        sdkInt: 35,
        batteryPercent: 88,
        isCharging: false,
        usedRamMb: 4000,
        totalRamMb: 12000,
        usedStorageGb: 40,
        totalStorageGb: 256,
        networkTransport: 'WIFI',
        capturedAtEpochMs: hbTs,
      },
    }, { Authorization: refreshedBearer });
    assert.equal(diagUpload.status, 200);
    assert.equal(diagUpload.json.accepted, true);

    // Revoke session -> refresh fails closed & heartbeat reports revoked
    const rev = await ctx.req('POST', '/v1/sessions/revoke', { sessionId, reason: 'Owner ended session' }, { Authorization: refreshedBearer });
    assert.equal(rev.status, 200);
    assert.equal(rev.json.revoked, true);
    const refreshAfterRevoke = await ctx.req('POST', '/v1/sessions/refresh', { sessionId, refreshToken: refreshed.json.refreshToken });
    assert.equal(refreshAfterRevoke.status, 403);

    // Unpair idempotency
    const unpair1 = await ctx.req('POST', '/v1/devices/unpair', { deviceId: dev.deviceId, reason: 'Cleanup' }, { Authorization: devBearer, 'Idempotency-Key': 'u1' });
    assert.equal(unpair1.status, 200);
    assert.equal(unpair1.json.unpaired, true);
  } finally {
    await ctx.close();
  }
});

test('Telegram proxy isolation, webhook secret/operator validation, allowlist, cross-device isolation, and /revoke propagation', async () => {
  const ctx = await startTestBackend();
  try {
    // 1. Connect Telegram Bot Proxy -> bot token must NEVER be returned or present in audit events
    const sampleToken = '123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi';
    const tgConn = await ctx.req('POST', '/v1/telegram/connect', {
      botToken: sampleToken,
      chatId: '900111222',
      clientProtocolVersion: '1',
    });
    assert.equal(tgConn.status, 200);
    assert.equal(tgConn.json.verified, true);
    assert.equal(JSON.stringify(tgConn.json).includes(sampleToken), false);

    // Verify active connection succeeds
    const tgVerify = await ctx.req('POST', '/v1/telegram/verify', {
      connectionToken: tgConn.json.connectionToken,
      chatId: '900111222',
      clientProtocolVersion: '1',
    });
    assert.equal(tgVerify.status, 200);

    // Register & pair Device A owned by chat 900111222, and Device B owned by chat 888000111
    const devA = createEcdsaDevice();
    const devB = createEcdsaDevice();
    const regA = await ctx.req('POST', '/v1/devices/register', { requestId: 'ra', idempotencyKey: 'ra', deviceId: devA.deviceId, deviceModel: 'DeviceA', devicePublicKeyBase64: devA.publicKeyBase64 });
    const regB = await ctx.req('POST', '/v1/devices/register', { requestId: 'rb', idempotencyKey: 'rb', deviceId: devB.deviceId, deviceModel: 'DeviceB', devicePublicKeyBase64: devB.publicKeyBase64 });
    const bearA = `Bearer ${regA.json.deviceToken}`;
    const bearB = `Bearer ${regB.json.deviceToken}`;

    const ts = 1_750_000_000_000;
    const codeA = 'ABCD-2345';
    const codeB = 'EFGH-6789';
    await ctx.req('POST', '/v1/pairing/initiate', { requestId: 'pa', deviceId: devA.deviceId, pairingCode: codeA, expiresAtEpochMs: ts + 300_000, deviceSignatureBase64: devA.sign(`INITIATE|${devA.deviceId}|${sha256Hex(codeA)}|${ts + 300_000}`) }, { Authorization: bearA });
    await ctx.req('POST', '/v1/pairing/initiate', { requestId: 'pb', deviceId: devB.deviceId, pairingCode: codeB, expiresAtEpochMs: ts + 300_000, deviceSignatureBase64: devB.sign(`INITIATE|${devB.deviceId}|${sha256Hex(codeB)}|${ts + 300_000}`) }, { Authorization: bearB });

    const verA = await ctx.req('POST', '/v1/pairing/verify', { requestId: 'va', deviceId: devA.deviceId, pairingCode: codeA, operatorHint: 'OpA', operatorChatId: '900111222', clientTimestampEpochMs: ts, deviceSignatureBase64: devA.sign(`VERIFY|${devA.deviceId}|${sha256Hex(codeA)}|${ts}`) }, { Authorization: bearA });
    const verB = await ctx.req('POST', '/v1/pairing/verify', { requestId: 'vb', deviceId: devB.deviceId, pairingCode: codeB, operatorHint: 'OpB', operatorChatId: '888000111', clientTimestampEpochMs: ts, deviceSignatureBase64: devB.sign(`VERIFY|${devB.deviceId}|${sha256Hex(codeB)}|${ts}`) }, { Authorization: bearB });

    await ctx.req('POST', '/v1/sessions', { requestId: 'sa', deviceId: devA.deviceId, pairingSessionId: verA.json.sessionId, requestedScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC'], requestedTimeoutMinutes: 30, clientTimestampEpochMs: ts, deviceSignatureBase64: devA.sign(`SESSION_CREATE|${devA.deviceId}|${verA.json.sessionId}|DIAGNOSTICS_READ_ONLY,SESSION_STATUS_SYNC|${ts}`) }, { Authorization: `Bearer ${verA.json.sessionToken}` });
    await ctx.req('POST', '/v1/sessions', { requestId: 'sb', deviceId: devB.deviceId, pairingSessionId: verB.json.sessionId, requestedScopes: ['DIAGNOSTICS_READ_ONLY'], requestedTimeoutMinutes: 30, clientTimestampEpochMs: ts, deviceSignatureBase64: devB.sign(`SESSION_CREATE|${devB.deviceId}|${verB.json.sessionId}|DIAGNOSTICS_READ_ONLY|${ts}`) }, { Authorization: `Bearer ${verB.json.sessionToken}` });

    // Bad webhook secret rejected
    const badWh = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 1, message: { chat: { id: 900111222 }, text: '/status' } }, { 'X-Telegram-Bot-Api-Secret-Token': 'wrong' });
    assert.equal(badWh.status, 401);

    const whHeaders = { 'X-Telegram-Bot-Api-Secret-Token': 'wh_secret_123456' };

    // Unauthorized chat rejected
    const unauthUser = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 2, message: { chat: { id: 555555555 }, text: '/status' } }, whHeaders);
    assert.equal(unauthUser.status, 403);
    assert.equal(unauthUser.json.code, 'UNAUTHORIZED_OPERATOR');

    // Disallowed command rejected
    const badCmd = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 3, message: { chat: { id: 900111222 }, text: '/shell rm -rf' } }, whHeaders);
    assert.equal(badCmd.status, 400);
    assert.equal(badCmd.json.code, 'COMMAND_NOT_ALLOWED');

    // Cross-device access from OpA to DeviceB rejected
    const crossDev = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 4, message: { chat: { id: 900111222 }, text: `/status ${devB.deviceId}` } }, whHeaders);
    assert.equal(crossDev.status, 403);
    assert.equal(crossDev.json.code, 'CROSS_DEVICE_FORBIDDEN');

    // Duplicate update_id replay rejected
    const dupUpdate = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 4, message: { chat: { id: 900111222 }, text: '/status' } }, whHeaders);
    assert.equal(dupUpdate.status, 409);
    assert.equal(dupUpdate.json.code, 'REPLAYED_UPDATE');

    // Valid /status, /diagnostics, and /revoke on DeviceA
    const okStatus = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 5, message: { chat: { id: 900111222 }, text: `/status ${devA.deviceId}` } }, whHeaders);
    assert.equal(okStatus.status, 200);
    assert.equal(okStatus.json.sessionId, verA.json.sessionId);

    const okDiag = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 6, message: { chat: { id: 900111222 }, text: `/diagnostics ${devA.deviceId}` } }, whHeaders);
    assert.equal(okDiag.status, 200);
    assert.ok(okDiag.json.requestId);

    const okRevoke = await ctx.req('POST', '/v1/telegram/webhook', { update_id: 7, message: { chat: { id: 900111222 }, text: `/revoke ${devA.deviceId}` } }, whHeaders);
    assert.equal(okRevoke.status, 200);

    // Audit events contain zero bot tokens
    const audit = await ctx.req('GET', '/v1/audit/events', null, { Authorization: bearA });
    assert.equal(audit.status, 200);
    assert.equal(JSON.stringify(audit.json).includes(sampleToken), false);
  } finally {
    await ctx.close();
  }
});

test('all 8 Telegram commands, poller offset, disconnect erasure, screenShareActive clear on /revoke, and fail-closed security guards', async () => {
  const ctx = await startTestBackend({ RATE_LIMIT_MAX_REQUESTS: '100' });
  try {
    const dev = createEcdsaDevice();
    const reg = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'reg-all-1',
      idempotencyKey: 'reg-all-1',
      deviceId: dev.deviceId,
      deviceModel: 'Pixel 8',
      androidRelease: '15',
      sdkInt: 35,
      devicePublicKeyBase64: dev.publicKeyBase64,
    });
    assert.equal(reg.status, 200);
    const devBearer = `Bearer ${reg.json.deviceToken}`;

    // Unauthenticated re-registration on an ACTIVE device is rejected (409)
    const hijackReg = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'reg-hijack',
      deviceId: dev.deviceId,
      devicePublicKeyBase64: dev.publicKeyBase64,
    });
    assert.equal(hijackReg.status, 409);
    assert.equal(hijackReg.json.code, 'DEVICE_ALREADY_REGISTERED');

    // Connect Telegram bot
    const tgConn = await ctx.req('POST', '/v1/telegram/connect', {
      botToken: '123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi',
      chatId: '900111222',
    });
    assert.equal(tgConn.status, 200);
    const connToken = tgConn.json.connectionToken;

    // Pair + create session with GUIDED_SCREEN_SHARE + DIAGNOSTICS_READ_ONLY
    const ts = 1_750_000_000_000;
    const code = 'NPQR-5678';
    const exp = ts + 300_000;
    await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'p-cmd',
      deviceId: dev.deviceId,
      pairingCode: code,
      expiresAtEpochMs: exp,
      deviceSignatureBase64: dev.sign(`INITIATE|${dev.deviceId}|${sha256Hex(code)}|${exp}`),
    }, { Authorization: devBearer });

    const ver = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'v-cmd',
      deviceId: dev.deviceId,
      pairingCode: code,
      operatorChatId: '900111222',
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: dev.sign(`VERIFY|${dev.deviceId}|${sha256Hex(code)}|${ts}`),
    }, { Authorization: devBearer });
    const sessionId = ver.json.sessionId;
    const scopes = ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC', 'GUIDED_SCREEN_SHARE'];
    const sess = await ctx.req('POST', '/v1/sessions', {
      requestId: 's-cmd',
      deviceId: dev.deviceId,
      pairingSessionId: sessionId,
      requestedScopes: scopes,
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: dev.sign(`SESSION_CREATE|${dev.deviceId}|${sessionId}|${scopes.join(',')}|${ts}`),
    }, { Authorization: `Bearer ${ver.json.sessionToken}` });
    const sessBearer = `Bearer ${sess.json.sessionToken}`;

    // Turn on screenShareActive + submit diagnostic snapshot + forward gateway event
    await ctx.req('POST', `/v1/sessions/${sessionId}/screenshare`, { active: true }, { Authorization: sessBearer });
    const diagUpload = await ctx.req('POST', '/v1/diagnostics/report', {
      requestId: 'diag_cmd_1',
      deviceId: dev.deviceId,
      sessionId,
      approvedByOwner: true,
      deviceSignatureBase64: dev.sign(`DIAG|diag_cmd_1|${dev.deviceId}|${sessionId}|${ts}`),
      snapshot: {
        manufacturer: 'Google',
        model: 'Pixel 8',
        androidRelease: '15',
        sdkInt: 35,
        batteryPercent: 92,
        isCharging: true,
        usedRamMb: 3500,
        totalRamMb: 8192,
        usedStorageGb: 32,
        totalStorageGb: 128,
        networkTransport: 'WIFI',
        capturedAtEpochMs: ts,
      },
    }, { Authorization: sessBearer });
    assert.equal(diagUpload.status, 200);

    const gwEvent = await ctx.req('POST', '/v1/telegram/gateway/events', {
      deviceId: dev.deviceId,
      sessionId,
      eventType: 'SESSION_STARTED',
      summary: 'Session started cleanly',
    }, { Authorization: sessBearer });
    assert.equal(gwEvent.status, 200);
    assert.equal(gwEvent.json.delivered, true);

    // GET /v1/sessions/:id returns active session status
    const sessStatus = await ctx.req('GET', `/v1/sessions/${sessionId}`, null, { Authorization: sessBearer });
    assert.equal(sessStatus.status, 200);
    assert.equal(sessStatus.json.authorized, true);

    // Verify all 8 allowlisted commands via webhook
    const whHeaders = { 'X-Telegram-Bot-Api-Secret-Token': 'wh_secret_123456' };
    const cmds = [
      [101, '/start'],
      [102, '/help'],
      [103, '/devices'],
      [104, `/status ${dev.deviceId}`],
      [105, `/device_info ${dev.deviceId}`],
      [106, `/diagnostics ${dev.deviceId}`],
      [107, `/session ${dev.deviceId}`],
      [108, `/revoke ${sessionId}`],
    ];
    for (const [updateId, text] of cmds) {
      const r = await ctx.req('POST', '/v1/telegram/webhook', {
        update_id: updateId,
        message: { chat: { id: 900111222 }, text },
      }, whHeaders);
      assert.equal(r.status, 200, `Command ${text} should return 200`);
      assert.equal(r.json.ok, true);
    }

    // Telegram /revoke must also clear screenShareActive
    assert.equal(ctx.app.store.state.sessions[sessionId].revoked, true);
    assert.equal(ctx.app.store.state.sessions[sessionId].screenShareActive, false);

    // Disconnect wipes sealed token and blocks subsequent /v1/telegram/verify
    const disc = await ctx.req('POST', '/v1/telegram/disconnect', { connectionToken: connToken, reason: 'Owner disconnect' });
    assert.equal(disc.status, 200);
    const verifyAfterDisc = await ctx.req('POST', '/v1/telegram/verify', { connectionToken: connToken, chatId: '900111222' });
    assert.equal(verifyAfterDisc.status, 401);

    // Malformed JSON returns 400 INVALID_JSON
    const badJsonRes = await fetch(`${ctx.baseUrl}/v1/devices/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: '{invalid-json',
    });
    assert.equal(badJsonRes.status, 400);
  } finally {
    await ctx.close();
  }
});

test('webhook without configured secret fails closed (503) and sliding window rate limit enforces 429', async () => {
  const ctx = await startTestBackend({
    TELEGRAM_WEBHOOK_SECRET: '',
    RATE_LIMIT_MAX_REQUESTS: '5',
    RATE_LIMIT_WINDOW_MS: '60000',
  });
  try {
    const wh = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 500,
      message: { chat: { id: 900111222 }, text: '/help' },
    });
    assert.equal(wh.status, 503);
    assert.equal(wh.json.code, 'WEBHOOK_SECRET_NOT_CONFIGURED');

    // Trigger rate limit on /v1/health (4 more calls to exceed max=5)
    let hit429 = false;
    for (let i = 0; i < 6; i += 1) {
      const res = await ctx.req('GET', '/v1/health');
      if (res.status === 429) {
        hit429 = true;
        assert.equal(res.json.code, 'RATE_LIMITED');
        break;
      }
    }
    assert.equal(hit429, true);
  } finally {
    await ctx.close();
  }
});

test('TelegramPoller pollOnce processes allowlisted update, advances offset, and replies securely', async () => {
  const sent = [];
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-poller-test-'));
  const store = new SqliteStore(path.join(tmpDir, 'tarms.db'));
  const config = loadConfig({
    TARMS_DB_FILE: path.join(tmpDir, 'tarms.db'),
    TARMS_TOKEN_SECRET: '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef',
    TELEGRAM_BOT_TOKEN: '123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi',
    TELEGRAM_ALLOWED_CHAT_IDS: '900111222',
  });
  const app = createTarmsBackendApp({
    config,
    store,
    telegramFetch: async (url, opts = {}) => {
      if (url.includes('/getUpdates')) {
        return {
          ok: true,
          status: 200,
          json: { ok: true, result: [{ update_id: 77, message: { chat: { id: 900111222 }, text: '/help' } }] },
        };
      }
      if (url.endsWith('/sendMessage')) {
        sent.push(JSON.parse(opts.body || '{}'));
        return { ok: true, status: 200, json: { ok: true, result: { message_id: 1 } } };
      }
      return { ok: false, status: 404, json: { ok: false } };
    },
  });
  try {
    const poller = new TelegramPoller({
      gatewayService: app.gateway,
      botToken: config.telegramBotToken,
    });
    await poller.pollOnce();
    assert.equal(poller.offset, 78);
    assert.equal(sent.length, 1);
    assert.ok(sent[0].text.includes('/devices'));
  } finally {
    app.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('expired pairing code (410), concurrent verification safety, cross-owner gateway isolation, cross-session scope block, and DB failure 503', async () => {
  const ctx = await startTestBackend();
  try {
    // Connect Telegram solely for operator 900111222
    const tgConn = await ctx.req('POST', '/v1/telegram/connect', {
      botToken: '123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi',
      chatId: '900111222',
    });
    assert.equal(tgConn.status, 200);

    const devA = createEcdsaDevice();
    const devB = createEcdsaDevice();
    const regA = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'iso-ra',
      idempotencyKey: 'iso-ra',
      deviceId: devA.deviceId,
      deviceModel: 'DevA',
      devicePublicKeyBase64: devA.publicKeyBase64,
    });
    const regB = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'iso-rb',
      idempotencyKey: 'iso-rb',
      deviceId: devB.deviceId,
      deviceModel: 'DevB',
      devicePublicKeyBase64: devB.publicKeyBase64,
    });
    const bearA = `Bearer ${regA.json.deviceToken}`;
    const bearB = `Bearer ${regB.json.deviceToken}`;

    // Expired pairing code -> 410 PAIRING_CODE_EXPIRED
    const ts0 = 1_750_000_000_000;
    const expCode = 'EXPD-2345';
    const expAt = ts0 + 60_000;
    assert.equal((await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'p-exp',
      deviceId: devA.deviceId,
      pairingCode: expCode,
      expiresAtEpochMs: expAt,
      deviceSignatureBase64: devA.sign(`INITIATE|${devA.deviceId}|${sha256Hex(expCode)}|${expAt}`),
    }, { Authorization: bearA })).status, 200);

    ctx.advanceClock(65_000);
    const tsExp = 1_750_000_065_000;
    const expiredVerify = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'v-exp',
      deviceId: devA.deviceId,
      pairingCode: expCode,
      clientTimestampEpochMs: tsExp,
      deviceSignatureBase64: devA.sign(`VERIFY|${devA.deviceId}|${sha256Hex(expCode)}|${tsExp}`),
    }, { Authorization: bearA });
    assert.equal(expiredVerify.status, 410);
    assert.equal(expiredVerify.json.code, 'PAIRING_CODE_EXPIRED');

    // Concurrent single-use pairing verification on DevA -> exactly one succeeds (200), others fail closed (409)
    const codeA = 'CQNC-4567';
    const expA2 = tsExp + 300_000;
    assert.equal((await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'p-conc',
      deviceId: devA.deviceId,
      pairingCode: codeA,
      expiresAtEpochMs: expA2,
      deviceSignatureBase64: devA.sign(`INITIATE|${devA.deviceId}|${sha256Hex(codeA)}|${expA2}`),
    }, { Authorization: bearA })).status, 200);

    const concPayload = {
      requestId: 'v-conc',
      deviceId: devA.deviceId,
      pairingCode: codeA,
      operatorChatId: '900111222',
      clientTimestampEpochMs: tsExp,
      deviceSignatureBase64: devA.sign(`VERIFY|${devA.deviceId}|${sha256Hex(codeA)}|${tsExp}`),
    };
    const concResults = await Promise.all([
      ctx.req('POST', '/v1/pairing/verify', concPayload, { Authorization: bearA }),
      ctx.req('POST', '/v1/pairing/verify', concPayload, { Authorization: bearA }),
      ctx.req('POST', '/v1/pairing/verify', concPayload, { Authorization: bearA }),
    ]);
    const okCount = concResults.filter((r) => r.status === 200).length;
    const replayCount = concResults.filter((r) => r.status === 409).length;
    assert.equal(okCount, 1);
    assert.equal(replayCount, 2);
    const sessA1 = concResults.find((r) => r.status === 200).json;

    // Pair DevB to different operator chat 888000111 and start session
    const codeB = 'BNDZ-8923';
    assert.equal((await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'p-b2',
      deviceId: devB.deviceId,
      pairingCode: codeB,
      expiresAtEpochMs: expA2,
      deviceSignatureBase64: devB.sign(`INITIATE|${devB.deviceId}|${sha256Hex(codeB)}|${expA2}`),
    }, { Authorization: bearB })).status, 200);
    const verB = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'v-b2',
      deviceId: devB.deviceId,
      pairingCode: codeB,
      operatorChatId: '888000111',
      clientTimestampEpochMs: tsExp,
      deviceSignatureBase64: devB.sign(`VERIFY|${devB.deviceId}|${sha256Hex(codeB)}|${tsExp}`),
    }, { Authorization: bearB });
    const sessB = await ctx.req('POST', '/v1/sessions', {
      requestId: 's-b2',
      deviceId: devB.deviceId,
      pairingSessionId: verB.json.sessionId,
      requestedScopes: ['SESSION_STATUS_SYNC'],
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: tsExp,
      deviceSignatureBase64: devB.sign(`SESSION_CREATE|${devB.deviceId}|${verB.json.sessionId}|SESSION_STATUS_SYNC|${tsExp}`),
    }, { Authorization: `Bearer ${verB.json.sessionToken}` });
    assert.equal(sessB.status, 200);

    // Cross-owner isolation: DevB gateway event MUST NOT dispatch to Operator 900111222's bot connection
    const sentBefore = ctx.telegram.sentMessages.length;
    const gwB = await ctx.req('POST', '/v1/telegram/gateway/events', {
      deviceId: devB.deviceId,
      sessionId: verB.json.sessionId,
      eventType: 'SESSION_STARTED',
      summary: 'Device B private notice',
    }, { Authorization: `Bearer ${sessB.json.sessionToken}` });
    assert.equal(gwB.status, 200);
    assert.equal(gwB.json.dispatchedToTelegram, false);
    assert.equal(ctx.telegram.sentMessages.length, sentBefore);

    // Cross-session isolation on same device: create a 2nd session manually in state and ensure sessA1 token cannot revoke it
    ctx.app.store.state.sessions.sess_other_same_dev = {
      ...ctx.app.store.state.sessions[sessA1.sessionId],
      sessionId: 'sess_other_same_dev',
      sessionTokenHash: sha256Hex('other_sess_tok'),
    };
    ctx.app.store.persist();
    const crossRevoke = await ctx.req('POST', '/v1/sessions/revoke', {
      sessionId: 'sess_other_same_dev',
      reason: 'Cross-session attempt',
    }, { Authorization: `Bearer ${sessA1.sessionToken}` });
    assert.equal(crossRevoke.status, 404);

    // Database readiness failure -> /v1/ready cleanly returns 503 NOT_READY without crashing
    ctx.app.store.close();
    const dbFailReady = await ctx.req('GET', '/v1/ready');
    assert.equal(dbFailReady.status, 503);
    assert.equal(dbFailReady.json.status, 'NOT_READY');
  } finally {
    await ctx.close();
  }
});

test('owner-controlled uninstall two-step Telegram UI flow, server ECDSA signing, heartbeat delivery, unconfirmed launch, and cancellation', async () => {
  const ctx = await startTestBackend();
  try {
    const sampleToken = '123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi';
    assert.equal((await ctx.req('POST', '/v1/telegram/connect', {
      botToken: sampleToken,
      chatId: '900111222',
    })).status, 200);

    const devA = createEcdsaDevice();
    const regA = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'un-reg-1',
      idempotencyKey: 'un-reg-1',
      deviceId: devA.deviceId,
      deviceModel: 'Pixel 9 Pro Fold',
      androidRelease: '15',
      sdkInt: 35,
      devicePublicKeyBase64: devA.publicKeyBase64,
    });
    assert.equal(regA.status, 200);
    assert.ok(regA.json.serverSigningPublicKeyBase64);
    const serverPubKeyDer = Buffer.from(regA.json.serverSigningPublicKeyBase64, 'base64');
    const serverPubKeyObj = crypto.createPublicKey({ key: serverPubKeyDer, format: 'der', type: 'spki' });
    const bearA = `Bearer ${regA.json.deviceToken}`;

    const ts = 1_750_000_000_000;
    const codeA = 'UNST-4567';
    await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'un-p1',
      deviceId: devA.deviceId,
      pairingCode: codeA,
      expiresAtEpochMs: ts + 300_000,
      deviceSignatureBase64: devA.sign(`INITIATE|${devA.deviceId}|${sha256Hex(codeA)}|${ts + 300_000}`),
    }, { Authorization: bearA });

    const verA = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'un-v1',
      deviceId: devA.deviceId,
      pairingCode: codeA,
      operatorChatId: '900111222',
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: devA.sign(`VERIFY|${devA.deviceId}|${sha256Hex(codeA)}|${ts}`),
    }, { Authorization: bearA });
    const sessionId = verA.json.sessionId;
    assert.equal(verA.json.serverSigningPublicKeyBase64, regA.json.serverSigningPublicKeyBase64);

    const sess = await ctx.req('POST', '/v1/sessions', {
      requestId: 'un-s1',
      deviceId: devA.deviceId,
      pairingSessionId: sessionId,
      requestedScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC'],
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: devA.sign(`SESSION_CREATE|${devA.deviceId}|${sessionId}|DIAGNOSTICS_READ_ONLY,SESSION_STATUS_SYNC|${ts}`),
    }, { Authorization: `Bearer ${verA.json.sessionToken}` });
    assert.equal(sess.status, 200);
    const sessBearer = `Bearer ${sess.json.sessionToken}`;
    const whHeaders = { 'X-Telegram-Bot-Api-Secret-Token': 'wh_secret_123456' };

    // /devices includes Uninstall App inline button
    const devsRes = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 901,
      message: { chat: { id: 900111222 }, text: '/devices' },
    }, whHeaders);
    assert.equal(devsRes.status, 200);
    assert.equal(devsRes.json.replyMarkup.inline_keyboard[0][0].text, 'Uninstall App');
    assert.equal(devsRes.json.replyMarkup.inline_keyboard[0][0].callback_data, `uninst:req:${devA.deviceId}`);

    // Step 1 tap opens confirmation dialog with device name, ID, session ID, and Confirm/Cancel buttons (does NOT dispatch yet)
    const step1 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 902,
      callback_query: {
        id: 'cq_step1',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:req:${devA.deviceId}`,
      },
    }, whHeaders);
    assert.equal(step1.status, 200);
    assert.equal(step1.json.stage, 'AWAITING_TELEGRAM_CONFIRM');
    assert.ok(step1.json.replyText.includes('Pixel 9 Pro Fold'));
    assert.ok(step1.json.replyText.includes(devA.deviceId));
    assert.ok(step1.json.replyText.includes(sessionId));
    assert.ok(step1.json.replyText.includes('com.tarms.app'));

    // Heartbeat BEFORE confirmation must NOT receive a pending uninstall request
    const hbBefore = await ctx.req('POST', `/v1/sessions/${sessionId}/heartbeat`, {
      requestId: 'hb-pre',
      deviceId: devA.deviceId,
      sessionId,
      clientTimestampEpochMs: ts + 1000,
      deviceSignatureBase64: devA.sign(`HEARTBEAT|${devA.deviceId}|${sessionId}|${ts + 1000}`),
    }, { Authorization: sessBearer });
    assert.equal(hbBefore.status, 200);
    assert.equal(hbBefore.json.pendingUninstallRequest, null);

    // Cancel in Telegram -> nothing dispatched
    const cancelOp = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 903,
      callback_query: {
        id: 'cq_cancel_op',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:no:${step1.json.confirmId}`,
      },
    }, whHeaders);
    assert.equal(cancelOp.status, 200);
    assert.equal(cancelOp.json.stage, 'CANCELLED_BY_OPERATOR');

    // /uninstall command ALSO requires Step 2 confirmation (never executes on single command)
    const cmdStep1 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 904,
      message: { chat: { id: 900111222 }, text: `/uninstall ${devA.deviceId}` },
    }, whHeaders);
    assert.equal(cmdStep1.status, 200);
    assert.equal(cmdStep1.json.stage, 'AWAITING_TELEGRAM_CONFIRM');

    // Confirm Step 2 -> generates signed short-lived device request
    const step2 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 905,
      callback_query: {
        id: 'cq_yes',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:yes:${cmdStep1.json.confirmId}`,
      },
    }, whHeaders);
    assert.equal(step2.status, 200);
    assert.equal(step2.json.stage, 'PENDING_DEVICE_CONFIRMATION');

    // Duplicate confirm tap rejected (409) & duplicate step-1 while pending rejected (409)
    const dupYes = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 906,
      callback_query: {
        id: 'cq_yes_dup',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:yes:${cmdStep1.json.confirmId}`,
      },
    }, whHeaders);
    assert.equal(dupYes.status, 409);
    assert.equal(dupYes.json.code, 'UNINSTALL_CONFIRM_REPLAY');

    const dupReq = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 907,
      callback_query: {
        id: 'cq_req_dup',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:req:${devA.deviceId}`,
      },
    }, whHeaders);
    assert.equal(dupReq.status, 409);
    assert.equal(dupReq.json.code, 'UNINSTALL_ALREADY_PENDING');

    // Heartbeat receives signed pendingUninstallRequest; signature verifies with pinned server ECDSA public key
    const hbPending = await ctx.req('POST', `/v1/sessions/${sessionId}/heartbeat`, {
      requestId: 'hb-uninst',
      deviceId: devA.deviceId,
      sessionId,
      clientTimestampEpochMs: ts + 2000,
      deviceSignatureBase64: devA.sign(`HEARTBEAT|${devA.deviceId}|${sessionId}|${ts + 2000}`),
    }, { Authorization: sessBearer });
    assert.equal(hbPending.status, 200);
    const pur = hbPending.json.pendingUninstallRequest;
    assert.ok(pur);
    assert.equal(pur.targetPackageName, 'com.tarms.app');
    const canonicalReq = `UNINSTALL_REQ|${pur.requestId}|${pur.deviceId}|${pur.sessionId}|${pur.targetPackageName}|${pur.nonce}|${pur.issuedAtEpochMs}|${pur.expiresAtEpochMs}`;
    assert.equal(
      crypto.verify('sha256', Buffer.from(canonicalReq, 'utf8'), serverPubKeyObj, Buffer.from(pur.serverSignatureBase64, 'base64')),
      true,
    );

    // Device presents system uninstall UI -> reports UNINSTALL_REQUESTED_UNCONFIRMED (honest wording, never claims uninstalled)
    const ackTs = ts + 3000;
    const launchAck = await ctx.req('POST', '/v1/uninstall/ack', {
      requestId: pur.requestId,
      deviceId: devA.deviceId,
      sessionId,
      outcome: 'UNINSTALL_REQUESTED_UNCONFIRMED',
      detail: 'System package installer launched for com.tarms.app',
      clientTimestampEpochMs: ackTs,
      deviceSignatureBase64: devA.sign(`UNINSTALL_ACK|${pur.requestId}|${devA.deviceId}|${sessionId}|UNINSTALL_REQUESTED_UNCONFIRMED|${ackTs}`),
    }, { Authorization: sessBearer });
    assert.equal(launchAck.status, 200);
    assert.equal(launchAck.json.status, 'UNINSTALL_REQUESTED_UNCONFIRMED');
    assert.ok(launchAck.json.message.includes('Uninstall requested — final status unconfirmed'));
    assert.ok(ctx.telegram.sentMessages.some((m) => m.text.includes('Uninstall requested — final status unconfirmed')));

    // User presses Cancel on Android system uninstall dialog and returns to app -> reports CANCELLED_BY_USER
    const cancelTs = ts + 4000;
    const cancelAck = await ctx.req('POST', '/v1/uninstall/ack', {
      requestId: pur.requestId,
      deviceId: devA.deviceId,
      sessionId,
      outcome: 'CANCELLED_BY_USER',
      detail: 'User cancelled Android uninstall prompt',
      clientTimestampEpochMs: cancelTs,
      deviceSignatureBase64: devA.sign(`UNINSTALL_ACK|${pur.requestId}|${devA.deviceId}|${sessionId}|CANCELLED_BY_USER|${cancelTs}`),
    }, { Authorization: sessBearer });
    assert.equal(cancelAck.status, 200);
    assert.equal(cancelAck.json.status, 'CANCELLED_BY_USER');
    assert.ok(ctx.telegram.sentMessages.some((m) => m.text.includes('Uninstall cancelled by user')));

    // Replaying ack after final CANCELLED_BY_USER is rejected (409)
    const replayAck = await ctx.req('POST', '/v1/uninstall/ack', {
      requestId: pur.requestId,
      deviceId: devA.deviceId,
      sessionId,
      outcome: 'UNINSTALL_REQUESTED_UNCONFIRMED',
      clientTimestampEpochMs: cancelTs + 100,
      deviceSignatureBase64: devA.sign(`UNINSTALL_ACK|${pur.requestId}|${devA.deviceId}|${sessionId}|UNINSTALL_REQUESTED_UNCONFIRMED|${cancelTs + 100}`),
    }, { Authorization: sessBearer });
    assert.equal(replayAck.status, 409);
  } finally {
    await ctx.close();
  }
});

test('owner-controlled uninstall rejects unauthorized operators, cross-operator callbacks, stale/revoked sessions, expired requests, and mismatched acks', async () => {
  const ctx = await startTestBackend();
  try {
    await ctx.req('POST', '/v1/telegram/connect', {
      botToken: '123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi',
      chatId: '900111222',
    });

    const devA = createEcdsaDevice();
    const devB = createEcdsaDevice();
    const regA = await ctx.req('POST', '/v1/devices/register', { requestId: 'sec-ra', idempotencyKey: 'sec-ra', deviceId: devA.deviceId, deviceModel: 'DevA', devicePublicKeyBase64: devA.publicKeyBase64 });
    const regB = await ctx.req('POST', '/v1/devices/register', { requestId: 'sec-rb', idempotencyKey: 'sec-rb', deviceId: devB.deviceId, deviceModel: 'DevB', devicePublicKeyBase64: devB.publicKeyBase64 });
    const bearA = `Bearer ${regA.json.deviceToken}`;
    const bearB = `Bearer ${regB.json.deviceToken}`;

    const ts = 1_750_000_000_000;
    const codeA = 'SECA-2345';
    const codeB = 'SECB-6789';
    await ctx.req('POST', '/v1/pairing/initiate', { requestId: 'sp-a', deviceId: devA.deviceId, pairingCode: codeA, expiresAtEpochMs: ts + 600_000, deviceSignatureBase64: devA.sign(`INITIATE|${devA.deviceId}|${sha256Hex(codeA)}|${ts + 600_000}`) }, { Authorization: bearA });
    await ctx.req('POST', '/v1/pairing/initiate', { requestId: 'sp-b', deviceId: devB.deviceId, pairingCode: codeB, expiresAtEpochMs: ts + 600_000, deviceSignatureBase64: devB.sign(`INITIATE|${devB.deviceId}|${sha256Hex(codeB)}|${ts + 600_000}`) }, { Authorization: bearB });
    const verA = await ctx.req('POST', '/v1/pairing/verify', { requestId: 'sv-a', deviceId: devA.deviceId, pairingCode: codeA, operatorChatId: '900111222', clientTimestampEpochMs: ts, deviceSignatureBase64: devA.sign(`VERIFY|${devA.deviceId}|${sha256Hex(codeA)}|${ts}`) }, { Authorization: bearA });
    const verB = await ctx.req('POST', '/v1/pairing/verify', { requestId: 'sv-b', deviceId: devB.deviceId, pairingCode: codeB, operatorChatId: '888000111', clientTimestampEpochMs: ts, deviceSignatureBase64: devB.sign(`VERIFY|${devB.deviceId}|${sha256Hex(codeB)}|${ts}`) }, { Authorization: bearB });
    const sessA = await ctx.req('POST', '/v1/sessions', { requestId: 'ss-a', deviceId: devA.deviceId, pairingSessionId: verA.json.sessionId, requestedScopes: ['SESSION_STATUS_SYNC'], requestedTimeoutMinutes: 30, clientTimestampEpochMs: ts, deviceSignatureBase64: devA.sign(`SESSION_CREATE|${devA.deviceId}|${verA.json.sessionId}|SESSION_STATUS_SYNC|${ts}`) }, { Authorization: `Bearer ${verA.json.sessionToken}` });
    const sessB = await ctx.req('POST', '/v1/sessions', { requestId: 'ss-b', deviceId: devB.deviceId, pairingSessionId: verB.json.sessionId, requestedScopes: ['SESSION_STATUS_SYNC'], requestedTimeoutMinutes: 30, clientTimestampEpochMs: ts, deviceSignatureBase64: devB.sign(`SESSION_CREATE|${devB.deviceId}|${verB.json.sessionId}|SESSION_STATUS_SYNC|${ts}`) }, { Authorization: `Bearer ${verB.json.sessionToken}` });

    const whHeaders = { 'X-Telegram-Bot-Api-Secret-Token': 'wh_secret_123456' };

    // Unauthorized chat callback rejected
    const unauthCb = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 950,
      callback_query: {
        id: 'cq_unauth',
        from: { id: 555555555 },
        message: { chat: { id: 555555555 } },
        data: `uninst:req:${devA.deviceId}`,
      },
    }, whHeaders);
    assert.equal(unauthCb.status, 403);
    assert.equal(unauthCb.json.code, 'UNAUTHORIZED_OPERATOR');

    // OpA initiates uninstall prompt on DevA, attacker chat 555555555 or another operator cannot confirm it
    const p1 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 951,
      callback_query: {
        id: 'cq_p1',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:req:${devA.deviceId}`,
      },
    }, whHeaders);
    assert.equal(p1.status, 200);

    // Mismatched from.id vs message.chat.id blocked (spoofed callback_query)
    const spoofedCb = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 952,
      callback_query: {
        id: 'cq_spoof',
        from: { id: 555555555 },
        message: { chat: { id: 900111222 } },
        data: `uninst:yes:${p1.json.confirmId}`,
      },
    }, whHeaders);
    assert.equal(spoofedCb.status, 403);

    // Expired confirmation prompt rejected (410)
    ctx.advanceClock(95_000);
    const expiredConfirm = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 953,
      callback_query: {
        id: 'cq_exp_conf',
        from: { id: 900111222 },
        message: { chat: { id: 900111222 } },
        data: `uninst:yes:${p1.json.confirmId}`,
      },
    }, whHeaders);
    assert.equal(expiredConfirm.status, 410);
    assert.equal(expiredConfirm.json.code, 'UNINSTALL_CONFIRM_EXPIRED');

    // Fresh Step 1 + confirm -> expire device request after 125s -> late ack returns 410 UNINSTALL_REQUEST_EXPIRED
    const p2 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 954,
      callback_query: { id: 'cq_p2', from: { id: 900111222 }, message: { chat: { id: 900111222 } }, data: `uninst:req:${devA.deviceId}` },
    }, whHeaders);
    const c2 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 955,
      callback_query: { id: 'cq_c2', from: { id: 900111222 }, message: { chat: { id: 900111222 } }, data: `uninst:yes:${p2.json.confirmId}` },
    }, whHeaders);
    assert.equal(c2.status, 200);

    // Wrong device (devB) trying to ack devA's request rejected (403)
    const wrongDevTs = ts + 96_000;
    const wrongDevAck = await ctx.req('POST', '/v1/uninstall/ack', {
      requestId: c2.json.requestId,
      deviceId: devB.deviceId,
      sessionId: verB.json.sessionId,
      outcome: 'UNINSTALL_REQUESTED_UNCONFIRMED',
      clientTimestampEpochMs: wrongDevTs,
      deviceSignatureBase64: devB.sign(`UNINSTALL_ACK|${c2.json.requestId}|${devB.deviceId}|${verB.json.sessionId}|UNINSTALL_REQUESTED_UNCONFIRMED|${wrongDevTs}`),
    }, { Authorization: `Bearer ${sessB.json.sessionToken}` });
    assert.equal(wrongDevAck.status, 403);
    assert.equal(wrongDevAck.json.code, 'DEVICE_OR_SESSION_MISMATCH');

    // Bad ECDSA signature from DevA rejected (401)
    const badSigAck = await ctx.req('POST', '/v1/uninstall/ack', {
      requestId: c2.json.requestId,
      deviceId: devA.deviceId,
      sessionId: verA.json.sessionId,
      outcome: 'UNINSTALL_REQUESTED_UNCONFIRMED',
      clientTimestampEpochMs: wrongDevTs,
      deviceSignatureBase64: devB.sign('tampered'),
    }, { Authorization: `Bearer ${sessA.json.sessionToken}` });
    assert.equal(badSigAck.status, 401);

    // Advance past 120s device TTL -> expired ack returns 410
    ctx.advanceClock(125_000);
    const lateTs = ts + 221_000;
    const lateAck = await ctx.req('POST', '/v1/uninstall/ack', {
      requestId: c2.json.requestId,
      deviceId: devA.deviceId,
      sessionId: verA.json.sessionId,
      outcome: 'UNINSTALL_REQUESTED_UNCONFIRMED',
      clientTimestampEpochMs: lateTs,
      deviceSignatureBase64: devA.sign(`UNINSTALL_ACK|${c2.json.requestId}|${devA.deviceId}|${verA.json.sessionId}|UNINSTALL_REQUESTED_UNCONFIRMED|${lateTs}`),
    }, { Authorization: `Bearer ${sessA.json.sessionToken}` });
    assert.equal(lateAck.status, 410);
    assert.equal(lateAck.json.code, 'UNINSTALL_REQUEST_EXPIRED');

    // Stale/revoked session blocks confirmation at Step 2
    const p3 = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 956,
      callback_query: { id: 'cq_p3', from: { id: 900111222 }, message: { chat: { id: 900111222 } }, data: `uninst:req:${devA.deviceId}` },
    }, whHeaders);
    assert.equal(p3.status, 200);
    await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 957,
      message: { chat: { id: 900111222 }, text: `/revoke ${devA.deviceId}` },
    }, whHeaders);
    const step2AfterRevoke = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 958,
      callback_query: { id: 'cq_c3', from: { id: 900111222 }, message: { chat: { id: 900111222 } }, data: `uninst:yes:${p3.json.confirmId}` },
    }, whHeaders);
    assert.equal(step2AfterRevoke.status, 403);
    assert.equal(step2AfterRevoke.json.code, 'SESSION_STALE_OR_REVOKED');
  } finally {
    await ctx.close();
  }
});

test('non-object JSON payloads, multi-operator callback token routing, and duplicate diagnostic uploads are handled safely', async () => {
  const ctx = await startTestBackend();
  try {
    // Non-object JSON bodies (array / primitive / null) return 400 INVALID_JSON_OBJECT
    for (const badBody of ['[]', 'null', '"hello"', '42']) {
      const badRes = await fetch(`${ctx.baseUrl}/v1/devices/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: badBody,
      });
      const badJson = await badRes.json();
      assert.equal(badRes.status, 400);
      assert.equal(badJson.code, 'INVALID_JSON_OBJECT');
    }

    // Connect two distinct operator bots (Operator A and Operator B)
    const tokenA = '111111111:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA';
    const tokenB = '222222222:BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB';
    await ctx.req('POST', '/v1/telegram/connect', { botToken: tokenA, chatId: '900111222' });
    await ctx.req('POST', '/v1/telegram/connect', { botToken: tokenB, chatId: '888000111' });

    const devB = createEcdsaDevice();
    const regB = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'multi-rb',
      idempotencyKey: 'multi-rb',
      deviceId: devB.deviceId,
      deviceModel: 'Pixel Multi',
      devicePublicKeyBase64: devB.publicKeyBase64,
    });
    const bearB = `Bearer ${regB.json.deviceToken}`;
    const ts = 1_750_000_000_000;
    const codeB = 'MULT-4567';
    await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'multi-pi',
      deviceId: devB.deviceId,
      pairingCode: codeB,
      expiresAtEpochMs: ts + 600_000,
      deviceSignatureBase64: devB.sign(`INITIATE|${devB.deviceId}|${sha256Hex(codeB)}|${ts + 600_000}`),
    }, { Authorization: bearB });
    const verB = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'multi-pv',
      deviceId: devB.deviceId,
      pairingCode: codeB,
      operatorChatId: '888000111',
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: devB.sign(`VERIFY|${devB.deviceId}|${sha256Hex(codeB)}|${ts}`),
    }, { Authorization: bearB });
    const sessB = await ctx.req('POST', '/v1/sessions', {
      requestId: 'multi-sc',
      deviceId: devB.deviceId,
      pairingSessionId: verB.json.sessionId,
      requestedScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC'],
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: devB.sign(`SESSION_CREATE|${devB.deviceId}|${verB.json.sessionId}|DIAGNOSTICS_READ_ONLY,SESSION_STATUS_SYNC|${ts}`),
    }, { Authorization: `Bearer ${verB.json.sessionToken}` });
    const sessBearerB = `Bearer ${sessB.json.sessionToken}`;

    // Operator B callback answers through tokenB, NOT tokenA
    const whHeaders = { 'X-Telegram-Bot-Api-Secret-Token': 'wh_secret_123456' };
    const cbRes = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 991,
      callback_query: {
        id: 'cq_op_b',
        from: { id: 888000111 },
        message: { chat: { id: 888000111 } },
        data: `uninst:req:${devB.deviceId}`,
      },
    }, whHeaders);
    assert.equal(cbRes.status, 200);
    assert.equal(ctx.telegram.callbackAnswers.length, 1);
    assert.ok(ctx.telegram.callbackAnswers[0].url.includes(`/bot${tokenB}/answerCallbackQuery`));

    // Diagnostic request can only be resolved once (second upload returns 409 DIAGNOSTIC_ALREADY_RESOLVED)
    const diagReq = await ctx.req('POST', '/v1/diagnostics/request', {
      sessionId: verB.json.sessionId,
      reason: 'Verify battery',
    }, { Authorization: sessBearerB });
    assert.equal(diagReq.status, 200);
    const snapTs = ts + 1000;
    const diagPayload = {
      requestId: diagReq.json.requestId,
      sessionId: verB.json.sessionId,
      approvedByOwner: true,
      snapshot: { capturedAtEpochMs: snapTs, batteryPercent: 90 },
      deviceSignatureBase64: devB.sign(`DIAG|${diagReq.json.requestId}|${devB.deviceId}|${verB.json.sessionId}|${snapTs}`),
    };
    const firstUpload = await ctx.req('POST', '/v1/diagnostics/report', diagPayload, { Authorization: sessBearerB });
    assert.equal(firstUpload.status, 200);
    const dupUpload = await ctx.req('POST', '/v1/diagnostics/report', diagPayload, { Authorization: sessBearerB });
    assert.equal(dupUpload.status, 409);
    assert.equal(dupUpload.json.code, 'DIAGNOSTIC_ALREADY_RESOLVED');
  } finally {
    await ctx.close();
  }
});

test('Telegram natural-language command enqueues NL_DEVICE_COMMAND, delivers on heartbeat, and forwards device ack while blocking disallowed /shell', async () => {
  const ctx = await startTestBackend({
    TELEGRAM_ALLOWED_CHAT_IDS: '900111222',
    TELEGRAM_WEBHOOK_SECRET: 'wh_nl_secret_1234',
  });
  try {
    const dev = createEcdsaDevice();
    const token = '888777666:NL_TEST_BOT_TOKEN_999888777666555444';
    await ctx.req('POST', '/v1/telegram/connect', {
      botToken: token,
      chatId: '900111222',
      clientProtocolVersion: '1',
    });

    const reg = await ctx.req('POST', '/v1/devices/register', {
      requestId: 'reg-nl-1',
      idempotencyKey: 'reg-nl-1',
      deviceId: dev.deviceId,
      deviceModel: 'Pixel 9 Pro',
      devicePublicKeyBase64: dev.publicKeyBase64,
    });
    assert.equal(reg.status, 200);
    const devBearer = `Bearer ${reg.json.deviceToken}`;
    const ts = 1_750_000_000_000;
    const code = 'ABCD-2345';

    await ctx.req('POST', '/v1/pairing/initiate', {
      requestId: 'init-nl-1',
      deviceId: dev.deviceId,
      pairingCode: code,
      expiresAtEpochMs: ts + 300_000,
      deviceSignatureBase64: dev.sign(`INITIATE|${dev.deviceId}|${sha256Hex(code)}|${ts + 300_000}`),
    }, { Authorization: devBearer });

    const verify = await ctx.req('POST', '/v1/pairing/verify', {
      requestId: 'ver-nl-1',
      deviceId: dev.deviceId,
      pairingCode: code,
      operatorHint: 'Enan',
      operatorChatId: '900111222',
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: dev.sign(`VERIFY|${dev.deviceId}|${sha256Hex(code)}|${ts}`),
    }, { Authorization: devBearer });
    assert.equal(verify.status, 200);

    const sess = await ctx.req('POST', '/v1/sessions', {
      requestId: 'sess-nl-1',
      deviceId: dev.deviceId,
      pairingSessionId: verify.json.sessionId,
      requestedScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC'],
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: ts,
      deviceSignatureBase64: dev.sign(`SESSION_CREATE|${dev.deviceId}|${verify.json.sessionId}|DIAGNOSTICS_READ_ONLY,SESSION_STATUS_SYNC|${ts}`),
    }, { Authorization: `Bearer ${verify.json.sessionToken}` });
    assert.equal(sess.status, 200);
    const sessBearer = `Bearer ${sess.json.sessionToken}`;

    const whHeaders = { 'X-Telegram-Bot-Api-Secret-Token': 'wh_nl_secret_1234' };
    const blocked = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 901,
      message: { chat: { id: 900111222 }, text: '/shell rm -rf /' },
    }, whHeaders);
    assert.equal(blocked.status, 400);
    assert.equal(blocked.json.code, 'COMMAND_NOT_ALLOWED');

    const nlWh = await ctx.req('POST', '/v1/telegram/webhook', {
      update_id: 902,
      message: { chat: { id: 900111222 }, text: 'Volume 50% koro.' },
    }, whHeaders);
    assert.equal(nlWh.status, 200);
    assert.equal(nlWh.json.command, 'NL_DEVICE_COMMAND');
    assert.ok(nlWh.json.commandId);

    const hb = await ctx.req('POST', `/v1/sessions/${verify.json.sessionId}/heartbeat`, {
      requestId: 'hb-nl-1',
      deviceId: dev.deviceId,
      sessionId: verify.json.sessionId,
      clientTimestampEpochMs: ts + 5000,
      activeScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC'],
      deviceSignatureBase64: dev.sign(`HEARTBEAT|${dev.deviceId}|${verify.json.sessionId}|${ts + 5000}`),
    }, { Authorization: sessBearer });
    assert.equal(hb.status, 200);
    assert.equal(hb.json.pendingCommands.length, 1);
    assert.equal(hb.json.pendingCommands[0].commandType, 'NL_DEVICE_COMMAND');
    assert.equal(hb.json.pendingCommands[0].payload.rawText, 'Volume 50% koro.');

    const ack = await ctx.req('POST', `/v1/commands/${nlWh.json.commandId}/ack`, {
      status: 'COMPLETED',
      resultSummary: '[T.A.R.M.S.] SUCCESS · SET_VOLUME\nMedia volume set to 50%.',
    }, { Authorization: sessBearer });
    assert.equal(ack.status, 200);
    assert.equal(ack.json.command.status, 'COMPLETED');
    assert.ok(ctx.telegram.sentMessages.some((m) => m.text?.includes('Media volume set to 50%')));
  } finally {
    await ctx.close();
  }
});



