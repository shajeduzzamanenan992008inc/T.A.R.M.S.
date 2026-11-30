import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import { createTarmsBackendApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { computeTotpCode, sha256Hex } from '../src/security.js';
import { SqliteStore } from '../src/store.js';

function createDeviceIdentity() {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const spkiDer = publicKey.export({ type: 'spki', format: 'der' });
  const digest = crypto.createHash('sha256').update(spkiDer).digest('hex');
  return {
    deviceId: `dev_${digest.slice(0, 24)}`,
    publicKeyBase64: spkiDer.toString('base64'),
    publicKeyFingerprint: digest.slice(0, 32).toUpperCase().match(/.{2}/g).join(':'),
    sign(payload) {
      return crypto.sign('sha256', Buffer.from(payload, 'utf8'), privateKey).toString('base64');
    },
  };
}

async function registerAndPair({ baseUrl, device, operatorChatId, pairingCode = 'AB7C-9D2E', model = 'Pixel 9 Pro', nowMs }) {
  const regRes = await fetch(`${baseUrl}/v1/devices/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      requestId: `req-reg-${device.deviceId}`,
      idempotencyKey: `idem-reg-${device.deviceId}`,
      deviceId: device.deviceId,
      deviceModel: model,
      androidRelease: '15',
      sdkInt: 35,
      devicePublicKeyBase64: device.publicKeyBase64,
      publicKeyFingerprint: device.publicKeyFingerprint,
    }),
  });
  assert.equal(regRes.status, 200);
  const { deviceToken, serverSigningPublicKeyBase64 } = await regRes.json();

  const codeHash = sha256Hex(pairingCode);
  const exp = nowMs + 120_000;
  const initRes = await fetch(`${baseUrl}/v1/pairing/initiate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
    body: JSON.stringify({
      deviceId: device.deviceId,
      pairingCode,
      expiresAtEpochMs: exp,
      deviceSignatureBase64: device.sign(`INITIATE|${device.deviceId}|${codeHash}|${exp}`),
    }),
  });
  assert.equal(initRes.status, 200);

  const verRes = await fetch(`${baseUrl}/v1/pairing/verify`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
    body: JSON.stringify({
      deviceId: device.deviceId,
      pairingCode,
      operatorChatId,
      operatorHint: `Op-${operatorChatId}`,
      clientTimestampEpochMs: nowMs,
      deviceSignatureBase64: device.sign(`VERIFY|${device.deviceId}|${codeHash}|${nowMs}`),
    }),
  });
  assert.equal(verRes.status, 200);
  const pairBody = await verRes.json();

  const sessRes = await fetch(`${baseUrl}/v1/sessions`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
    body: JSON.stringify({
      deviceId: device.deviceId,
      pairingSessionId: pairBody.sessionId,
      requestedScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC', 'GUIDED_SCREEN_SHARE'],
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: nowMs,
      deviceSignatureBase64: device.sign(`SESSION_CREATE|${device.deviceId}|${pairBody.sessionId}|DIAGNOSTICS_READ_ONLY,SESSION_STATUS_SYNC,GUIDED_SCREEN_SHARE|${nowMs}`),
    }),
  });
  assert.equal(sessRes.status, 200);
  const sessBody = await sessRes.json();
  return { deviceToken, sessionId: sessBody.sessionId, sessionToken: sessBody.sessionToken, serverSigningPublicKeyBase64 };
}

test('fleet multi-device management, groups/tags, policy profiles, cascade safety, and cross-operator isolation', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-adv-fleet-'));
  const dbFile = path.join(tmpDir, 'tarms.db');
  const nowMs = 1_760_000_000_000;
  const config = loadConfig({
    TARMS_DB_FILE: dbFile,
    TARMS_TOKEN_SECRET: '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef',
    TELEGRAM_WEBHOOK_SECRET: 'wh_fleet',
    TELEGRAM_ALLOWED_CHAT_IDS: '111000111,222000222',
  });
  const app = createTarmsBackendApp({ config, now: () => nowMs });
  await new Promise((r) => app.server.listen(0, '127.0.0.1', r));
  const baseUrl = `http://127.0.0.1:${app.server.address().port}`;

  try {
    const devA1 = createDeviceIdentity();
    const devA2 = createDeviceIdentity();
    const devB1 = createDeviceIdentity();

    const pA1 = await registerAndPair({ baseUrl, device: devA1, operatorChatId: '111000111', pairingCode: 'AAAA-BBBB', model: 'Pixel 9', nowMs });
    const pA2 = await registerAndPair({ baseUrl, device: devA2, operatorChatId: '111000111', pairingCode: 'CCCC-DDDD', model: 'Galaxy S24', nowMs });
    const pB1 = await registerAndPair({ baseUrl, device: devB1, operatorChatId: '222000222', pairingCode: 'EEEE-FFFF', model: 'OnePlus 13', nowMs });

    // Create group & policy for operator A
    const grpRes = await fetch(`${baseUrl}/v1/groups`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA1.deviceToken}` },
      body: JSON.stringify({ name: 'Field Support Team', description: 'Production handhelds' }),
    });
    assert.equal(grpRes.status, 201);
    const { group } = await grpRes.json();

    const addMemRes = await fetch(`${baseUrl}/v1/groups/${group.groupId}/members`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA1.deviceToken}` },
      body: JSON.stringify({ deviceId: devA2.deviceId }),
    });
    assert.equal(addMemRes.status, 200);

    // Tags and telemetry sample on A2
    const tagRes = await fetch(`${baseUrl}/v1/devices/${devA2.deviceId}/tags`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA2.deviceToken}` },
      body: JSON.stringify({ tags: ['warehouse', 'priority'] }),
    });
    assert.equal(tagRes.status, 200);

    const smpRes = await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA2.deviceToken}` },
      body: JSON.stringify({
        deviceId: devA2.deviceId,
        batteryPercent: 78,
        batteryHealth: 'GOOD',
        batteryTemperatureC: 31.5,
        isCharging: false,
        ramUsedMb: 4200,
        ramTotalMb: 12288,
        storageUsedGb: 45.2,
        storageTotalGb: 256.0,
        networkTransport: 'WIFI',
        networkValidated: true,
        networkMetered: false,
        uptimeMs: 900_000,
        capturedAtEpochMs: nowMs,
      }),
    });
    assert.equal(smpRes.status, 201);

    // Trigger persist() via another audit write and verify child tables were NOT cascade-deleted!
    app.store.recordAudit({ category: 'SYSTEM', severity: 'INFO', title: 'Cascade Safety Probe', detail: 'Verify upsert preserves children' }, nowMs);

    const fleetRes = await fetch(`${baseUrl}/v1/devices?tag=warehouse`, {
      headers: { Authorization: `Bearer ${pA1.deviceToken}` },
    });
    assert.equal(fleetRes.status, 200);
    const fleetBody = await fleetRes.json();
    assert.equal(fleetBody.devices.length, 1);
    assert.equal(fleetBody.devices[0].deviceId, devA2.deviceId);
    assert.equal(fleetBody.devices[0].latestTelemetry.batteryPercent, 78);
    assert.deepEqual(fleetBody.devices[0].groupIds, [group.groupId]);

    // Cross-operator isolation check
    const crossRes = await fetch(`${baseUrl}/v1/telemetry/history?deviceId=${devB1.deviceId}`, {
      headers: { Authorization: `Bearer ${pA1.deviceToken}` },
    });
    assert.equal(crossRes.status, 403);

    // Consented app inventory requires consentGranted === true
    const deniedInv = await fetch(`${baseUrl}/v1/devices/${devA1.deviceId}/app-inventory`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA1.deviceToken}` },
      body: JSON.stringify({ consentGranted: false, apps: [{ packageName: 'com.tarms.app', appName: 'T.A.R.M.S.' }] }),
    });
    assert.equal(deniedInv.status, 403);

    const okInv = await fetch(`${baseUrl}/v1/devices/${devA1.deviceId}/app-inventory`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA1.deviceToken}` },
      body: JSON.stringify({ consentGranted: true, apps: [{ packageName: 'com.tarms.app', appName: 'T.A.R.M.S.', versionName: '1.0', versionCode: 1, isSystemApp: false }] }),
    });
    assert.equal(okInv.status, 200);

    // Genuine network diagnostics upload & read
    const netRes = await fetch(`${baseUrl}/v1/devices/${devA1.deviceId}/network-diagnostics`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pA1.deviceToken}` },
      body: JSON.stringify({
        transport: 'WIFI',
        isValidated: true,
        isMetered: false,
        dnsHostname: 'api.telegram.org',
        dnsResolved: true,
        dnsLatencyMs: 14,
        httpEndpoint: '/v1/health',
        httpStatusCode: 200,
        httpLatencyMs: 28,
        capturedAtEpochMs: nowMs,
      }),
    });
    assert.equal(netRes.status, 201);
  } finally {
    await new Promise((r) => app.server.close(r));
    app.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('interactive Telegram menu cb_<nonce> replay/expiry, command center w/ TOTP 2FA, lockout, and suspicious activity detection', async () => {
  let clockMs = 1_760_100_000_000;
  const telegramCalls = [];
  const config = loadConfig({
    TARMS_DB_FILE: ':memory:',
    TARMS_TOKEN_SECRET: '11223344556677889900aabbccddeeff11223344556677889900aabbccddeeff',
    TELEGRAM_WEBHOOK_SECRET: 'wh_cmd_2fa',
    TELEGRAM_ALLOWED_CHAT_IDS: '333000333,444000444',
  });
  const app = createTarmsBackendApp({
    config,
    now: () => clockMs,
    telegramFetch: async (url, opts) => {
      telegramCalls.push({ url, body: opts?.body ? JSON.parse(opts.body) : null });
      return { ok: true, status: 200, json: { ok: true, result: { message_id: 1 } } };
    },
  });
  await new Promise((r) => app.server.listen(0, '127.0.0.1', r));
  const baseUrl = `http://127.0.0.1:${app.server.address().port}`;

  try {
    const dev = createDeviceIdentity();
    const { deviceToken, sessionId } = await registerAndPair({
      baseUrl,
      device: dev,
      operatorChatId: '333000333',
      pairingCode: '2FA4-7K9M',
      model: 'Pixel 8',
      nowMs: clockMs,
    });

    // 1. Telegram /menu generates cb_<nonce> interactive buttons
    const menuWh = await fetch(`${baseUrl}/v1/telegram/webhook`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Telegram-Bot-Api-Secret-Token': 'wh_cmd_2fa' },
      body: JSON.stringify({ update_id: 5001, message: { chat: { id: 333000333 }, text: '/menu' } }),
    });
    assert.equal(menuWh.status, 200);
    const menuBody = await menuWh.json();
    const firstBtn = menuBody.replyMarkup.inline_keyboard[0][0];
    assert.ok(firstBtn.callback_data.startsWith('cb_'));

    // Cross-operator cannot consume another operator's cb_<nonce>
    const crossCb = await fetch(`${baseUrl}/v1/telegram/webhook`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Telegram-Bot-Api-Secret-Token': 'wh_cmd_2fa' },
      body: JSON.stringify({
        update_id: 5002,
        callback_query: { id: 'cq-cross', from: { id: 444000444 }, message: { chat: { id: 444000444 } }, data: firstBtn.callback_data },
      }),
    });
    assert.equal(crossCb.status, 403);

    // Valid owner consumes cb_<nonce>
    const validCb = await fetch(`${baseUrl}/v1/telegram/webhook`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Telegram-Bot-Api-Secret-Token': 'wh_cmd_2fa' },
      body: JSON.stringify({
        update_id: 5003,
        callback_query: { id: 'cq-ok', from: { id: 333000333 }, message: { chat: { id: 333000333 } }, data: firstBtn.callback_data },
      }),
    });
    assert.equal(validCb.status, 200);

    // Single-use replay blocked (409)
    const replayCb = await fetch(`${baseUrl}/v1/telegram/webhook`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Telegram-Bot-Api-Secret-Token': 'wh_cmd_2fa' },
      body: JSON.stringify({
        update_id: 5004,
        callback_query: { id: 'cq-replay', from: { id: 333000333 }, message: { chat: { id: 333000333 } }, data: firstBtn.callback_data },
      }),
    });
    assert.equal(replayCb.status, 409);

    // 2. Enroll TOTP 2FA & Verify RFC 6238 code
    const enrollRes = await fetch(`${baseUrl}/v1/security/totp/enroll`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({}),
    });
    assert.equal(enrollRes.status, 200);
    const { secretBase32, otpauthUri, backupCodes } = await enrollRes.json();
    assert.ok(otpauthUri.startsWith('otpauth://totp/'));
    assert.equal(backupCodes.length, 8);

    const validTotp = computeTotpCode(secretBase32, clockMs);
    const verTotpRes = await fetch(`${baseUrl}/v1/security/totp/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ code: validTotp }),
    });
    assert.equal(verTotpRes.status, 200);

    // 3. Enqueue HIGH_RISK command -> requires TOTP during authorization -> heartbeat delivery -> device ack COMPLETED
    const enqRes = await fetch(`${baseUrl}/v1/commands`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ deviceId: dev.deviceId, sessionId, commandType: 'SYNC_APP_INVENTORY', source: 'ANDROID', autoAuthorize: true }),
    });
    assert.equal(enqRes.status, 201);
    const { command } = await enqRes.json();
    assert.equal(command.status, 'PENDING');
    assert.equal(command.requiresTotp, true);

    const noTotpAuth = await fetch(`${baseUrl}/v1/commands/${command.commandId}/authorize`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ decision: 'APPROVE', totpCode: '000000' }),
    });
    assert.equal(noTotpAuth.status, 401);

    const freshTotp = computeTotpCode(secretBase32, clockMs);
    const okAuth = await fetch(`${baseUrl}/v1/commands/${command.commandId}/authorize`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ decision: 'APPROVE', totpCode: freshTotp }),
    });
    assert.equal(okAuth.status, 200);
    assert.equal((await okAuth.json()).command.status, 'AUTHORIZED');

    // Heartbeat delivers command -> DELIVERED
    const hbRes = await fetch(`${baseUrl}/v1/sessions/${sessionId}/heartbeat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({
        clientTimestampEpochMs: clockMs,
        deviceSignatureBase64: dev.sign(`HEARTBEAT|${dev.deviceId}|${sessionId}|${clockMs}`),
      }),
    });
    assert.equal(hbRes.status, 200);
    const hbBody = await hbRes.json();
    assert.equal(hbBody.pendingCommands.length, 1);
    assert.equal(hbBody.pendingCommands[0].status, 'DELIVERED');

    // Device acks COMPLETED
    const ackRes = await fetch(`${baseUrl}/v1/commands/${command.commandId}/ack`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ status: 'COMPLETED', resultSummary: 'Synced 24 apps cleanly' }),
    });
    assert.equal(ackRes.status, 200);
    assert.equal((await ackRes.json()).command.status, 'COMPLETED');

    // 4. Test 2FA repeated failures -> lockout + D4 suspicious activity rule alert
    for (let i = 0; i < 5; i += 1) {
      await fetch(`${baseUrl}/v1/security/totp/verify`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
        body: JSON.stringify({ code: '999999' }),
      });
    }
    const lockedRes = await fetch(`${baseUrl}/v1/security/totp/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ code: validTotp }),
    });
    assert.equal(lockedRes.status, 429);

    const secEvRes = await fetch(`${baseUrl}/v1/security/events`, {
      headers: { Authorization: `Bearer ${deviceToken}` },
    });
    const secEvBody = await secEvRes.json();
    assert.ok(secEvBody.events.some((e) => e.ruleId === 'REPEATED_2FA_FAILURES'));
  } finally {
    await new Promise((r) => app.server.close(r));
    app.close();
  }
});

test('automation engine (battery hysteresis, offline grace + recovery, maintenance window non-suppression of security, session expiry), WebRTC signaling + TURN REST creds, signed reports, timeline, and SQLite backup verification', async () => {
  let clockMs = 1_760_200_000_000;
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-adv-auto-'));
  const dbFile = path.join(tmpDir, 'tarms.db');
  const backupDir = path.join(tmpDir, 'backups');
  const config = loadConfig({
    TARMS_DB_FILE: dbFile,
    TARMS_BACKUP_DIR: backupDir,
    TARMS_ADMIN_SECRET: 'adm_super_secret_0123456789',
    TARMS_TOKEN_SECRET: 'fedcba9876543210fedcba9876543210fedcba9876543210fedcba9876543210',
    TELEGRAM_WEBHOOK_SECRET: 'wh_auto',
    TELEGRAM_ALLOWED_CHAT_IDS: '777000777',
    TURN_URLS: 'turn:turn.example.com:3478',
    TURN_SHARED_SECRET: 'turn_hmac_secret',
  });
  const app = createTarmsBackendApp({ config, now: () => clockMs });
  await new Promise((r) => app.server.listen(0, '127.0.0.1', r));
  const baseUrl = `http://127.0.0.1:${app.server.address().port}`;

  try {
    const dev = createDeviceIdentity();
    const { deviceToken, sessionId } = await registerAndPair({
      baseUrl,
      device: dev,
      operatorChatId: '777000777',
      pairingCode: 'AUTM-9922',
      model: 'Pixel 10',
      nowMs: clockMs,
    });

    // Battery alert: charging at 12% MUST NOT trigger low battery alert
    await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ deviceId: dev.deviceId, batteryPercent: 12, isCharging: true, capturedAtEpochMs: clockMs }),
    });
    let alertsRes = await (await fetch(`${baseUrl}/v1/alerts`, { headers: { Authorization: `Bearer ${deviceToken}` } })).json();
    // Lifecycle alerts (pairing/session) exist by design; charging at 12% must raise no
    // battery or offline alert.
    assert.equal(
      alertsRes.alerts.filter((a) => ['LOW_BATTERY', 'DEVICE_OFFLINE'].includes(a.alertType)).length,
      0,
      'charging at 12% must not raise a battery or offline alert',
    );

    // Discharging at 15% triggers ONE LOW_BATTERY alert; repeated 14% is deduplicated
    await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ deviceId: dev.deviceId, batteryPercent: 15, isCharging: false, capturedAtEpochMs: clockMs + 1000 }),
    });
    await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ deviceId: dev.deviceId, batteryPercent: 14, isCharging: false, capturedAtEpochMs: clockMs + 2000 }),
    });
    alertsRes = await (await fetch(`${baseUrl}/v1/alerts`, { headers: { Authorization: `Bearer ${deviceToken}` } })).json();
    assert.equal(alertsRes.alerts.filter((a) => a.alertType === 'LOW_BATTERY' && a.state === 'OPEN').length, 1);

    // Charging/recovery above threshold + hysteresis resolves LOW_BATTERY alert
    await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ deviceId: dev.deviceId, batteryPercent: 26, isCharging: false, capturedAtEpochMs: clockMs + 3000 }),
    });
    alertsRes = await (await fetch(`${baseUrl}/v1/alerts`, { headers: { Authorization: `Bearer ${deviceToken}` } })).json();
    assert.equal(alertsRes.alerts.find((a) => a.alertType === 'LOW_BATTERY').state, 'RESOLVED');

    // WebRTC signaling + TURN REST credentials + timeline
    const iceCfg = await (await fetch(`${baseUrl}/v1/webrtc/ice-config`, { headers: { Authorization: `Bearer ${deviceToken}` } })).json();
    assert.equal(iceCfg.turnConfigured, true);
    assert.ok(iceCfg.iceServers.some((s) => String(s.urls).includes('turn:')));

    const offerRes = await fetch(`${baseUrl}/v1/webrtc/sessions/offer`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ sessionId, consentGranted: true, offerSdp: 'v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n' }),
    });
    assert.equal(offerRes.status, 201);
    const { webrtcSession } = await offerRes.json();

    const ansRes = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}/answer`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ answerSdp: 'v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n' }),
    });
    assert.equal(ansRes.status, 200);

    const iceAddRes = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}/ice`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ senderRole: 'DEVICE', candidate: { sdpMid: '0', candidate: 'candidate:1 1 UDP 2122260223 192.0.2.1 50000 typ host' } }),
    });
    assert.equal(iceAddRes.status, 201);

    // Maintenance window suppresses non-security alerts but NEVER security alerts
    assert.equal(app.automationEngine.isMaintenanceSuppressed('777000777', 'SECURITY_ALERT', clockMs), false);
    await fetch(`${baseUrl}/v1/maintenance-windows`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ name: 'Nightly Patch', startEpochMs: clockMs, endEpochMs: clockMs + 600_000, suppressOfflineAlerts: true }),
    });
    assert.equal(app.automationEngine.isMaintenanceSuppressed('777000777', 'DEVICE_OFFLINE', clockMs + 10_000), true);
    assert.equal(app.automationEngine.isMaintenanceSuppressed('777000777', 'SECURITY_ALERT', clockMs + 10_000), false);

    // Advance beyond offline grace (outside maintenance window) -> triggers DEVICE_OFFLINE and expires session -> closes WebRTC
    clockMs += 2_400_000;
    const tickRes = await (await fetch(`${baseUrl}/v1/automation/tick`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${deviceToken}` },
    })).json();
    assert.ok(tickRes.expiredSessions >= 1);
    assert.ok(tickRes.offlineAlertsRaised >= 1);
    assert.equal(app.store.state.webrtcSessions[webrtcSession.webrtcId].state, 'CLOSED');

    // Signed Canonical Diagnostic Report + cryptographic verification
    const genRepRes = await fetch(`${baseUrl}/v1/reports/generate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ deviceId: dev.deviceId, cadence: 'ON_DEMAND' }),
    });
    assert.equal(genRepRes.status, 201);
    const { report } = await genRepRes.json();

    const verRepRes = await fetch(`${baseUrl}/v1/reports/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({ report }),
    });
    assert.equal(verRepRes.status, 200);
    assert.equal((await verRepRes.json()).valid, true);

    // Unified Session Timeline contains session start, WebRTC events, and expiration
    const tlRes = await (await fetch(`${baseUrl}/v1/sessions/${sessionId}/timeline`, {
      headers: { Authorization: `Bearer ${deviceToken}` },
    })).json();
    assert.ok(tlRes.events.some((e) => e.eventType === 'SESSION_STARTED'));
    assert.ok(tlRes.events.some((e) => e.eventType === 'WEBRTC_OFFER_CREATED'));
    assert.ok(tlRes.events.some((e) => e.eventType === 'SESSION_EXPIRED'));

    // Admin SQLite Backup & PRAGMA integrity_check verification (requires valid admin secret)
    const unauthBkp = await fetch(`${baseUrl}/v1/admin/backup`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{}' });
    assert.equal(unauthBkp.status, 401);

    const bkpRes = await fetch(`${baseUrl}/v1/admin/backup`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Tarms-Admin-Secret': 'adm_super_secret_0123456789' },
      body: JSON.stringify({ filename: 'verified-snapshot.sqlite' }),
    });
    assert.equal(bkpRes.status, 200);
    const bkpBody = await bkpRes.json();
    assert.equal(bkpBody.ok, true);
    assert.equal(bkpBody.integrityStatus, 'OK');
    assert.ok(bkpBody.verifiedTablesCount >= 30);

    const verifyBkpRes = await fetch(`${baseUrl}/v1/admin/backup/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Tarms-Admin-Secret': 'adm_super_secret_0123456789' },
      body: JSON.stringify({ filename: 'verified-snapshot.sqlite' }),
    });
    assert.equal(verifyBkpRes.status, 200);
    assert.equal((await verifyBkpRes.json()).ok, true);
  } finally {
    await new Promise((r) => app.server.close(r));
    app.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});
