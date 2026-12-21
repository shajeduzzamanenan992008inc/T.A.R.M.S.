import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import test from 'node:test';
import { createTarmsBackendApp } from '../src/app.js';
import { loadConfig } from '../src/config.js';
import { sha256Hex } from '../src/security.js';

function makeDevice() {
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

test('authenticated WebRTC viewer page enforces CSP/no-store/zero-secrets and signaling rejects unauthenticated access', async () => {
  const nowMs = 1_760_000_000_000;
  const config = loadConfig({
    NODE_ENV: 'test',
    TARMS_DB_FILE: ':memory:',
    TARMS_TOKEN_SECRET: 'test-token-secret-1234567890-abcdef',
    STUN_URLS: 'stun:stun.example.org:3478',
    TURN_URLS: 'turn:turn.example.org:3478',
    TURN_SHARED_SECRET: 'test-turn-shared-secret',
    TELEGRAM_ALLOWED_CHAT_IDS: '777001',
  });
  const app = createTarmsBackendApp({ config, now: () => nowMs });
  await new Promise((resolve) => app.server.listen(0, '127.0.0.1', resolve));

  try {
    const { port } = app.server.address();
    const baseUrl = `http://127.0.0.1:${port}`;

    // 1. Viewer HTML headers & zero secret embedding
    const viewerRes = await fetch(`${baseUrl}/viewer`);
    assert.equal(viewerRes.status, 200);
    assert.match(viewerRes.headers.get('content-type') || '', /text\/html/);
    assert.equal(viewerRes.headers.get('cache-control'), 'no-store');
    assert.equal(viewerRes.headers.get('x-content-type-options'), 'nosniff');
    assert.equal(viewerRes.headers.get('x-frame-options'), 'DENY');
    assert.match(viewerRes.headers.get('content-security-policy') || '', /default-src 'self'/);
    const html = await viewerRes.text();
    assert.ok(html.includes('RTCPeerConnection'));
    assert.ok(!html.includes('test-token-secret'));
    assert.ok(!html.includes('test-turn-shared-secret'));

    // 2. Unauthenticated signaling calls MUST fail closed with 401
    assert.equal((await fetch(`${baseUrl}/v1/webrtc/sessions`)).status, 401);
    assert.equal((await fetch(`${baseUrl}/v1/webrtc/ice-config`)).status, 401);

    // 3. Register + pair device + create authorized GUIDED_SCREEN_SHARE session
    const device = makeDevice();
    const regRes = await fetch(`${baseUrl}/v1/devices/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        requestId: 'req-rtc-reg',
        idempotencyKey: 'idem-rtc-reg',
        deviceId: device.deviceId,
        deviceModel: 'Pixel 9 Test',
        androidRelease: '15',
        sdkInt: 35,
        devicePublicKeyBase64: device.publicKeyBase64,
        publicKeyFingerprint: device.publicKeyFingerprint,
      }),
    });
    assert.equal(regRes.status, 200);
    const { deviceToken } = await regRes.json();

    const code = 'RTC7-9X2K';
    const codeHash = sha256Hex(code);
    const exp = nowMs + 120_000;
    assert.equal((await fetch(`${baseUrl}/v1/pairing/initiate`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({
        deviceId: device.deviceId,
        pairingCode: code,
        expiresAtEpochMs: exp,
        deviceSignatureBase64: device.sign(`INITIATE|${device.deviceId}|${codeHash}|${exp}`),
      }),
    })).status, 200);

    const verRes = await fetch(`${baseUrl}/v1/pairing/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${deviceToken}` },
      body: JSON.stringify({
        deviceId: device.deviceId,
        pairingCode: code,
        operatorChatId: '777001',
        operatorHint: 'Owner',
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
    const { sessionId, sessionToken } = await sessRes.json();

    // Consent required on offer creation
    const deniedOffer = await fetch(`${baseUrl}/v1/webrtc/sessions/offer`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessionToken}` },
      body: JSON.stringify({
        sessionId,
        consentGranted: false,
        offerSdp: 'v=0\r\no=- 1 1 IN IP4 127.0.0.1\r\ns=-\r\n',
      }),
    });
    assert.equal(deniedOffer.status, 403);

    // Full offer -> DEVICE ICE -> VIEWER answer -> VIEWER ICE -> poll -> close lifecycle
    const offerRes = await fetch(`${baseUrl}/v1/webrtc/sessions/offer`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessionToken}` },
      body: JSON.stringify({
        sessionId,
        consentGranted: true,
        offerSdp: 'v=0\r\no=- 12345 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\nm=video 9 UDP/TLS/RTP/SAVPF 96\r\n',
      }),
    });
    assert.equal(offerRes.status, 201);
    const { webrtcSession, iceConfig } = await offerRes.json();
    assert.equal(iceConfig.turnConfigured, true);
    assert.ok(webrtcSession.webrtcId);

    const devIce = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}/ice`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessionToken}` },
      body: JSON.stringify({
        senderRole: 'DEVICE',
        candidate: { sdpMid: '0', sdpMLineIndex: 0, candidate: 'candidate:1 1 udp 2122260223 192.0.2.1 50000 typ host' },
      }),
    });
    assert.equal(devIce.status, 201);

    const ansRes = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}/answer`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessionToken}` },
      body: JSON.stringify({ answerSdp: 'v=0\r\no=- 54321 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\n' }),
    });
    assert.equal(ansRes.status, 200);

    const viewerIce = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}/ice`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessionToken}` },
      body: JSON.stringify({
        senderRole: 'VIEWER',
        candidate: { sdpMid: '0', sdpMLineIndex: 0, candidate: 'candidate:2 1 udp 2122260223 198.51.100.2 50001 typ host' },
      }),
    });
    assert.equal(viewerIce.status, 201);

    const pollRes = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}`, {
      headers: { Authorization: `Bearer ${sessionToken}` },
    });
    assert.equal(pollRes.status, 200);
    const pollData = await pollRes.json();
    assert.equal(pollData.webrtcSession.state, 'ANSWER_SET');
    assert.equal(pollData.iceCandidates.length, 2);
    assert.ok(pollData.iceCandidates.some((c) => c.senderRole === 'VIEWER' && c.candidate.candidate.includes('198.51.100.2')));

    const closeRes = await fetch(`${baseUrl}/v1/webrtc/sessions/${webrtcSession.webrtcId}/close`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${sessionToken}` },
      body: JSON.stringify({ reason: 'Stopped by owner' }),
    });
    assert.equal(closeRes.status, 200);
    assert.equal((await closeRes.json()).webrtcSession.state, 'CLOSED');
  } finally {
    app.server.closeAllConnections?.();
    await new Promise((resolve) => app.server.close(resolve));
    await app.close();
  }
});
