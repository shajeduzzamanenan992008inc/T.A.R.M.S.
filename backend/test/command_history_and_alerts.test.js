import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import test from 'node:test';
import { createTarmsBackendApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { sha256Hex } from '../src/security.js';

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

function startBackend({ nowMs, allowedChatIds = '111000111,222000222' }) {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-cmdhist-'));
  const config = loadConfig({
    TARMS_DB_FILE: path.join(tmpDir, 'tarms.db'),
    TARMS_TOKEN_SECRET: '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef',
    TELEGRAM_WEBHOOK_SECRET: 'wh_hist',
    TELEGRAM_ALLOWED_CHAT_IDS: allowedChatIds,
  });
  const app = createTarmsBackendApp({ config, now: () => nowMs });
  return { app, tmpDir };
}

async function listen(app) {
  await new Promise((r) => app.server.listen(0, '127.0.0.1', r));
  return `http://127.0.0.1:${app.server.address().port}`;
}

async function pairDevice({ baseUrl, device, operatorChatId, pairingCode, model = 'Pixel 9 Pro', nowMs }) {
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
  const { deviceToken } = await regRes.json();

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
  const paired = await verRes.json();

  return { deviceToken, sessionId: paired.sessionId, sessionToken: paired.sessionToken };
}

async function startSession({ baseUrl, device, deviceToken, sessionId, nowMs }) {
  const scopes = ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC', 'GUIDED_SCREEN_SHARE'];
  const res = await fetch(`${baseUrl}/v1/sessions`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
    body: JSON.stringify({
      deviceId: device.deviceId,
      pairingSessionId: sessionId,
      requestedScopes: scopes,
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: nowMs,
      deviceSignatureBase64: device.sign(`SESSION_CREATE|${device.deviceId}|${sessionId}|${scopes.join(',')}|${nowMs}`),
    }),
  });
  assert.equal(res.status, 200);
  const body = await res.json();
  return { sessionToken: body.sessionToken, sessionId: body.sessionId };
}

async function postJson(url, token, payload) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify(payload),
  });
  return { status: res.status, body: await res.json() };
}

async function getJson(url, token) {
  const res = await fetch(url, { headers: { Authorization: `Bearer ${token}` } });
  return { status: res.status, body: await res.json() };
}

test('command history supports type/status/time filters, pagination, owner isolation and secret-safe projection', async () => {
  const nowMs = 1_760_000_000_000;
  const { app } = startBackend({ nowMs });
  const baseUrl = await listen(app);

  try {
    const devA = createDeviceIdentity();
    const devB = createDeviceIdentity();
    const pairedA = await pairDevice({ baseUrl, device: devA, operatorChatId: '111000111', pairingCode: 'AAAA-BBBB', nowMs });
    const pairedB = await pairDevice({ baseUrl, device: devB, operatorChatId: '222000222', pairingCode: 'CCCC-DDDD', nowMs });

    const enqueue = (commandType, autoAuthorize) =>
      postJson(`${baseUrl}/v1/commands`, pairedA.deviceToken, { deviceId: devA.deviceId, commandType, autoAuthorize });

    const telemetryCmd = await enqueue('REFRESH_TELEMETRY', true);
    assert.equal(telemetryCmd.status, 201);
    assert.equal((await enqueue('RUN_NETWORK_DIAGNOSTICS', false)).status, 201);
    const reportCmd = await enqueue('GENERATE_SIGNED_REPORT', false);
    assert.equal(reportCmd.status, 201);

    const all = await getJson(`${baseUrl}/v1/commands`, pairedA.deviceToken);
    assert.equal(all.status, 200);
    assert.equal(all.body.total, 3);
    assert.equal(all.body.returned, 3);
    assert.equal(all.body.limit, 50);
    for (const entry of all.body.commands) {
      assert.equal(Object.hasOwn(entry, 'result'), false, 'raw result must be omitted by default');
      assert.equal(typeof entry.resultSummary, 'string');
      assert.equal(entry.deviceId, devA.deviceId);
    }

    const byType = await getJson(`${baseUrl}/v1/commands?commandType=run_network_diagnostics`, pairedA.deviceToken);
    assert.equal(byType.body.total, 1);
    assert.equal(byType.body.commands[0].commandType, 'RUN_NETWORK_DIAGNOSTICS');
    assert.equal(byType.body.filters.commandType, 'RUN_NETWORK_DIAGNOSTICS');

    const pending = await getJson(`${baseUrl}/v1/commands?status=pending&limit=1`, pairedA.deviceToken);
    assert.equal(pending.body.total, 2);
    assert.equal(pending.body.returned, 1);
    assert.equal(pending.body.commands[0].status, 'PENDING');

    const sortedNewestFirst = all.body.commands.every(
      (c, i, arr) => i === 0 || arr[i - 1].createdAtEpochMs >= c.createdAtEpochMs,
    );
    assert.equal(sortedNewestFirst, true);

    const future = await getJson(`${baseUrl}/v1/commands?fromEpochMs=${nowMs + 1}`, pairedA.deviceToken);
    assert.equal(future.body.total, 0);

    const includeResult = await getJson(`${baseUrl}/v1/commands?includeResult=true&limit=1`, pairedA.deviceToken);
    assert.equal(Object.hasOwn(includeResult.body.commands[0], 'result'), true);

    // Secrets inside a stored result summary are redacted by the history projection.
    const secretSummary =
      'uploaded to https://api.telegram.org/bot123456789:AAHsecretTOKENvalue0000000000/sendMessage with Bearer abc.def-123';
    const ack = await postJson(
      `${baseUrl}/v1/commands/${telemetryCmd.body.command.commandId}/ack`,
      pairedA.deviceToken,
      { status: 'COMPLETED', resultSummary: secretSummary },
    );
    assert.equal(ack.status, 200);
    const redacted = await getJson(`${baseUrl}/v1/commands?commandType=REFRESH_TELEMETRY`, pairedA.deviceToken);
    const ackedEntry = redacted.body.commands.find((c) => c.commandId === telemetryCmd.body.command.commandId);
    assert.equal(ackedEntry.status, 'COMPLETED');
    assert.equal(ackedEntry.resultSummary.includes('AAHsecretTOKENvalue0000000000'), false, 'bot token must be redacted');
    assert.equal(ackedEntry.resultSummary.includes('abc.def-123'), false, 'bearer token must be redacted');
    assert.equal(ackedEntry.resultSummary.includes('/bot[REDACTED]'), true, 'telegram bot path must be redacted');

    // Offset-based pagination lets the client load incrementally without refetching everything.
    const page1 = await getJson(`${baseUrl}/v1/commands?limit=2&offset=0`, pairedA.deviceToken);
    assert.equal(page1.body.returned, 2);
    assert.equal(page1.body.offset, 0);
    assert.equal(page1.body.hasMore, true);
    const page2 = await getJson(`${baseUrl}/v1/commands?limit=2&offset=2`, pairedA.deviceToken);
    assert.equal(page2.body.returned, 1);
    assert.equal(page2.body.offset, 2);
    assert.equal(page2.body.hasMore, false);
    const ids = new Set([...page1.body.commands, ...page2.body.commands].map((c) => c.commandId));
    assert.equal(ids.size, 3, 'paginated pages must not overlap');

    const otherOwner = await getJson(`${baseUrl}/v1/commands`, pairedB.deviceToken);
    assert.equal(otherOwner.body.total, 0, 'other operators must not see foreign command history');

    const foreignDevice = await getJson(`${baseUrl}/v1/commands?deviceId=${devA.deviceId}`, pairedB.deviceToken);
    assert.equal(foreignDevice.body.total, 0);
  } finally {
    await new Promise((r) => app.server.close(r));
  }
});

test('DEVICE_RECOVERED alerts honour disabled notification preferences', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'tarms-recovered-'));
  const dbFile = path.join(tmpDir, 'tarms.db');
  let clockMs = 1_760_000_000_000;
  const config = loadConfig({
    TARMS_DB_FILE: dbFile,
    TARMS_TOKEN_SECRET: '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef',
    TELEGRAM_WEBHOOK_SECRET: 'wh_recovered',
    TELEGRAM_ALLOWED_CHAT_IDS: '111000111,222000222',
  });
  const app = createTarmsBackendApp({ config, now: () => clockMs });
  const baseUrl = await listen(app);

  try {
    const muted = createDeviceIdentity();
    const audible = createDeviceIdentity();
    const pairedMuted = await pairDevice({ baseUrl, device: muted, operatorChatId: '111000111', pairingCode: 'RECV-AAAA', model: 'Pixel 9', nowMs: clockMs });
    // A different owner proves the preference is scoped, not global.
    const pairedAudible = await pairDevice({ baseUrl, device: audible, operatorChatId: '222000222', pairingCode: 'RECV-BBBB', model: 'Pixel 10', nowMs: clockMs });

    const uploadTelemetry = (token, deviceId) =>
      postJson(`${baseUrl}/v1/telemetry/samples`, token, {
        deviceId,
        batteryPercent: 80,
        isCharging: false,
        capturedAtEpochMs: clockMs,
      });

    await uploadTelemetry(pairedMuted.deviceToken, muted.deviceId);
    await uploadTelemetry(pairedAudible.deviceToken, audible.deviceId);

    // Disable DEVICE_RECOVERED for one device only.
    const prefRes = await fetch(`${baseUrl}/v1/notification-preferences`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pairedMuted.deviceToken}` },
      body: JSON.stringify({ alertType: 'DEVICE_RECOVERED', enabled: false }),
    });
    assert.equal(prefRes.status, 200);

    // Move past the offline grace window and run the scheduler tick.
    clockMs += 600_000;
    const tick = await postJson(`${baseUrl}/v1/automation/tick`, pairedMuted.deviceToken, {});
    assert.equal(tick.status, 200);

    const alertsFor = async (token, deviceId) => {
      const res = await getJson(`${baseUrl}/v1/alerts`, token);
      return res.body.alerts.filter((a) => a.deviceId === deviceId);
    };

    const offlineMuted = await alertsFor(pairedMuted.deviceToken, muted.deviceId);
    assert.equal(offlineMuted.filter((a) => a.alertType === 'DEVICE_OFFLINE').length, 1);

    // Device reports again: the offline alert resolves, but the muted preference suppresses recovery.
    const recoveredAt = clockMs;
    await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pairedMuted.deviceToken}` },
      body: JSON.stringify({ deviceId: muted.deviceId, batteryPercent: 81, isCharging: false, capturedAtEpochMs: recoveredAt }),
    });
    await fetch(`${baseUrl}/v1/telemetry/samples`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pairedAudible.deviceToken}` },
      body: JSON.stringify({ deviceId: audible.deviceId, batteryPercent: 81, isCharging: false, capturedAtEpochMs: recoveredAt }),
    });

    const mutedAlerts = await alertsFor(pairedMuted.deviceToken, muted.deviceId);
    assert.equal(
      mutedAlerts.filter((a) => a.alertType === 'DEVICE_RECOVERED').length,
      0,
      'disabled DEVICE_RECOVERED preference must suppress the backend alert',
    );
    assert.equal(mutedAlerts.find((a) => a.alertType === 'DEVICE_OFFLINE').state, 'RESOLVED');

    const audibleAlerts = await alertsFor(pairedAudible.deviceToken, audible.deviceId);
    assert.equal(
      audibleAlerts.filter((a) => a.alertType === 'DEVICE_RECOVERED').length,
      1,
      'default preferences must still emit DEVICE_RECOVERED',
    );
  } finally {
    await new Promise((r) => app.server.close(r));
  }
});

test('lifecycle alerts cover pairing, session start, revocation, diagnostics and command failures with preference and dedup handling', async () => {
  const nowMs = 1_760_000_000_000;
  const { app } = startBackend({ nowMs });
  const baseUrl = await listen(app);

  try {
    const devA = createDeviceIdentity();
    const devMuted = createDeviceIdentity();
    const devFail = createDeviceIdentity();

    const pairedA = await pairDevice({ baseUrl, device: devA, operatorChatId: '111000111', pairingCode: 'ALRT-AAAA', model: 'Pixel 9', nowMs });
    const pairedMuted = await pairDevice({ baseUrl, device: devMuted, operatorChatId: '111000111', pairingCode: 'ALRT-CCCC', model: 'Galaxy S24', nowMs });
    const pairedFail = await pairDevice({ baseUrl, device: devFail, operatorChatId: '111000111', pairingCode: 'ALRT-DDDD', model: 'OnePlus 13', nowMs });

    const alertsFor = async (token, deviceId) => {
      const res = await getJson(`${baseUrl}/v1/alerts`, token);
      assert.equal(res.status, 200);
      return res.body.alerts.filter((a) => a.deviceId === deviceId);
    };

    // Pairing alert is emitted once and deduplicated by its stable key.
    let deviceAlerts = await alertsFor(pairedA.deviceToken, devA.deviceId);
    assert.equal(deviceAlerts.filter((a) => a.alertType === 'DEVICE_PAIRED').length, 1);

    const session = await startSession({ baseUrl, device: devA, deviceToken: pairedA.deviceToken, sessionId: pairedA.sessionId, nowMs });
    deviceAlerts = await alertsFor(pairedA.deviceToken, devA.deviceId);
    const started = deviceAlerts.filter((a) => a.alertType === 'SESSION_STARTED');
    assert.equal(started.length, 1);
    assert.equal(started[0].severity, 'INFO');
    assert.match(started[0].message, /scopes/);

    // Replaying session creation must fail and must not create a duplicate alert.
    const replay = await postJson(`${baseUrl}/v1/sessions`, pairedA.deviceToken, {
      deviceId: devA.deviceId,
      pairingSessionId: pairedA.sessionId,
      requestedScopes: ['DIAGNOSTICS_READ_ONLY'],
      requestedTimeoutMinutes: 30,
      clientTimestampEpochMs: nowMs,
      deviceSignatureBase64: devA.sign(`SESSION_CREATE|${devA.deviceId}|${pairedA.sessionId}|DIAGNOSTICS_READ_ONLY|${nowMs}`),
    });
    assert.equal(replay.status, 409);
    deviceAlerts = await alertsFor(pairedA.deviceToken, devA.deviceId);
    assert.equal(deviceAlerts.filter((a) => a.alertType === 'SESSION_STARTED').length, 1);

    const revoke = await postJson(`${baseUrl}/v1/sessions/revoke`, session.sessionToken, {
      sessionId: session.sessionId,
      reason: 'Owner ended the support call',
    });
    assert.equal(revoke.status, 200);
    deviceAlerts = await alertsFor(pairedA.deviceToken, devA.deviceId);
    const revoked = deviceAlerts.filter((a) => a.alertType === 'SESSION_REVOKED');
    assert.equal(revoked.length, 1);
    assert.equal(revoked[0].severity, 'SECURITY_ALERT');
    assert.match(revoked[0].message, /Owner ended the support call/);

    // Disabled notification preferences suppress the lifecycle alert.
    const prefRes = await fetch(`${baseUrl}/v1/notification-preferences`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${pairedMuted.deviceToken}` },
      body: JSON.stringify({ alertType: 'SESSION_STARTED', enabled: false }),
    });
    assert.equal(prefRes.status, 200);
    await startSession({ baseUrl, device: devMuted, deviceToken: pairedMuted.deviceToken, sessionId: pairedMuted.sessionId, nowMs });
    const mutedAlerts = await alertsFor(pairedMuted.deviceToken, devMuted.deviceId);
    assert.equal(mutedAlerts.filter((a) => a.alertType === 'SESSION_STARTED').length, 0);

    // A failed command acknowledgement raises COMMAND_FAILED once.
    const failing = await postJson(`${baseUrl}/v1/commands`, pairedFail.deviceToken, {
      deviceId: devFail.deviceId,
      commandType: 'REFRESH_TELEMETRY',
      autoAuthorize: true,
    });
    assert.equal(failing.status, 201);
    const ack = await postJson(`${baseUrl}/v1/commands/${failing.body.command.commandId}/ack`, pairedFail.deviceToken, {
      status: 'FAILED',
      errorCode: 'TELEMETRY_UNAVAILABLE',
    });
    assert.equal(ack.status, 200);
    const failAlerts = await alertsFor(pairedFail.deviceToken, devFail.deviceId);
    const commandFailed = failAlerts.filter((a) => a.alertType === 'COMMAND_FAILED');
    assert.equal(commandFailed.length, 1);
    assert.equal(commandFailed[0].severity, 'WARNING');
    assert.match(commandFailed[0].message, /TELEMETRY_UNAVAILABLE/);
  } finally {
    await new Promise((r) => app.server.close(r));
  }
});
