import http from 'node:http';
import { URL } from 'node:url';
import {
  decryptSecretString,
  deriveDeviceIdentityFromPublicKeyBase64,
  encryptSecretString,
  generateEcdsaSigningKeyPair,
  generateOpaqueToken,
  generatePairingCode,
  isValidPairingCode,
  loadEcdsaSigningKeyPairFromPem,
  redactSecrets,
  sha256Hex,
  signPayloadEcdsaSha256,
  SlidingWindowRateLimiter,
  verifyEcdsaSha256Signature,
} from './security.js';
import { SqliteStore } from './store.js';
import { createLogger } from './logger.js';
import { TelegramGatewayService } from './telegramGateway.js';
import { AutomationEngine } from './automationEngine.js';
import { CommandCenterService } from './commandCenter.js';
import { createAdvancedRoutes } from './advancedRoutes.js';
import { renderWebRtcViewerHtml } from './webrtcViewer.js';

const ALLOWED_SCOPES = new Set(['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC', 'GUIDED_SCREEN_SHARE']);
const VALID_UNINSTALL_OUTCOMES = new Set([
  'USER_PRESENTED',
  'UNINSTALL_REQUESTED_UNCONFIRMED',
  'CANCELLED_BY_USER',
  'REJECTED_EXPIRED',
  'REJECTED_INVALID',
]);

function loadOrInitServerSigningKeyPair(store, config) {
  const sealedPem = store.state.serverMetadata?.uninstall_signing_key_encrypted;
  if (sealedPem) {
    const decrypted = decryptSecretString(sealedPem, config.tokenSecret);
    if (decrypted) {
      try {
        return loadEcdsaSigningKeyPairFromPem(decrypted);
      } catch {
      }
    }
  }
  const generated = generateEcdsaSigningKeyPair();
  store.state.serverMetadata = store.state.serverMetadata || {};
  store.state.serverMetadata.uninstall_signing_key_encrypted = encryptSecretString(generated.privateKeyPem, config.tokenSecret);
  store.persist();
  return generated;
}

export function createTarmsBackendApp({
  config,
  store = new SqliteStore(config.dbFile, { legacyJsonPath: config.dataFile }),
  now = () => Date.now(),
  telegramFetch,
  logger = createLogger({ level: config.logLevel }),
} = {}) {
  const signingKeyPair = loadOrInitServerSigningKeyPair(store, config);
  const commandCenter = new CommandCenterService({ store, config, now });
  const gateway = new TelegramGatewayService({
    config,
    store,
    now,
    telegramFetch,
    commandCenter,
    signUninstallPayload: (payload) => signPayloadEcdsaSha256(payload, signingKeyPair.privateKey),
  });
  const automationEngine = new AutomationEngine({
    store,
    config,
    gateway,
    signReportPayload: (payload) => signPayloadEcdsaSha256(payload, signingKeyPair.privateKey),
    now,
  });
  gateway.automationEngine = automationEngine;

  /**
   * Emits an owner-visible lifecycle alert through the automation engine.
   * Respects per-device/owner notification preferences, maintenance windows and
   * dedup keys. Alert content is never derived from credentials.
   */
  function emitLifecycleAlert({ device, alertType, severity = 'INFO', title, message, dedupKey }, nowMsArg) {
    const ownerChatId = device?.pairedOperatorChatId || config.allowedChatIds?.[0] || '';
    if (!ownerChatId || !device?.deviceId) return null;
    const pref = automationEngine.getNotificationPref(ownerChatId, device.deviceId, alertType);
    if (pref.enabled === false) return null;
    if (automationEngine.isMaintenanceSuppressed(ownerChatId, alertType, nowMsArg)) return null;
    const pending = automationEngine.raiseAlert(
      {
        ownerChatId,
        deviceId: device.deviceId,
        alertType,
        severity,
        dedupKey: dedupKey || `${alertType}:${device.deviceId}:${nowMsArg}`,
        title,
        message,
      },
      nowMsArg,
    );
    if (pending && typeof pending.catch === 'function') pending.catch(() => {});
    return pending;
  }

  const advancedRoutes = createAdvancedRoutes({
    config,
    store,
    gateway,
    automationEngine,
    commandCenter,
    signingKeyPair,
    now,
  });
  const apiLimiter = new SlidingWindowRateLimiter(config.rateLimitWindowMs, config.rateLimitMaxRequests);

  async function handleRequest(req, res) {
    const nowMs = now();
    const requestId = String(req.headers['x-request-id'] || generateOpaqueToken('req'));
    const idempotencyKey = String(req.headers['idempotency-key'] || '').trim();
    const clientIp = config.trustProxy
      ? String(req.headers['x-forwarded-for'] || req.socket?.remoteAddress || 'unknown').split(',')[0].trim()
      : String(req.socket?.remoteAddress || 'unknown');

    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('X-Frame-Options', 'DENY');
    res.setHeader('Referrer-Policy', 'no-referrer');
    res.setHeader('Strict-Transport-Security', 'max-age=31536000; includeSubDomains');
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('X-Request-Id', requestId);

    const startedMs = Date.now();
    const parsedUrl = new URL(req.url || '/', 'https://tarms.local');
    const pathname = parsedUrl.pathname.replace(/\/+$/, '') || '/';
    const method = String(req.method || 'GET').toUpperCase();

    const finish = (status, payload) => {
      if (status >= 500) {
        logger.error('http_request_error', { method, pathname, status, requestId, durationMs: Date.now() - startedMs });
      } else if (status === 401 || status === 403 || status === 429) {
        logger.warn('http_request_rejected', { method, pathname, status, requestId, code: payload?.code || '' });
      } else {
        logger.debug('http_request', { method, pathname, status, requestId, durationMs: Date.now() - startedMs });
      }
      return sendJson(res, status, payload);
    };

    if (!apiLimiter.allow(clientIp, nowMs)) {
      return finish(429, {
        code: 'RATE_LIMITED',
        message: 'Too many requests. Retry later.',
        requestId,
        retryable: true,
        serverTimeEpochMs: nowMs,
      });
    }

    if (method === 'GET' && pathname === '/v1/health') {
      return finish(200, {
        status: 'OK',
        serverTimeEpochMs: nowMs,
        telegramBridgeReady: gateway.isBridgeConfigured(),
      });
    }

    if (method === 'GET' && pathname === '/viewer') {
      const html = renderWebRtcViewerHtml();
      res.writeHead(200, {
        'Content-Type': 'text/html; charset=utf-8',
        'Cache-Control': 'no-store',
        'X-Content-Type-Options': 'nosniff',
        'X-Frame-Options': 'DENY',
        'Referrer-Policy': 'no-referrer',
        'Content-Security-Policy': "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; connect-src 'self'; media-src 'self' blob:; frame-ancestors 'none';",
      });
      res.end(html);
      return;
    }

    if (method === 'GET' && pathname === '/v1/ready') {
      const dbStatus = store.checkReadiness
        ? store.checkReadiness()
        : { ok: true, driver: 'unknown', integrity: 'ok', migrationsApplied: 0 };
      const ready = Boolean(dbStatus.ok);
      return finish(ready ? 200 : 503, {
        status: ready ? 'READY' : 'NOT_READY',
        database: dbStatus,
        telegramBridgeReady: gateway.isBridgeConfigured(),
        webhookSecretConfigured: Boolean(config.telegramWebhookSecret),
        hasExplicitTokenSecret: Boolean(config.hasExplicitTokenSecret),
        serverTimeEpochMs: nowMs,
      });
    }

    let body = {};
    if (method === 'POST' || method === 'PUT' || method === 'PATCH') {
      try {
        body = await readJsonBody(req, config.maxBodyBytes);
      } catch (err) {
        const status = err.code === 'PAYLOAD_TOO_LARGE' ? 413 : 400;
        return sendJson(res, status, {
          code: err.code || 'INVALID_JSON',
          message: err.message,
          requestId,
          retryable: false,
          serverTimeEpochMs: nowMs,
        });
      }
    }

    if (method === 'POST' && idempotencyKey) {
      const cached = store.getIdempotent(`${pathname}:${idempotencyKey}`, nowMs);
      if (cached) {
        return sendJson(res, cached.statusCode, cached.body);
      }
    }

    const respond = (status, payload, cacheIdempotent = false) => {
      if (cacheIdempotent && method === 'POST' && idempotencyKey && status < 500) {
        store.saveIdempotent(`${pathname}:${idempotencyKey}`, status, payload, nowMs);
      }
      return sendJson(res, status, payload);
    };

    try {
      if (method === 'POST' && pathname === '/v1/devices/register') {
        return handleDeviceRegister(req.headers.authorization, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/pairing/initiate') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handlePairingInitiate(auth, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/pairing/verify') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handlePairingVerify(auth, body, requestId, nowMs, respond);
      }

      const authStatusMatch = pathname.match(/^\/v1\/devices\/([^/]+)\/authorization$/);
      if (method === 'GET' && authStatusMatch) {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleDeviceAuthorizationStatus(decodeURIComponent(authStatusMatch[1]), auth, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/devices/unpair') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleDeviceUnpair(auth, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/sessions') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleCreateSession(auth, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/sessions/refresh') {
        return handleRefreshSession(body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/sessions/revoke') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleRevokeSession(auth, body, requestId, nowMs, respond);
      }

      const sessionMatch = pathname.match(/^\/v1\/sessions\/([^/]+)$/);
      if (method === 'GET' && sessionMatch) {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleGetSessionStatus(decodeURIComponent(sessionMatch[1]), auth, requestId, nowMs, respond);
      }

      const heartbeatMatch = pathname.match(/^\/v1\/sessions\/([^/]+)\/heartbeat$/);
      if (method === 'POST' && heartbeatMatch) {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleHeartbeat(decodeURIComponent(heartbeatMatch[1]), auth, body, requestId, nowMs, respond);
      }

      const screenShareMatch = pathname.match(/^\/v1\/sessions\/([^/]+)\/screenshare$/);
      if (method === 'POST' && screenShareMatch) {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleScreenShareState(decodeURIComponent(screenShareMatch[1]), auth, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/diagnostics/request') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleRequestDiagnostic(auth, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/diagnostics/report') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return handleSubmitDiagnosticReport(auth, body, requestId, nowMs, respond);
      }

      if (method === 'POST' && pathname === '/v1/uninstall/ack') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        return await handleUninstallAck(auth, body, requestId, nowMs, respond);
      }

      if (method === 'GET' && pathname === '/v1/audit/events') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        const events = store.state.auditEvents.filter((e) => !e.deviceId || e.deviceId === auth.device.deviceId).slice(0, 100);
        return respond(200, { deviceId: auth.device.deviceId, events, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/telegram/connect') {
        const result = await gateway.connectTelegram(body);
        return respond(result.status, result.body);
      }

      if (method === 'POST' && pathname === '/v1/telegram/verify') {
        const result = await gateway.verifyTelegramConnection(body);
        return respond(result.status, result.body);
      }

      if (method === 'POST' && pathname === '/v1/telegram/disconnect') {
        const result = await gateway.disconnectTelegram(body);
        return respond(result.status, result.body);
      }

      if (method === 'POST' && pathname === '/v1/telegram/gateway/events') {
        const auth = authenticateBearer(req.headers.authorization, nowMs);
        if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
        if (!body.deviceId || body.deviceId !== auth.device.deviceId) {
          return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Device identity mismatch.', requestId, serverTimeEpochMs: nowMs });
        }
        const session = store.state.sessions[String(body.sessionId || '')];
        if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== session.sessionId) || session.revoked || session.expiresAtEpochMs <= nowMs) {
          return respond(403, { code: 'SESSION_INVALID', message: 'Active authorized session required.', requestId, serverTimeEpochMs: nowMs });
        }
        const result = await gateway.publishGatewayEvent({
          deviceId: auth.device.deviceId,
          sessionId: session.sessionId,
          eventType: String(body.eventType || 'SESSION_EVENT'),
          summary: String(body.summary || ''),
        });
        return respond(200, { ...result, requestId }, true);
      }

      if (method === 'POST' && pathname === '/v1/telegram/webhook') {
        const result = await gateway.handleWebhook(req.headers, body);
        return respond(result.status, result.body);
      }

      const handledAdvanced = await advancedRoutes.handleAdvancedRequest({
        method,
        pathname,
        parsedUrl,
        req,
        body,
        authenticateBearer,
        requestId,
        nowMs,
        respond,
      });
      if (handledAdvanced !== null) {
        return handledAdvanced;
      }

      return respond(404, {
        code: 'NOT_FOUND',
        message: 'Endpoint not found.',
        requestId,
        retryable: false,
        serverTimeEpochMs: nowMs,
      });
    } catch (err) {
      return respond(500, {
        code: 'INTERNAL_ERROR',
        message: redactSecrets(err.message || 'Internal server error'),
        requestId,
        retryable: true,
        serverTimeEpochMs: nowMs,
      });
    }
  }

  function handleDeviceRegister(authHeader, body, requestId, nowMs, respond) {
    let derived;
    try {
      derived = deriveDeviceIdentityFromPublicKeyBase64(body.devicePublicKeyBase64);
    } catch {
      return respond(400, {
        code: 'INVALID_PUBLIC_KEY',
        message: 'Valid Base64 SPKI ECDSA P-256 public key is required.',
        requestId,
        retryable: false,
        serverTimeEpochMs: nowMs,
      });
    }
    if (String(body.deviceId || '') !== derived.deviceId) {
      return respond(400, {
        code: 'DEVICE_IDENTITY_MISMATCH',
        message: 'deviceId must match SHA-256 derivation of devicePublicKeyBase64.',
        requestId,
        retryable: false,
        serverTimeEpochMs: nowMs,
      });
    }

    const existing = store.state.devices[derived.deviceId];
    if (existing && existing.status === 'ACTIVE' && existing.deviceTokenHash) {
      const rawAuth = String(authHeader || '').trim();
      const bearerMatches = rawAuth.toLowerCase().startsWith('bearer ') &&
        sha256Hex(rawAuth.slice(7).trim()) === existing.deviceTokenHash;
      const sigPayload = `REGISTER|${derived.deviceId}|${String(body.requestId || '')}`;
      const sigMatches = body.deviceSignatureBase64 &&
        verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, existing.devicePublicKeyBase64);
      if (!bearerMatches && !sigMatches) {
        store.recordAudit(
          {
            category: 'PAIRING',
            severity: 'SECURITY_ALERT',
            deviceId: derived.deviceId,
            title: 'Rejected Unauthenticated Re-Registration',
            detail: `Blocked unauthenticated token rotation attempt for active device ${derived.deviceId.slice(0, 12)}….`,
          },
          nowMs,
        );
        return respond(409, {
          code: 'DEVICE_ALREADY_REGISTERED',
          message: 'Active device already registered; present existing Bearer token or ECDSA signature to rotate.',
          requestId,
          retryable: false,
          serverTimeEpochMs: nowMs,
        });
      }
    }

    const deviceToken = generateOpaqueToken('dev');
    const tokenHash = sha256Hex(deviceToken);
    store.state.devices[derived.deviceId] = {
      deviceId: derived.deviceId,
      deviceModel: String(body.deviceModel || 'Android Device').slice(0, 120),
      androidRelease: String(body.androidRelease || 'unknown').slice(0, 32),
      sdkInt: Number(body.sdkInt || 0),
      publicKeyAlgorithm: String(body.publicKeyAlgorithm || 'SHA256withECDSA'),
      devicePublicKeyBase64: String(body.devicePublicKeyBase64).trim(),
      publicKeyFingerprint: derived.publicKeyFingerprint,
      appVersion: String(body.appVersion || '1.0.0'),
      deviceTokenHash: tokenHash,
      pairedOperatorChatId: existing?.pairedOperatorChatId || '',
      registeredAtEpochMs: existing?.registeredAtEpochMs || nowMs,
      status: 'ACTIVE',
    };
    store.recordAudit(
      {
        category: 'PAIRING',
        severity: 'INFO',
        deviceId: derived.deviceId,
        title: 'Device Registered',
        detail: `Registered ECDSA identity ${derived.deviceId.slice(0, 12)}….`,
      },
      nowMs,
    );
    return respond(
      200,
      {
        registered: true,
        deviceId: derived.deviceId,
        deviceToken,
        serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
        registeredAtEpochMs: store.state.devices[derived.deviceId].registeredAtEpochMs,
        serverTimeEpochMs: nowMs,
        status: 'ACTIVE',
        message: 'Device identity registered.',
      },
      true,
    );
  }

  function handlePairingInitiate(auth, body, requestId, nowMs, respond) {
    const device = auth.device;
    if (String(body.deviceId || '') !== device.deviceId) {
      return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Device identity mismatch.', requestId, serverTimeEpochMs: nowMs });
    }
    const existingActiveSession = gateway.findActiveSessionForDevice(device.deviceId, nowMs);
    if (existingActiveSession) {
      return respond(409, { code: 'PAIRING_ALREADY_ACTIVE', message: 'Device already has an active session.', requestId, serverTimeEpochMs: nowMs });
    }

    const suppliedCode = String(body.pairingCode || '').trim().toUpperCase();
    const code = suppliedCode || generatePairingCode();
    if (!isValidPairingCode(code)) {
      return respond(400, { code: 'PAIRING_CODE_FORMAT', message: 'Invalid pairing code format.', requestId, serverTimeEpochMs: nowMs });
    }
    const codeHash = sha256Hex(code);
    if (store.state.consumedCodeHashes[codeHash]) {
      return respond(409, { code: 'PAIRING_CODE_REPLAY', message: 'Single-use pairing code already consumed.', requestId, serverTimeEpochMs: nowMs });
    }

    const requestedExpiry = Number(body.expiresAtEpochMs || 0);
    const expiresAtEpochMs = requestedExpiry > nowMs
      ? Math.min(requestedExpiry, nowMs + config.pairingTtlMs)
      : nowMs + config.pairingTtlMs;

    const sigPayload = `INITIATE|${device.deviceId}|${codeHash}|${Number(body.expiresAtEpochMs || expiresAtEpochMs)}`;
    if (!verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, device.devicePublicKeyBase64)) {
      return respond(401, { code: 'INVALID_DEVICE_SIGNATURE', message: 'ECDSA device signature verification failed.', requestId, serverTimeEpochMs: nowMs });
    }

    const pairingRequestId = generateOpaqueToken('pair');
    store.state.pairingChallenges[device.deviceId] = {
      pairingRequestId,
      deviceId: device.deviceId,
      codeHash,
      expiresAtEpochMs,
      attemptsUsed: 0,
      maxAttempts: Math.min(Number(body.maxAttempts || config.pairingMaxAttempts), config.pairingMaxAttempts),
      lockedUntilEpochMs: 0,
      consumed: false,
      issuedAtEpochMs: nowMs,
    };
    store.recordAudit(
      {
        category: 'PAIRING',
        severity: 'INFO',
        deviceId: device.deviceId,
        title: 'Pairing Initiated',
        detail: `Issued single-use pairing challenge ${pairingRequestId.slice(0, 12)}….`,
      },
      nowMs,
    );

    return respond(
      200,
      {
        accepted: true,
        pairingRequestId,
        expiresAtEpochMs,
        maxAttempts: store.state.pairingChallenges[device.deviceId].maxAttempts,
        serverTimeEpochMs: nowMs,
        message: 'Pairing challenge registered on backend.',
      },
      true,
    );
  }

  function handlePairingVerify(auth, body, requestId, nowMs, respond) {
    const device = auth.device;
    if (String(body.deviceId || '') !== device.deviceId) {
      return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Device ID mismatch.', requestId, serverTimeEpochMs: nowMs });
    }
    const normalizedCode = String(body.pairingCode || '').trim().toUpperCase();
    if (!isValidPairingCode(normalizedCode)) {
      return respond(400, { code: 'PAIRING_CODE_FORMAT', message: 'Invalid pairing code format.', requestId, serverTimeEpochMs: nowMs });
    }
    const codeHash = sha256Hex(normalizedCode);

    const sigPayload = `VERIFY|${device.deviceId}|${codeHash}|${Number(body.clientTimestampEpochMs || 0)}`;
    if (!verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, device.devicePublicKeyBase64)) {
      automationEngine.evaluateSuspiciousActivity(
        {
          deviceId: device.deviceId,
          ownerChatId: device.pairedOperatorChatId || '',
          ruleId: 'INVALID_ECDSA_SIGNATURE',
          title: 'Invalid Device ECDSA Signature',
          explanation: `Rejected forged or corrupted ECDSA signature during pairing verification for ${device.deviceModel}.`,
          evidence: { endpoint: '/v1/pairing/verify' },
          severity: 'SECURITY_ALERT',
        },
        nowMs,
      );
      return respond(401, { code: 'INVALID_DEVICE_SIGNATURE', message: 'Device ECDSA signature invalid.', requestId, serverTimeEpochMs: nowMs });
    }

    const challenge = store.state.pairingChallenges[device.deviceId];
    if (challenge && challenge.lockedUntilEpochMs > nowMs) {
      return respond(429, {
        code: 'PAIRING_LOCKED_OUT',
        message: 'Pairing temporarily locked after repeated failures.',
        attemptsRemaining: 0,
        requestId,
        serverTimeEpochMs: nowMs,
      });
    }
    if (store.state.consumedCodeHashes[codeHash]) {
      return respond(409, { code: 'PAIRING_CODE_REPLAY', message: 'Pairing code has already been consumed.', requestId, serverTimeEpochMs: nowMs });
    }
    if (!challenge) {
      return respond(404, { code: 'PAIRING_NOT_INITIATED', message: 'No active pairing challenge found for this device.', requestId, serverTimeEpochMs: nowMs });
    }
    if (challenge.consumed) {
      return respond(409, { code: 'PAIRING_CODE_REPLAY', message: 'Pairing challenge already consumed.', requestId, serverTimeEpochMs: nowMs });
    }
    if (nowMs >= challenge.expiresAtEpochMs) {
      return respond(410, { code: 'PAIRING_CODE_EXPIRED', message: 'Pairing code has expired.', requestId, serverTimeEpochMs: nowMs });
    }
    if (challenge.codeHash !== codeHash) {
      challenge.attemptsUsed += 1;
      const remaining = Math.max(0, challenge.maxAttempts - challenge.attemptsUsed);
      if (remaining === 0) {
        challenge.lockedUntilEpochMs = nowMs + config.pairingLockoutMs;
        store.state.consumedCodeHashes[challenge.codeHash] = nowMs;
        automationEngine.evaluateSuspiciousActivity(
          {
            deviceId: device.deviceId,
            ownerChatId: device.pairedOperatorChatId || '',
            ruleId: 'REPEATED_FAILED_PAIRING',
            title: 'Repeated Failed Pairing Attempts',
            explanation: `Device ${device.deviceModel} exceeded max pairing verification attempts (${challenge.attemptsUsed}).`,
            evidence: { attemptsUsed: challenge.attemptsUsed },
            severity: 'SECURITY_ALERT',
          },
          nowMs,
        );
      }
      store.recordAudit(
        {
          category: 'PAIRING',
          severity: 'SECURITY_ALERT',
          deviceId: device.deviceId,
          title: 'Pairing Verification Rejected',
          detail: `Invalid pairing code attempt (${remaining} remaining).`,
        },
        nowMs,
      );
      return respond(401, {
        authorized: false,
        errorCode: remaining === 0 ? 'PAIRING_ATTEMPTS_EXCEEDED' : 'PAIRING_CODE_MISMATCH',
        attemptsRemaining: remaining,
        message: remaining === 0 ? 'Max attempts exceeded; temporary lockout applied.' : 'Pairing code mismatch.',
        requestId,
        serverTimeEpochMs: nowMs,
      });
    }

    challenge.consumed = true;
    store.state.consumedCodeHashes[codeHash] = nowMs;

    const sessionId = generateOpaqueToken('sess');
    const sessionToken = generateOpaqueToken('st');
    const refreshToken = generateOpaqueToken('rt');
    const expiresAtEpochMs = nowMs + config.sessionTtlMs;
    const scopes = ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC', 'GUIDED_SCREEN_SHARE'];
    const operatorLabel = String(body.operatorHint || '').trim() || 'Authorized Operator';
    const boundChat = String(body.operatorChatId || '').trim() || config.allowedChatIds[0] || '';
    if (boundChat && !device.pairedOperatorChatId) {
      device.pairedOperatorChatId = boundChat;
    }

    store.state.sessions[sessionId] = {
      sessionId,
      deviceId: device.deviceId,
      pairingSessionId: sessionId,
      operatorLabel,
      operatorChatId: device.pairedOperatorChatId,
      sessionTokenHash: sha256Hex(sessionToken),
      refreshTokenHash: sha256Hex(refreshToken),
      grantedScopes: scopes,
      activeScopes: ['DIAGNOSTICS_READ_ONLY', 'SESSION_STATUS_SYNC'],
      startedAtEpochMs: nowMs,
      expiresAtEpochMs,
      tokenExpiresAtEpochMs: nowMs + config.accessTokenTtlMs,
      lastHeartbeatEpochMs: nowMs,
      status: 'PAIRED',
      isSessionStarted: false,
      revoked: false,
      revocationReason: '',
      screenShareActive: false,
    };

    store.recordAudit(
      {
        category: 'PAIRING',
        severity: 'INFO',
        deviceId: device.deviceId,
        sessionId,
        title: 'Pairing Verified & Bound to Device Key',
        detail: `Issued paired session ${sessionId.slice(0, 10)}… for ${operatorLabel}.`,
      },
      nowMs,
    );

    emitLifecycleAlert(
      {
        device,
        alertType: 'DEVICE_PAIRED',
        severity: 'INFO',
        dedupKey: `paired:${device.deviceId}:${sessionId}`,
        title: `Device Paired: ${device.deviceModel}`,
        message: `${device.deviceModel} was paired to ${operatorLabel} after a signed challenge verification.`,
      },
      nowMs,
    );

    return respond(
      200,
      {
        authorized: true,
        deviceId: device.deviceId,
        sessionId,
        sessionToken,
        refreshToken,
        operatorLabel,
        serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
        pairedAtEpochMs: nowMs,
        expiresAtEpochMs,
        serverTimeEpochMs: nowMs,
        scopes,
        message: 'Device paired via authenticated HTTPS backend.',
      },
      true,
    );
  }

  function handleDeviceAuthorizationStatus(targetDeviceId, auth, requestId, nowMs, respond) {
    if (targetDeviceId !== auth.device.deviceId) {
      return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Cannot inspect another device authorization.', requestId, serverTimeEpochMs: nowMs });
    }
    const sessions = Object.values(store.state.sessions)
      .filter((s) => s.deviceId === targetDeviceId)
      .sort((a, b) => b.startedAtEpochMs - a.startedAtEpochMs);
    const latest = sessions[0];
    if (!latest) {
      return respond(200, {
        deviceId: targetDeviceId,
        registered: auth.device.status === 'ACTIVE',
        paired: false,
        authorized: false,
        revoked: false,
        serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
        serverTimeEpochMs: nowMs,
        message: 'Device is registered but unpaired.',
      });
    }
    const expired = nowMs >= latest.expiresAtEpochMs;
    return respond(200, {
      deviceId: targetDeviceId,
      registered: auth.device.status === 'ACTIVE',
      paired: !latest.revoked && !expired,
      authorized: !latest.revoked && !expired,
      revoked: latest.revoked,
      revocationReason: latest.revocationReason || '',
      activeSessionId: latest.sessionId,
      expiresAtEpochMs: latest.expiresAtEpochMs,
      serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
      serverTimeEpochMs: nowMs,
      grantedScopes: latest.grantedScopes,
      message: latest.revoked ? latest.revocationReason : expired ? 'Session expired' : 'Authorized',
    });
  }

  function handleDeviceUnpair(auth, body, requestId, nowMs, respond) {
    const device = auth.device;
    if (body.deviceId && body.deviceId !== device.deviceId) {
      return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Device ID mismatch.', requestId, serverTimeEpochMs: nowMs });
    }
    for (const s of Object.values(store.state.sessions)) {
      if (s.deviceId === device.deviceId && !s.revoked) {
        s.revoked = true;
        s.revocationReason = String(body.reason || 'Device unpaired by owner');
        s.status = 'UNPAIRED';
        s.screenShareActive = false;
      }
    }
    for (const ws of Object.values(store.state.webrtcSessions || {})) {
      if (ws.deviceId === device.deviceId && ws.state !== 'CLOSED') {
        ws.state = 'CLOSED';
        ws.closedReason = 'Device unpaired by owner';
        ws.updatedAtEpochMs = nowMs;
      }
    }
    delete store.state.pairingChallenges[device.deviceId];
    device.status = 'UNPAIRED';
    device.deviceTokenHash = '';
    store.recordAudit(
      {
        category: 'PAIRING',
        severity: 'SECURITY_ALERT',
        deviceId: device.deviceId,
        title: 'Device Unpaired',
        detail: redactSecrets(String(body.reason || 'Device unpaired by owner')),
      },
      nowMs,
    );
    return respond(200, { unpaired: true, deviceId: device.deviceId, serverTimeEpochMs: nowMs, message: 'Device unpaired.' }, true);
  }

  function handleCreateSession(auth, body, requestId, nowMs, respond) {
    const device = auth.device;
    if (String(body.deviceId || '') !== device.deviceId) {
      return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Device ID mismatch.', requestId, serverTimeEpochMs: nowMs });
    }
    const pairedSession = store.state.sessions[String(body.pairingSessionId || '')];
    if (!pairedSession || pairedSession.deviceId !== device.deviceId || pairedSession.revoked || nowMs >= pairedSession.expiresAtEpochMs) {
      return respond(403, { authorized: false, revoked: Boolean(pairedSession?.revoked), code: 'PAIRING_INVALID', message: 'Active pairing required to start session.', requestId, serverTimeEpochMs: nowMs });
    }
    if (pairedSession.isSessionStarted) {
      return respond(409, { code: 'SESSION_ALREADY_ACTIVE', message: 'An active support session already exists for this pairing.', requestId, serverTimeEpochMs: nowMs });
    }

    const reqScopes = Array.isArray(body.requestedScopes) ? body.requestedScopes.filter((s) => ALLOWED_SCOPES.has(s) && pairedSession.grantedScopes.includes(s)) : [];
    if (reqScopes.length === 0) {
      return respond(400, { code: 'NO_AUTHORIZED_SCOPES', message: 'At least one authorized scope is required.', requestId, serverTimeEpochMs: nowMs });
    }

    const sigPayload = `SESSION_CREATE|${device.deviceId}|${pairedSession.sessionId}|${body.requestedScopes.join(',')}|${Number(body.clientTimestampEpochMs || 0)}`;
    if (!verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, device.devicePublicKeyBase64)) {
      return respond(401, { code: 'INVALID_DEVICE_SIGNATURE', message: 'Invalid device ECDSA signature.', requestId, serverTimeEpochMs: nowMs });
    }

    const timeoutMs = Math.max(5, Math.min(120, Number(body.requestedTimeoutMinutes || 30))) * 60_000;
    const sessionToken = generateOpaqueToken('st');
    pairedSession.sessionTokenHash = sha256Hex(sessionToken);
    pairedSession.isSessionStarted = true;
    pairedSession.status = 'ACTIVE';
    pairedSession.activeScopes = reqScopes;
    pairedSession.startedAtEpochMs = nowMs;
    pairedSession.expiresAtEpochMs = Math.min(pairedSession.expiresAtEpochMs, nowMs + timeoutMs);
    pairedSession.tokenExpiresAtEpochMs = nowMs + config.accessTokenTtlMs;
    pairedSession.lastHeartbeatEpochMs = nowMs;

    store.appendTimelineEvent(
      {
        sessionId: pairedSession.sessionId,
        deviceId: device.deviceId,
        eventType: 'SESSION_STARTED',
        actor: 'DEVICE_OWNER',
        summary: `Support session activated with scopes ${reqScopes.join(', ')}.`,
      },
      nowMs,
    );
    store.recordAudit(
      {
        category: 'SESSION',
        severity: 'INFO',
        deviceId: device.deviceId,
        sessionId: pairedSession.sessionId,
        title: 'Support Session Activated',
        detail: `Session ${pairedSession.sessionId.slice(0, 10)}… active with ${reqScopes.join(', ')}.`,
      },
      nowMs,
    );

    emitLifecycleAlert(
      {
        device,
        alertType: 'SESSION_STARTED',
        severity: 'INFO',
        dedupKey: `session_started:${pairedSession.sessionId}`,
        title: `Support Session Started: ${device.deviceModel}`,
        message: `Support session ${pairedSession.sessionId.slice(0, 10)}… started with scopes ${reqScopes.join(', ')} and expires in ${Math.round(timeoutMs / 60_000)} minutes.`,
      },
      nowMs,
    );

    return respond(
      200,
      {
        authorized: true,
        deviceId: device.deviceId,
        sessionId: pairedSession.sessionId,
        sessionToken,
        status: 'ACTIVE',
        activeScopes: pairedSession.activeScopes,
        startedAtEpochMs: pairedSession.startedAtEpochMs,
        expiresAtEpochMs: pairedSession.expiresAtEpochMs,
        heartbeatIntervalSeconds: 30,
        serverTimeEpochMs: nowMs,
        revoked: false,
        message: 'Authorized support session started.',
      },
      true,
    );
  }

  function handleRefreshSession(body, requestId, nowMs, respond) {
    const refreshToken = String(body.refreshToken || '').trim();
    const session = store.state.sessions[String(body.sessionId || '')];
    if (!session || !refreshToken || session.refreshTokenHash !== sha256Hex(refreshToken)) {
      return respond(401, { code: 'INVALID_REFRESH_TOKEN', message: 'Invalid session refresh token.', requestId, serverTimeEpochMs: nowMs });
    }
    const device = store.state.devices[session.deviceId];
    if (!device || device.status !== 'ACTIVE' || session.revoked || nowMs >= session.expiresAtEpochMs) {
      return respond(403, { authorized: false, revoked: true, code: 'SESSION_REVOKED_OR_EXPIRED', message: 'Session is revoked or expired.', requestId, serverTimeEpochMs: nowMs });
    }
    const nextToken = generateOpaqueToken('st');
    const nextRefresh = generateOpaqueToken('rt');
    session.sessionTokenHash = sha256Hex(nextToken);
    session.refreshTokenHash = sha256Hex(nextRefresh);
    session.tokenExpiresAtEpochMs = nowMs + config.accessTokenTtlMs;
    store.persist();
    return respond(200, {
      authorized: true,
      deviceId: session.deviceId,
      sessionId: session.sessionId,
      sessionToken: nextToken,
      refreshToken: nextRefresh,
      expiresAtEpochMs: session.expiresAtEpochMs,
      serverTimeEpochMs: nowMs,
    });
  }

  function getPendingUninstallDto(session, nowMs) {
    let mutated = false;
    for (const r of Object.values(store.state.uninstallRequests)) {
      if (r.deviceId === session.deviceId && r.status === 'PENDING_DEVICE_CONFIRMATION' && nowMs >= r.expiresAtEpochMs) {
        r.status = 'EXPIRED';
        r.outcomeDetail = 'Signed uninstall request expired before device confirmation.';
        r.completedAtEpochMs = nowMs;
        mutated = true;
      }
    }
    const pending = Object.values(store.state.uninstallRequests)
      .filter(
        (r) =>
          r.deviceId === session.deviceId &&
          r.sessionId === session.sessionId &&
          r.status === 'PENDING_DEVICE_CONFIRMATION' &&
          r.expiresAtEpochMs > nowMs &&
          Boolean(r.serverSignatureBase64),
      )
      .sort((a, b) => a.issuedAtEpochMs - b.issuedAtEpochMs)[0] || null;
    if (mutated) {
      store.persist();
    }
    if (!pending) return null;
    return {
      requestId: pending.requestId,
      deviceId: pending.deviceId,
      sessionId: pending.sessionId,
      targetPackageName: pending.targetPackageName,
      requestedByOperator: pending.requestedByOperator,
      reason: pending.reason,
      nonce: pending.nonce,
      issuedAtEpochMs: pending.issuedAtEpochMs,
      expiresAtEpochMs: pending.expiresAtEpochMs,
      serverAuthorized: true,
      serverSignatureBase64: pending.serverSignatureBase64,
    };
  }

  function handleGetSessionStatus(sessionId, auth, requestId, nowMs, respond) {
    const session = store.state.sessions[sessionId];
    if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== sessionId)) {
      return respond(404, { code: 'SESSION_NOT_FOUND', message: 'Session not found.', requestId, serverTimeEpochMs: nowMs });
    }
    const expired = nowMs >= session.expiresAtEpochMs;
    const authorized = !session.revoked && !expired;
    const pendingUninstall = authorized ? getPendingUninstallDto(session, nowMs) : null;
    return respond(200, {
      authorized,
      deviceId: session.deviceId,
      sessionId: session.sessionId,
      status: session.revoked ? 'REVOKED' : expired ? 'EXPIRED' : session.status,
      activeScopes: session.activeScopes,
      startedAtEpochMs: session.startedAtEpochMs,
      expiresAtEpochMs: session.expiresAtEpochMs,
      heartbeatIntervalSeconds: 30,
      serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
      serverTimeEpochMs: nowMs,
      revoked: session.revoked,
      revocationReason: session.revocationReason || '',
      pendingUninstallRequest: pendingUninstall,
      message: authorized ? 'Session active' : session.revocationReason || 'Session expired',
    });
  }

  function handleHeartbeat(sessionId, auth, body, requestId, nowMs, respond) {
    const session = store.state.sessions[sessionId];
    if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== sessionId)) {
      return respond(401, { authorized: false, revoked: true, code: 'SESSION_NOT_FOUND', message: 'Unknown or unauthorized session.', requestId, serverTimeEpochMs: nowMs });
    }
    const sigPayload = `HEARTBEAT|${auth.device.deviceId}|${sessionId}|${Number(body.clientTimestampEpochMs || 0)}`;
    if (!verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, auth.device.devicePublicKeyBase64)) {
      return respond(401, { code: 'INVALID_DEVICE_SIGNATURE', message: 'Heartbeat ECDSA signature failed.', requestId, serverTimeEpochMs: nowMs });
    }
    if (session.revoked) {
      return respond(200, {
        authorized: false,
        deviceId: session.deviceId,
        sessionId: session.sessionId,
        status: 'REVOKED',
        expiresAtEpochMs: session.expiresAtEpochMs,
        serverTimeEpochMs: nowMs,
        revoked: true,
        revocationReason: session.revocationReason || 'Session revoked by backend.',
        message: session.revocationReason || 'Session revoked.',
      });
    }
    if (nowMs >= session.expiresAtEpochMs) {
      session.status = 'EXPIRED';
      store.persist();
      return respond(200, {
        authorized: false,
        deviceId: session.deviceId,
        sessionId: session.sessionId,
        status: 'EXPIRED',
        expiresAtEpochMs: session.expiresAtEpochMs,
        serverTimeEpochMs: nowMs,
        revoked: false,
        message: 'Support session expired on server clock.',
      });
    }

    session.lastHeartbeatEpochMs = nowMs;
    const pendingDiag = Object.values(store.state.diagnosticRequests)
      .filter((r) => r.deviceId === session.deviceId && r.sessionId === session.sessionId && r.status === 'PENDING_OWNER_APPROVAL' && r.expiresAtEpochMs > nowMs)
      .sort((a, b) => a.issuedAtEpochMs - b.issuedAtEpochMs)[0] || null;
    const pendingUninstall = getPendingUninstallDto(session, nowMs);
    const pendingCommands = advancedRoutes.getPendingDeliveredCommandsForDevice(session.deviceId, session.sessionId, nowMs);
    store.persist();

    return respond(200, {
      authorized: true,
      deviceId: session.deviceId,
      sessionId: session.sessionId,
      status: session.status,
      expiresAtEpochMs: session.expiresAtEpochMs,
      serverTimeEpochMs: nowMs,
      revoked: false,
      pendingDiagnosticRequest: pendingDiag
        ? {
            requestId: pendingDiag.requestId,
            deviceId: pendingDiag.deviceId,
            sessionId: pendingDiag.sessionId,
            requestedScope: pendingDiag.requestedScope,
            reason: pendingDiag.reason,
            requestedByOperator: pendingDiag.requestedByOperator,
            issuedAtEpochMs: pendingDiag.issuedAtEpochMs,
            expiresAtEpochMs: pendingDiag.expiresAtEpochMs,
            serverAuthorized: true,
          }
        : null,
      pendingUninstallRequest: pendingUninstall,
      pendingCommands,
      message: 'Heartbeat verified.',
    });
  }

  function handleRevokeSession(auth, body, requestId, nowMs, respond) {
    const session = store.state.sessions[String(body.sessionId || '')];
    if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== session.sessionId)) {
      return respond(404, { code: 'SESSION_NOT_FOUND', message: 'Session not found.', requestId, serverTimeEpochMs: nowMs });
    }
    session.revoked = true;
    session.status = 'REVOKED';
    session.screenShareActive = false;
    session.revocationReason = redactSecrets(String(body.reason || 'Revoked by device owner'));
    for (const ws of Object.values(store.state.webrtcSessions || {})) {
      if (ws.sessionId === session.sessionId && ws.state !== 'CLOSED') {
        ws.state = 'CLOSED';
        ws.closedReason = session.revocationReason || 'Session revoked by device owner';
        ws.updatedAtEpochMs = nowMs;
      }
    }
    store.appendTimelineEvent(
      {
        sessionId: session.sessionId,
        deviceId: auth.device.deviceId,
        eventType: 'SESSION_REVOKED',
        actor: 'DEVICE_OWNER',
        summary: session.revocationReason,
      },
      nowMs,
    );
    store.recordAudit(
      {
        category: 'SESSION',
        severity: 'SECURITY_ALERT',
        deviceId: auth.device.deviceId,
        sessionId: session.sessionId,
        title: 'Support Session Revoked',
        detail: session.revocationReason,
      },
      nowMs,
    );
    emitLifecycleAlert(
      {
        device: auth.device,
        alertType: 'SESSION_REVOKED',
        severity: 'SECURITY_ALERT',
        dedupKey: `session_revoked:${session.sessionId}`,
        title: `Support Session Revoked: ${auth.device.deviceModel}`,
        message: `Session ${session.sessionId.slice(0, 10)}… was revoked: ${session.revocationReason}.`,
      },
      nowMs,
    );

    return respond(
      200,
      {
        authorized: false,
        deviceId: session.deviceId,
        sessionId: session.sessionId,
        status: 'REVOKED',
        revoked: true,
        revocationReason: session.revocationReason,
        serverTimeEpochMs: nowMs,
        message: 'Session revoked.',
      },
      true,
    );
  }

  function handleScreenShareState(sessionId, auth, body, requestId, nowMs, respond) {
    const session = store.state.sessions[sessionId];
    if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== sessionId) || session.revoked || nowMs >= session.expiresAtEpochMs) {
      return respond(403, { code: 'SESSION_INVALID', message: 'Active authorized session required.', requestId, serverTimeEpochMs: nowMs });
    }
    if (!session.activeScopes.includes('GUIDED_SCREEN_SHARE')) {
      return respond(403, { code: 'SCOPE_NOT_AUTHORIZED', message: 'GUIDED_SCREEN_SHARE scope is not enabled.', requestId, serverTimeEpochMs: nowMs });
    }
    const active = Boolean(body.active);
    session.screenShareActive = active;
    store.recordAudit(
      {
        category: 'SESSION',
        severity: 'INFO',
        deviceId: auth.device.deviceId,
        sessionId,
        title: active ? 'Guided Screen Share Started' : 'Guided Screen Share Stopped',
        detail: active ? 'Owner granted MediaProjection system consent; zero frame storage enabled.' : 'MediaProjection stopped cleanly.',
      },
      nowMs,
    );
    return respond(200, { accepted: true, sessionId, screenShareActive: active, serverTimeEpochMs: nowMs });
  }

  function handleRequestDiagnostic(auth, body, requestId, nowMs, respond) {
    const session = store.state.sessions[String(body.sessionId || '')];
    if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== session.sessionId) || session.revoked || nowMs >= session.expiresAtEpochMs) {
      return respond(403, { code: 'SESSION_INVALID', message: 'Active session required.', requestId, serverTimeEpochMs: nowMs });
    }
    if (!session.activeScopes.includes('DIAGNOSTICS_READ_ONLY')) {
      return respond(403, { code: 'SCOPE_NOT_AUTHORIZED', message: 'DIAGNOSTICS_READ_ONLY scope not granted.', requestId, serverTimeEpochMs: nowMs });
    }
    const diagId = `diag_${generateOpaqueToken('req')}`;
    const rec = {
      requestId: diagId,
      deviceId: auth.device.deviceId,
      sessionId: session.sessionId,
      requestedScope: 'DIAGNOSTICS_READ_ONLY',
      reason: redactSecrets(String(body.reason || 'Read-only health check')),
      requestedByOperator: String(body.requestedByOperator || session.operatorLabel),
      issuedAtEpochMs: nowMs,
      expiresAtEpochMs: nowMs + 120_000,
      serverAuthorized: true,
      status: 'PENDING_OWNER_APPROVAL',
      snapshot: null,
    };
    store.state.diagnosticRequests[diagId] = rec;
    store.persist();
    return respond(200, rec, true);
  }

  function handleSubmitDiagnosticReport(auth, body, requestId, nowMs, respond) {
    if (body.approvedByOwner !== true) {
      return respond(403, { code: 'OWNER_APPROVAL_REQUIRED', message: 'Diagnostic report requires explicit owner approval.', requestId, serverTimeEpochMs: nowMs });
    }
    const session = store.state.sessions[String(body.sessionId || '')];
    if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== session.sessionId) || session.revoked || nowMs >= session.expiresAtEpochMs) {
      return respond(403, { code: 'SESSION_INVALID', message: 'Session revoked or expired.', requestId, serverTimeEpochMs: nowMs });
    }
    const snap = body.snapshot;
    if (!snap || typeof snap !== 'object' || Array.isArray(snap)) {
      return respond(400, { code: 'INVALID_SNAPSHOT', message: 'Diagnostic snapshot payload missing.', requestId, serverTimeEpochMs: nowMs });
    }
    const sigPayload = `DIAG|${body.requestId}|${auth.device.deviceId}|${session.sessionId}|${Number(snap.capturedAtEpochMs || 0)}`;
    if (!verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, auth.device.devicePublicKeyBase64)) {
      return respond(401, { code: 'INVALID_DEVICE_SIGNATURE', message: 'Diagnostic signature invalid.', requestId, serverTimeEpochMs: nowMs });
    }
    const existingReq = store.state.diagnosticRequests[String(body.requestId || '')];
    if (existingReq) {
      if (existingReq.deviceId !== auth.device.deviceId || existingReq.sessionId !== session.sessionId) {
        return respond(403, { code: 'DIAGNOSTIC_MISMATCH', message: 'Diagnostic request does not belong to this device/session.', requestId, serverTimeEpochMs: nowMs });
      }
      if (existingReq.status !== 'PENDING_OWNER_APPROVAL') {
        return respond(409, { code: 'DIAGNOSTIC_ALREADY_RESOLVED', message: `Diagnostic request already ${existingReq.status}.`, requestId, serverTimeEpochMs: nowMs });
      }
      if (nowMs >= existingReq.expiresAtEpochMs) {
        return respond(410, { code: 'DIAGNOSTIC_REQUEST_EXPIRED', message: 'Diagnostic request expired.', requestId, serverTimeEpochMs: nowMs });
      }
      existingReq.status = 'APPROVED';
      existingReq.completedAtEpochMs = nowMs;
      existingReq.snapshot = snap;
    } else {
      store.state.diagnosticRequests[String(body.requestId || requestId)] = {
        requestId: String(body.requestId || requestId),
        deviceId: auth.device.deviceId,
        sessionId: session.sessionId,
        requestedScope: 'DIAGNOSTICS_READ_ONLY',
        status: 'APPROVED',
        completedAtEpochMs: nowMs,
        snapshot: snap,
      };
    }
    store.recordAudit(
      {
        category: 'SESSION',
        severity: 'INFO',
        deviceId: auth.device.deviceId,
        sessionId: session.sessionId,
        title: 'Owner-Approved Diagnostic Uploaded',
        detail: `Accepted diagnostic report ${String(body.requestId || '').slice(0, 10)}….`,
      },
      nowMs,
    );
    emitLifecycleAlert(
      {
        device: auth.device,
        alertType: 'DIAGNOSTIC_COMPLETED',
        severity: 'INFO',
        dedupKey: `diagnostic_completed:${String(body.requestId || requestId)}`,
        title: `Diagnostic Report Received: ${auth.device.deviceModel}`,
        message: `Owner-approved diagnostic report ${String(body.requestId || requestId).slice(0, 10)}… was received.`,
      },
      nowMs,
    );

    return respond(200, { accepted: true, requestId: String(body.requestId || requestId), serverTimeEpochMs: nowMs, message: 'Diagnostic report stored.' }, true);
  }

  async function handleUninstallAck(auth, body, requestId, nowMs, respond) {
    const reqId = String(body.requestId || '').trim();
    const sessionId = String(body.sessionId || '').trim();
    const outcome = String(body.outcome || '').trim();
    const clientTs = Number(body.clientTimestampEpochMs || 0);
    const detail = redactSecrets(String(body.detail || ''));

    if (!reqId || !VALID_UNINSTALL_OUTCOMES.has(outcome)) {
      return respond(400, { code: 'INVALID_UNINSTALL_OUTCOME', message: 'Valid requestId and uninstall outcome are required.', requestId, serverTimeEpochMs: nowMs });
    }

    const rec = store.state.uninstallRequests[reqId];
    if (!rec) {
      return respond(404, { code: 'UNINSTALL_REQUEST_NOT_FOUND', message: 'Uninstall request not found.', requestId, serverTimeEpochMs: nowMs });
    }

    if (rec.deviceId !== auth.device.deviceId || sessionId !== rec.sessionId || (auth.session && auth.session.sessionId !== rec.sessionId)) {
      store.recordAudit(
        {
          category: 'SECURITY',
          severity: 'SECURITY_ALERT',
          deviceId: auth.device.deviceId,
          sessionId: sessionId || rec.sessionId,
          title: 'Uninstall Ack Device/Session Mismatch Blocked',
          detail: `Rejected uninstall acknowledgement for ${reqId} due to mismatched device or session.`,
        },
        nowMs,
      );
      return respond(403, { code: 'DEVICE_OR_SESSION_MISMATCH', message: 'Uninstall request does not match device or session.', requestId, serverTimeEpochMs: nowMs });
    }

    const sigPayload = `UNINSTALL_ACK|${rec.requestId}|${auth.device.deviceId}|${rec.sessionId}|${outcome}|${clientTs}`;
    if (!verifyEcdsaSha256Signature(sigPayload, body.deviceSignatureBase64, auth.device.devicePublicKeyBase64)) {
      return respond(401, { code: 'INVALID_DEVICE_SIGNATURE', message: 'Device ECDSA signature invalid for uninstall acknowledgement.', requestId, serverTimeEpochMs: nowMs });
    }

    const canTransitionFromPending = rec.status === 'PENDING_DEVICE_CONFIRMATION' || rec.status === 'USER_PRESENTED';
    const canCancelAfterLaunch = rec.status === 'UNINSTALL_REQUESTED_UNCONFIRMED' && outcome === 'CANCELLED_BY_USER';
    if (!canTransitionFromPending && !canCancelAfterLaunch) {
      return respond(409, {
        code: 'UNINSTALL_REQUEST_ALREADY_FINALIZED',
        message: `Uninstall request already in state ${rec.status}.`,
        status: rec.status,
        requestId,
        serverTimeEpochMs: nowMs,
      });
    }

    if (outcome === 'UNINSTALL_REQUESTED_UNCONFIRMED' && nowMs >= rec.expiresAtEpochMs) {
      rec.status = 'EXPIRED';
      rec.outcomeDetail = 'Signed uninstall request expired before system installer launch.';
      rec.completedAtEpochMs = nowMs;
      store.persist();
      return respond(410, {
        code: 'UNINSTALL_REQUEST_EXPIRED',
        message: 'Uninstall request expired before confirmation dialog was launched.',
        requestId,
        serverTimeEpochMs: nowMs,
      });
    }

    const nextStatus = outcome === 'USER_PRESENTED' ? 'USER_PRESENTED' : outcome;
    rec.status = nextStatus;
    rec.outcomeDetail = detail || nextStatus;
    if (outcome !== 'USER_PRESENTED') {
      rec.completedAtEpochMs = nowMs;
    }

    const statusSummary = (() => {
      switch (outcome) {
        case 'USER_PRESENTED':
          return `Device ${auth.device.deviceModel} presented uninstall request ${rec.requestId} to owner.`;
        case 'UNINSTALL_REQUESTED_UNCONFIRMED':
          return `Uninstall requested — final status unconfirmed (${auth.device.deviceModel}, request ${rec.requestId}). Android system uninstall dialog launched.`;
        case 'CANCELLED_BY_USER':
          return `Uninstall cancelled by user on ${auth.device.deviceModel}. T.A.R.M.S. remains installed (${rec.requestId}).`;
        case 'REJECTED_EXPIRED':
          return `Uninstall request ${rec.requestId} rejected as expired by ${auth.device.deviceModel}.`;
        case 'REJECTED_INVALID':
          return `Uninstall request ${rec.requestId} rejected by security validation on ${auth.device.deviceModel}.`;
        default:
          return `Uninstall update ${outcome} recorded.`;
      }
    })();

    store.recordAudit(
      {
        category: 'SECURITY',
        severity: outcome === 'REJECTED_INVALID' || outcome === 'UNINSTALL_REQUESTED_UNCONFIRMED' ? 'SECURITY_ALERT' : 'INFO',
        deviceId: auth.device.deviceId,
        sessionId: rec.sessionId,
        title: `Remote Uninstall Status: ${outcome}`,
        detail: statusSummary,
      },
      nowMs,
    );

    if (outcome !== 'USER_PRESENTED') {
      await gateway.publishGatewayEvent({
        deviceId: auth.device.deviceId,
        sessionId: rec.sessionId,
        eventType: `UNINSTALL_${outcome}`,
        summary: statusSummary,
      });
    }

    return respond(
      200,
      {
        accepted: true,
        requestId: rec.requestId,
        status: rec.status,
        serverTimeEpochMs: nowMs,
        message: statusSummary,
      },
      true,
    );
  }

  function authenticateBearer(authHeader, nowMs) {
    const raw = String(authHeader || '').trim();
    if (!raw.toLowerCase().startsWith('bearer ')) {
      return {
        ok: false,
        status: 401,
        error: (requestId, ts) => ({ code: 'AUTH_MISSING', message: 'Bearer authorization header required.', requestId, serverTimeEpochMs: ts }),
      };
    }
    const token = raw.slice(7).trim();
    const tokenHash = sha256Hex(token);
    const deviceByTok = Object.values(store.state.devices).find((d) => d.status === 'ACTIVE' && d.deviceTokenHash === tokenHash);
    if (deviceByTok) {
      return { ok: true, device: deviceByTok, session: null };
    }
    const sessionByTok = Object.values(store.state.sessions).find((s) => s.sessionTokenHash === tokenHash);
    if (sessionByTok) {
      if (sessionByTok.revoked || nowMs >= sessionByTok.expiresAtEpochMs || (sessionByTok.tokenExpiresAtEpochMs && nowMs >= sessionByTok.tokenExpiresAtEpochMs)) {
        return {
          ok: false,
          status: 401,
          error: (requestId, ts) => ({ code: 'TOKEN_EXPIRED_OR_REVOKED', message: 'Session token expired or revoked.', requestId, serverTimeEpochMs: ts }),
        };
      }
      const dev = store.state.devices[sessionByTok.deviceId];
      if (dev && dev.status === 'ACTIVE') {
        return { ok: true, device: dev, session: sessionByTok };
      }
    }
    return {
      ok: false,
      status: 401,
      error: (requestId, ts) => ({ code: 'INVALID_TOKEN', message: 'Authorization token rejected.', requestId, serverTimeEpochMs: ts }),
    };
  }

  return {
    server: http.createServer(handleRequest),
    handleRequest,
    store,
    gateway,
    automationEngine,
    commandCenter,
    logger,
    close() {
      store.close?.();
    },
  };
}

function readJsonBody(req, maxBytes) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > maxBytes) {
        const err = new Error('Request payload exceeds limit.');
        err.code = 'PAYLOAD_TOO_LARGE';
        reject(err);
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (total === 0) return resolve({});
      try {
        const parsed = JSON.parse(Buffer.concat(chunks).toString('utf8'));
        if (parsed === null || typeof parsed !== 'object' || Array.isArray(parsed)) {
          const err = new Error('JSON request body must be a JSON object.');
          err.code = 'INVALID_JSON_OBJECT';
          reject(err);
          return;
        }
        resolve(parsed);
      } catch {
        const err = new Error('Malformed JSON request body.');
        err.code = 'INVALID_JSON';
        reject(err);
      }
    });
    req.on('error', reject);
  });
}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body, 'utf8'),
  });
  res.end(body);
}
