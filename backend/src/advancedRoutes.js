import crypto from 'node:crypto';
import path from 'node:path';
import {
  canonicalJsonStringify,
  decryptSecretString,
  encryptSecretString,
  generateBackupCodes,
  generateOpaqueToken,
  generateTotpSecretBase32,
  generateTurnRestCredentials,
  buildOtpAuthUri,
  redactSecrets,
  sha256Hex,
  timingSafeEqualStr,
  verifyEcdsaSha256Signature,
  verifyTotpCode,
} from './security.js';

const TERMINAL_COMMAND_STATES = new Set(['COMPLETED', 'REJECTED', 'CANCELLED', 'FAILED', 'EXPIRED']);

const HISTORY_FIELD_ALLOWLIST = [
  'commandId',
  'deviceId',
  'sessionId',
  'commandType',
  'source',
  'status',
  'requiresApproval',
  'requiresTotp',
  'requiresBiometric',
  'createdAtEpochMs',
  'authorizedAtEpochMs',
  'deliveredAtEpochMs',
  'executedAtEpochMs',
  'expiresAtEpochMs',
  'resultSummary',
  'errorCode',
];

/**
 * Projects a stored command into a stable, secret-safe command-history entry.
 * Raw device payloads/results are only included when explicitly requested.
 */
function serializeCommandHistoryEntry(cmd, includeResult, nowMs) {
  const raw = {
    commandId: cmd.commandId,
    deviceId: cmd.deviceId,
    sessionId: cmd.sessionId || '',
    commandType: cmd.commandType,
    source: cmd.source || '',
    status: cmd.status,
    requiresApproval: Boolean(cmd.requiresApproval),
    requiresTotp: Boolean(cmd.requiresTotp),
    requiresBiometric: Boolean(cmd.requiresBiometric),
    createdAtEpochMs: cmd.createdAtEpochMs,
    authorizedAtEpochMs: cmd.authorizedAtEpochMs ?? null,
    deliveredAtEpochMs: cmd.deliveredAtEpochMs ?? null,
    executedAtEpochMs: cmd.executedAtEpochMs ?? null,
    expiresAtEpochMs: cmd.expiresAtEpochMs,
    resultSummary: redactSecrets(String(cmd.resultSummary || '')),
    errorCode: String(cmd.errorCode || ''),
  };
  const entry = {};
  for (const key of HISTORY_FIELD_ALLOWLIST) entry[key] = raw[key];
  entry.expired = nowMs >= cmd.expiresAtEpochMs && !TERMINAL_COMMAND_STATES.has(cmd.status);
  if (includeResult) entry.result = cmd.result ?? null;
  return entry;
}

export function createAdvancedRoutes({
  config,
  store,
  gateway,
  automationEngine,
  commandCenter,
  signingKeyPair,
  now = () => Date.now(),
}) {
  function canAccessDevice(authDevice, targetDeviceId, suspiciousHook) {
    const target = store.state.devices[targetDeviceId];
    if (!target) {
      return { ok: false, status: 404, code: 'DEVICE_NOT_FOUND', message: 'Device not found.' };
    }
    if (target.deviceId === authDevice.deviceId) {
      return { ok: true, device: target };
    }
    if (
      authDevice.pairedOperatorChatId &&
      target.pairedOperatorChatId &&
      authDevice.pairedOperatorChatId === target.pairedOperatorChatId
    ) {
      return { ok: true, device: target };
    }
    suspiciousHook?.({
      deviceId: authDevice.deviceId,
      ownerChatId: authDevice.pairedOperatorChatId || '',
      ruleId: 'CROSS_DEVICE_ACCESS_ATTEMPT',
      title: 'Cross-Device Unauthorized Access Blocked',
      explanation: `Device ${authDevice.deviceId.slice(0, 10)}… attempted to access unowned device ${targetDeviceId.slice(0, 10)}….`,
      evidence: { targetDeviceId },
      severity: 'SECURITY_ALERT',
    });
    return {
      ok: false,
      status: 403,
      code: 'CROSS_DEVICE_FORBIDDEN',
      message: 'Access denied: device is not owned by this operator.',
    };
  }

  function getOwnedDevices(authDevice) {
    const all = Object.values(store.state.devices || {});
    if (!authDevice.pairedOperatorChatId) {
      return all.filter((d) => d.deviceId === authDevice.deviceId);
    }
    return all.filter(
      (d) => d.deviceId === authDevice.deviceId || d.pairedOperatorChatId === authDevice.pairedOperatorChatId,
    );
  }

  function resolveOwnerChat(authDevice) {
    return authDevice.pairedOperatorChatId || config.allowedChatIds[0] || `device:${authDevice.deviceId}`;
  }

  function getIceConfig(nowMs, subject = 'tarms') {
    const stunUrls = Array.isArray(config.stunUrls) && config.stunUrls.length > 0
      ? config.stunUrls
      : ['stun:stun.l.google.com:19302'];
    return generateTurnRestCredentials({
      turnUrls: config.turnUrls || [],
      stunUrls,
      turnSharedSecret: config.turnSharedSecret || '',
      subject,
      nowMs,
      ttlSec: config.turnCredentialTtlSec || 600,
    });
  }

  function authenticateAdmin(req) {
    if (!config.adminApiSecret) {
      return { ok: false, status: 503, code: 'ADMIN_SECRET_NOT_CONFIGURED', message: 'Admin API secret is not configured.' };
    }
    const provided = String(req.headers['x-tarms-admin-secret'] || '');
    if (!timingSafeEqualStr(provided, config.adminApiSecret)) {
      return { ok: false, status: 401, code: 'INVALID_ADMIN_SECRET', message: 'Invalid admin API secret.' };
    }
    return { ok: true };
  }

  function verifyOwnerTotpOrBackup(ownerChatId, codeInput, nowMs) {
    const clean = String(codeInput || '').trim().toUpperCase();
    const factor = (store.state.ownerSecurityFactors || {})[ownerChatId];
    if (!factor || !factor.totpSecretEncrypted) {
      return { ok: false, status: 404, code: 'TOTP_NOT_ENROLLED', message: 'TOTP 2FA is not enrolled for this owner.' };
    }
    if (factor.lockedUntilEpochMs && nowMs < factor.lockedUntilEpochMs) {
      return { ok: false, status: 429, code: 'TOTP_LOCKED_OUT', message: '2FA verification temporarily locked due to repeated failures.' };
    }
    const secret = decryptSecretString(factor.totpSecretEncrypted, config.tokenSecret);
    if (!secret) {
      return { ok: false, status: 500, code: 'TOTP_SECRET_ERROR', message: 'Unable to decrypt stored TOTP secret.' };
    }
    const totpValid = verifyTotpCode(secret, clean, nowMs, 1);
    let usedBackupCode = false;
    if (!totpValid && Array.isArray(factor.backupCodeHashes) && clean.length >= 8) {
      const candidateHash = sha256Hex(clean);
      const idx = factor.backupCodeHashes.indexOf(candidateHash);
      if (idx >= 0) {
        factor.backupCodeHashes.splice(idx, 1);
        usedBackupCode = true;
      }
    }
    if (!totpValid && !usedBackupCode) {
      factor.failedAttempts = Number(factor.failedAttempts || 0) + 1;
      if (factor.failedAttempts >= 5) {
        factor.lockedUntilEpochMs = nowMs + 15 * 60_000;
        automationEngine.evaluateSuspiciousActivity(
          {
            ownerChatId,
            ruleId: 'REPEATED_2FA_FAILURES',
            title: 'Repeated 2FA Verification Failures',
            explanation: `Owner ${ownerChatId} triggered 2FA lockout after ${factor.failedAttempts} consecutive invalid codes.`,
            evidence: { failedAttempts: factor.failedAttempts },
            severity: 'SECURITY_ALERT',
          },
          nowMs,
        );
      }
      store.persist();
      return {
        ok: false,
        status: 401,
        code: 'INVALID_TOTP_CODE',
        message: factor.failedAttempts >= 5 ? 'Too many failed 2FA attempts; locked for 15 minutes.' : 'Invalid 2FA TOTP or backup code.',
      };
    }

    factor.failedAttempts = 0;
    factor.lockedUntilEpochMs = 0;
    factor.totpVerified = true;
    factor.totpEnabled = true;
    factor.updatedAtEpochMs = nowMs;
    store.persist();
    return { ok: true, usedBackupCode, remainingBackupCodes: (factor.backupCodeHashes || []).length };
  }

  return {
    getPendingDeliveredCommandsForDevice(deviceId, sessionId, nowMs) {
      const list = Object.values(store.state.commands || {})
        .filter(
          (c) =>
            c.deviceId === deviceId &&
            (!sessionId || !c.sessionId || c.sessionId === sessionId) &&
            (c.status === 'AUTHORIZED' || c.status === 'DELIVERED') &&
            nowMs < c.expiresAtEpochMs,
        )
        .sort((a, b) => a.createdAtEpochMs - b.createdAtEpochMs);

      let changed = false;
      for (const cmd of list) {
        if (cmd.status === 'AUTHORIZED') {
          cmd.status = 'DELIVERED';
          cmd.deliveredAtEpochMs = nowMs;
          changed = true;
        }
      }
      if (changed) store.persist();
      return list;
    },

    async handleAdvancedRequest({ method, pathname, parsedUrl, req, body, authenticateBearer, requestId, nowMs, respond }) {
      // Admin SQLite Backup & Verification (never raw DB export, never leak OS paths)
      const resolveBackupTarget = (rawFilename) => {
        const baseDir = path.resolve(config.backupDir || './data/backups');
        const trimmed = String(rawFilename || '').trim();
        if (!trimmed || trimmed.includes('/') || trimmed.includes('\\') || trimmed.includes('..')) {
          return { ok: false, code: 'INVALID_BACKUP_FILENAME', message: 'Backup filename must be a plain filename without directory separators.' };
        }
        const safeName = trimmed.replace(/[^A-Za-z0-9._-]/g, '_');
        if (!safeName || safeName === '.' || safeName === '..' || safeName.length > 120) {
          return { ok: false, code: 'INVALID_BACKUP_FILENAME', message: 'Invalid backup filename.' };
        }
        const resolved = path.resolve(baseDir, safeName);
        if (!resolved.startsWith(baseDir + path.sep)) {
          return { ok: false, code: 'BACKUP_PATH_OUTSIDE_ALLOWED_DIR', message: 'Backup path escapes configured backup directory.' };
        }
        return { ok: true, baseDir, safeName, resolved };
      };

      if (method === 'POST' && pathname === '/v1/admin/backup') {
        const admin = authenticateAdmin(req);
        if (!admin.ok) return respond(admin.status, { ...admin, requestId, serverTimeEpochMs: nowMs });
        const rawName = body.filename === undefined || body.filename === null || String(body.filename).trim() === ''
          ? `tarms-backup-${nowMs}.sqlite`
          : body.filename;
        const target = resolveBackupTarget(rawName);
        if (!target.ok) {
          return respond(400, { code: target.code, message: target.message, requestId, serverTimeEpochMs: nowMs });
        }
        try {
          const rec = store.createVerifiedBackup(target.resolved, nowMs, { allowedDir: target.baseDir });
          const { backupPath: _backupPath, ...safeRec } = rec;
          return respond(safeRec.ok ? 200 : 500, { ...safeRec, requestId, serverTimeEpochMs: nowMs });
        } catch {
          return respond(500, { code: 'BACKUP_FAILED', message: 'Unable to create verified database backup.', requestId, serverTimeEpochMs: nowMs });
        }
      }

      if (method === 'POST' && pathname === '/v1/admin/backup/verify') {
        const admin = authenticateAdmin(req);
        if (!admin.ok) return respond(admin.status, { ...admin, requestId, serverTimeEpochMs: nowMs });
        if (!body.filename || String(body.filename).trim() === '') {
          return respond(400, { code: 'BACKUP_FILENAME_REQUIRED', message: 'Backup filename is required.', requestId, serverTimeEpochMs: nowMs });
        }
        const target = resolveBackupTarget(body.filename);
        if (!target.ok) {
          return respond(400, { code: target.code, message: target.message, requestId, serverTimeEpochMs: nowMs });
        }
        const rawResult = store.constructor.verifyBackupArchive
          ? store.constructor.verifyBackupArchive(target.resolved, { allowedDir: target.baseDir })
          : { ok: false, integrityStatus: 'UNSUPPORTED' };
        const { backupPath: _backupPath, ...safeResult } = rawResult;
        return respond(safeResult.ok ? 200 : 422, { ...safeResult, filename: target.safeName, requestId, serverTimeEpochMs: nowMs });
      }

      if (method === 'GET' && pathname === '/v1/admin/backups') {
        const admin = authenticateAdmin(req);
        if (!admin.ok) return respond(admin.status, { ...admin, requestId, serverTimeEpochMs: nowMs });
        const safeBackups = (store.state.backupVerifications || []).map(({ backupPath: _bp, ...rest }) => rest);
        return respond(200, { backups: safeBackups, requestId, serverTimeEpochMs: nowMs });
      }

      // All remaining /v1/* advanced routes require authenticated device/session Bearer token
      const isAdvancedPath =
        pathname === '/v1/devices' ||
        pathname.startsWith('/v1/telemetry/') ||
        pathname.startsWith('/v1/groups') ||
        pathname.startsWith('/v1/policies') ||
        pathname.startsWith('/v1/maintenance-windows') ||
        pathname.startsWith('/v1/commands') ||
        pathname.startsWith('/v1/alerts') ||
        pathname === '/v1/notification-preferences' ||
        pathname.startsWith('/v1/security/') ||
        pathname.startsWith('/v1/grants') ||
        pathname.startsWith('/v1/automation/') ||
        pathname.startsWith('/v1/reports') ||
        pathname.startsWith('/v1/webrtc/') ||
        /^\/v1\/devices\/[^/]+\/(app-inventory|network-diagnostics|tags|policy|timeline)$/.test(pathname) ||
        /^\/v1\/sessions\/[^/]+\/timeline$/.test(pathname);

      if (!isAdvancedPath) return null;

      const auth = authenticateBearer(req.headers.authorization, nowMs);
      if (!auth.ok) return respond(auth.status, auth.error(requestId, nowMs));
      const ownerChatId = resolveOwnerChat(auth.device);

      // B2 Fleet Multi-Device Dashboard
      if (method === 'GET' && pathname === '/v1/devices') {
        const q = String(parsedUrl.searchParams.get('query') || '').trim().toLowerCase();
        const groupId = String(parsedUrl.searchParams.get('groupId') || '').trim();
        const tagFilter = String(parsedUrl.searchParams.get('tag') || '').trim().toLowerCase();
        const statusFilter = String(parsedUrl.searchParams.get('status') || '').trim().toUpperCase();
        const staleThresholdMs = 300_000;

        let devices = getOwnedDevices(auth.device);
        const members = Object.values(store.state.deviceGroupMembers || {});
        const tags = Object.values(store.state.deviceTags || {});
        const enriched = devices.map((d) => {
          const latestSample = (store.state.telemetrySamples || [])
            .filter((s) => s.deviceId === d.deviceId)
            .sort((a, b) => b.capturedAtEpochMs - a.capturedAtEpochMs)[0] || null;
          const activeSess = gateway.findActiveSessionForDevice(d.deviceId, nowMs);
          const lastSeen = Math.max(
            activeSess?.lastHeartbeatEpochMs || 0,
            latestSample?.capturedAtEpochMs || 0,
            d.registeredAtEpochMs || 0,
          );
          const deviceGroupIds = members.filter((m) => m.deviceId === d.deviceId).map((m) => m.groupId);
          const deviceTags = tags.filter((t) => t.deviceId === d.deviceId).map((t) => t.tag);
          const policyAssignment = (store.state.devicePolicyAssignments || {})[d.deviceId];
          const policy = policyAssignment ? (store.state.devicePolicies || {})[policyAssignment.policyId] : null;
          const openAlerts = Object.values(store.state.alertEvents || {}).filter(
            (a) => a.deviceId === d.deviceId && a.state === 'OPEN',
          ).length;

          return {
            deviceId: d.deviceId,
            deviceModel: d.deviceModel,
            androidRelease: d.androidRelease,
            sdkInt: d.sdkInt,
            appVersion: d.appVersion,
            status: d.status,
            isCurrentDevice: d.deviceId === auth.device.deviceId,
            hasActiveSession: Boolean(activeSess),
            activeSessionId: activeSess?.sessionId || null,
            lastSeenEpochMs: lastSeen,
            stale: nowMs - lastSeen > staleThresholdMs,
            latestTelemetry: latestSample,
            groupIds: deviceGroupIds,
            tags: deviceTags,
            policyId: policy?.policyId || null,
            policyName: policy?.name || null,
            openAlertCount: openAlerts,
          };
        }).filter((d) => {
          if (q && !d.deviceModel.toLowerCase().includes(q) && !d.deviceId.toLowerCase().includes(q)) return false;
          if (groupId && !d.groupIds.includes(groupId)) return false;
          if (tagFilter && !d.tags.some((t) => t.toLowerCase() === tagFilter)) return false;
          if (statusFilter && d.status !== statusFilter) return false;
          return true;
        });

        return respond(200, { devices: enriched, totalCount: enriched.length, serverTimeEpochMs: nowMs });
      }

      // B1 + G7 Telemetry Samples
      if (method === 'POST' && pathname === '/v1/telemetry/samples') {
        const targetId = String(body.deviceId || auth.device.deviceId);
        if (targetId !== auth.device.deviceId) {
          return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Cannot upload telemetry for another device.', requestId, serverTimeEpochMs: nowMs });
        }
        const sample = {
          sampleId: `smp_${nowMs}_${crypto.randomBytes(3).toString('hex')}`,
          deviceId: auth.device.deviceId,
          batteryPercent: Number(body.batteryPercent ?? -1),
          batteryHealth: String(body.batteryHealth || 'UNKNOWN'),
          batteryTemperatureC: Number(body.batteryTemperatureC ?? 0),
          isCharging: Boolean(body.isCharging),
          ramUsedMb: Number(body.ramUsedMb ?? 0),
          ramTotalMb: Number(body.ramTotalMb ?? 0),
          storageUsedGb: Number(body.storageUsedGb ?? 0),
          storageTotalGb: Number(body.storageTotalGb ?? 0),
          networkTransport: String(body.networkTransport || 'UNKNOWN'),
          networkValidated: Boolean(body.networkValidated),
          networkMetered: Boolean(body.networkMetered),
          uptimeMs: Number(body.uptimeMs ?? 0),
          capturedAtEpochMs: Number(body.capturedAtEpochMs || nowMs),
        };
        store.state.telemetrySamples.unshift(sample);
        if (store.state.telemetrySamples.length > 5000) store.state.telemetrySamples.length = 5000;
        store.persist();
        await automationEngine.evaluateTelemetrySample(auth.device, sample, nowMs);
        return respond(201, { accepted: true, sample, serverTimeEpochMs: nowMs }, true);
      }

      if (method === 'GET' && pathname === '/v1/telemetry/history') {
        const targetId = String(parsedUrl.searchParams.get('deviceId') || auth.device.deviceId);
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const limit = Math.max(1, Math.min(200, Number(parsedUrl.searchParams.get('limit') || 50)));
        const samples = (store.state.telemetrySamples || [])
          .filter((s) => s.deviceId === targetId)
          .sort((a, b) => b.capturedAtEpochMs - a.capturedAtEpochMs)
          .slice(0, limit);
        return respond(200, { deviceId: targetId, samples, serverTimeEpochMs: nowMs });
      }

      // B3 App Inventory (Consented launcher apps)
      const appInvMatch = pathname.match(/^\/v1\/devices\/([^/]+)\/app-inventory$/);
      if (appInvMatch) {
        const targetId = decodeURIComponent(appInvMatch[1]);
        if (method === 'POST') {
          if (targetId !== auth.device.deviceId) {
            return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Cannot upload inventory for another device.', requestId, serverTimeEpochMs: nowMs });
          }
          if (body.consentGranted !== true) {
            return respond(403, { code: 'APP_INVENTORY_CONSENT_REQUIRED', message: 'Owner consent is required before uploading app inventory.', requestId, serverTimeEpochMs: nowMs });
          }
          const apps = Array.isArray(body.apps)
            ? body.apps.slice(0, 500).map((a) => ({
                packageName: String(a.packageName || ''),
                appName: String(a.appName || a.packageName || ''),
                versionName: String(a.versionName || ''),
                versionCode: Number(a.versionCode || 0),
                isSystemApp: Boolean(a.isSystemApp),
              }))
            : [];
          store.state.appInventories[targetId] = {
            deviceId: targetId,
            consentGranted: true,
            capturedAtEpochMs: Number(body.capturedAtEpochMs || nowMs),
            appCount: apps.length,
            apps,
          };
          store.recordAudit(
            {
              category: 'DIAGNOSTICS',
              severity: 'INFO',
              deviceId: targetId,
              title: 'Consented App Inventory Synced',
              detail: `Recorded ${apps.length} launcher applications with owner consent.`,
            },
            nowMs,
          );
          return respond(200, { accepted: true, ...store.state.appInventories[targetId], serverTimeEpochMs: nowMs });
        }
        if (method === 'GET') {
          const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
          if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
          const inv = store.state.appInventories[targetId] || { deviceId: targetId, consentGranted: false, appCount: 0, apps: [], capturedAtEpochMs: 0 };
          return respond(200, { ...inv, serverTimeEpochMs: nowMs });
        }
      }

      // B4 Genuine Network Diagnostics
      const netDiagMatch = pathname.match(/^\/v1\/devices\/([^/]+)\/network-diagnostics$/);
      if (netDiagMatch) {
        const targetId = decodeURIComponent(netDiagMatch[1]);
        if (method === 'POST') {
          if (targetId !== auth.device.deviceId) {
            return respond(403, { code: 'DEVICE_IDENTITY_MISMATCH', message: 'Cannot upload network probe for another device.', requestId, serverTimeEpochMs: nowMs });
          }
          const probe = {
            diagId: `net_${nowMs}_${crypto.randomBytes(3).toString('hex')}`,
            deviceId: targetId,
            transport: String(body.transport || 'UNKNOWN'),
            isValidated: Boolean(body.isValidated),
            isMetered: Boolean(body.isMetered),
            dnsHostname: String(body.dnsHostname || ''),
            dnsResolved: Boolean(body.dnsResolved),
            dnsLatencyMs: Number(body.dnsLatencyMs ?? -1),
            httpEndpoint: String(body.httpEndpoint || ''),
            httpStatusCode: Number(body.httpStatusCode ?? 0),
            httpLatencyMs: Number(body.httpLatencyMs ?? -1),
            capturedAtEpochMs: Number(body.capturedAtEpochMs || nowMs),
          };
          store.state.networkDiagnostics.unshift(probe);
          if (store.state.networkDiagnostics.length > 2000) store.state.networkDiagnostics.length = 2000;
          store.persist();
          return respond(201, { accepted: true, diagnostic: probe, serverTimeEpochMs: nowMs });
        }
        if (method === 'GET') {
          const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
          if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
          const probes = (store.state.networkDiagnostics || [])
            .filter((p) => p.deviceId === targetId)
            .sort((a, b) => b.capturedAtEpochMs - a.capturedAtEpochMs)
            .slice(0, 20);
          return respond(200, { deviceId: targetId, diagnostics: probes, serverTimeEpochMs: nowMs });
        }
      }

      // G1 Groups & Tags
      if (method === 'GET' && pathname === '/v1/groups') {
        const groups = Object.values(store.state.deviceGroups || {}).filter((g) => !g.ownerChatId || g.ownerChatId === ownerChatId);
        const members = Object.values(store.state.deviceGroupMembers || {});
        return respond(200, {
          groups: groups.map((g) => ({
            ...g,
            deviceIds: members.filter((m) => m.groupId === g.groupId).map((m) => m.deviceId),
          })),
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'POST' && pathname === '/v1/groups') {
        const name = String(body.name || '').trim();
        if (!name) return respond(400, { code: 'GROUP_NAME_REQUIRED', message: 'Group name required.', requestId, serverTimeEpochMs: nowMs });
        const groupId = `grp_${nowMs}_${crypto.randomBytes(3).toString('hex')}`;
        const group = {
          groupId,
          ownerChatId,
          name: name.slice(0, 64),
          description: String(body.description || '').slice(0, 240),
          createdAtEpochMs: nowMs,
        };
        store.state.deviceGroups[groupId] = group;
        store.persist();
        return respond(201, { group, serverTimeEpochMs: nowMs });
      }

      const groupMembersMatch = pathname.match(/^\/v1\/groups\/([^/]+)\/members(?:\/([^/]+))?$/);
      if (groupMembersMatch) {
        const groupId = decodeURIComponent(groupMembersMatch[1]);
        const group = (store.state.deviceGroups || {})[groupId];
        if (!group || (group.ownerChatId && group.ownerChatId !== ownerChatId)) {
          return respond(404, { code: 'GROUP_NOT_FOUND', message: 'Device group not found.', requestId, serverTimeEpochMs: nowMs });
        }
        const targetId = groupMembersMatch[2] ? decodeURIComponent(groupMembersMatch[2]) : String(body.deviceId || '');
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const key = `${groupId}:${targetId}`;
        if (method === 'POST') {
          store.state.deviceGroupMembers[key] = { groupId, deviceId: targetId, addedAtEpochMs: nowMs };
          store.persist();
          return respond(200, { added: true, groupId, deviceId: targetId, serverTimeEpochMs: nowMs });
        }
        if (method === 'DELETE') {
          delete store.state.deviceGroupMembers[key];
          store.persist();
          return respond(200, { removed: true, groupId, deviceId: targetId, serverTimeEpochMs: nowMs });
        }
      }

      const tagsMatch = pathname.match(/^\/v1\/devices\/([^/]+)\/tags$/);
      if (method === 'POST' && tagsMatch) {
        const targetId = decodeURIComponent(tagsMatch[1]);
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const nextTags = Array.isArray(body.tags) ? body.tags.map((t) => String(t).trim()).filter(Boolean).slice(0, 20) : [];
        for (const k of Object.keys(store.state.deviceTags || {})) {
          if (k.startsWith(`${targetId}:`)) delete store.state.deviceTags[k];
        }
        for (const tag of nextTags) {
          store.state.deviceTags[`${targetId}:${tag}`] = { deviceId: targetId, tag, createdAtEpochMs: nowMs };
        }
        store.persist();
        return respond(200, { deviceId: targetId, tags: nextTags, serverTimeEpochMs: nowMs });
      }

      // G2 Policy Profiles
      if (method === 'GET' && pathname === '/v1/policies') {
        const policies = Object.values(store.state.devicePolicies || {}).filter((p) => !p.ownerChatId || p.ownerChatId === ownerChatId);
        return respond(200, { policies, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/policies') {
        const name = String(body.name || '').trim();
        if (!name) return respond(400, { code: 'POLICY_NAME_REQUIRED', message: 'Policy name required.', requestId, serverTimeEpochMs: nowMs });
        const policyId = `pol_${nowMs}_${crypto.randomBytes(3).toString('hex')}`;
        const policy = {
          policyId,
          ownerChatId,
          name: name.slice(0, 80),
          requireBiometric: Boolean(body.requireBiometric),
          requireTotpSensitive: Boolean(body.requireTotpSensitive),
          maxSessionMinutes: Math.max(5, Math.min(240, Number(body.maxSessionMinutes || 30))),
          allowScreenShare: body.allowScreenShare !== false,
          allowDiagnostics: body.allowDiagnostics !== false,
          allowAppInventory: body.allowAppInventory !== false,
          lowBatteryThresholdPct: Math.max(5, Math.min(90, Number(body.lowBatteryThresholdPct || 20))),
          offlineGraceSeconds: Math.max(30, Math.min(86_400, Number(body.offlineGraceSeconds || 180))),
          createdAtEpochMs: nowMs,
        };
        store.state.devicePolicies[policyId] = policy;
        store.persist();
        return respond(201, { policy, serverTimeEpochMs: nowMs });
      }

      const policyAssignMatch = pathname.match(/^\/v1\/devices\/([^/]+)\/policy$/);
      if (method === 'POST' && policyAssignMatch) {
        const targetId = decodeURIComponent(policyAssignMatch[1]);
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const policyId = String(body.policyId || '').trim();
        const policy = (store.state.devicePolicies || {})[policyId];
        if (!policy || (policy.ownerChatId && policy.ownerChatId !== ownerChatId)) {
          return respond(404, { code: 'POLICY_NOT_FOUND', message: 'Policy profile not found.', requestId, serverTimeEpochMs: nowMs });
        }
        store.state.devicePolicyAssignments[targetId] = { deviceId: targetId, policyId, assignedAtEpochMs: nowMs };
        store.persist();
        return respond(200, { assigned: true, deviceId: targetId, policy, serverTimeEpochMs: nowMs });
      }

      // G4 Maintenance Windows
      if (method === 'GET' && pathname === '/v1/maintenance-windows') {
        const windows = Object.values(store.state.maintenanceWindows || {}).filter((w) => !w.ownerChatId || w.ownerChatId === ownerChatId);
        return respond(200, { windows, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/maintenance-windows') {
        const startEpochMs = Number(body.startEpochMs || nowMs);
        const endEpochMs = Number(body.endEpochMs || (nowMs + 3_600_000));
        if (endEpochMs <= startEpochMs) {
          return respond(400, { code: 'INVALID_WINDOW', message: 'endEpochMs must be after startEpochMs.', requestId, serverTimeEpochMs: nowMs });
        }
        const windowId = `mw_${nowMs}_${crypto.randomBytes(3).toString('hex')}`;
        const win = {
          windowId,
          ownerChatId,
          name: String(body.name || 'Scheduled Maintenance').slice(0, 80),
          startEpochMs,
          endEpochMs,
          suppressOfflineAlerts: body.suppressOfflineAlerts !== false,
          suppressBatteryAlerts: body.suppressBatteryAlerts !== false,
          neverSuppressSecurity: true,
          active: true,
          createdAtEpochMs: nowMs,
        };
        store.state.maintenanceWindows[windowId] = win;
        store.persist();
        return respond(201, { window: win, serverTimeEpochMs: nowMs });
      }

      const mwDeleteMatch = pathname.match(/^\/v1\/maintenance-windows\/([^/]+)$/);
      if (method === 'DELETE' && mwDeleteMatch) {
        const windowId = decodeURIComponent(mwDeleteMatch[1]);
        const win = (store.state.maintenanceWindows || {})[windowId];
        if (!win || (win.ownerChatId && win.ownerChatId !== ownerChatId)) {
          return respond(404, { code: 'WINDOW_NOT_FOUND', message: 'Maintenance window not found.', requestId, serverTimeEpochMs: nowMs });
        }
        win.active = false;
        store.persist();
        return respond(200, { deactivated: true, windowId, serverTimeEpochMs: nowMs });
      }

      // C2 + C4 + G5 Command Center (history filtering, pagination, secret-safe projection)
      if (method === 'GET' && pathname === '/v1/commands') {
        const ownedIds = new Set(getOwnedDevices(auth.device).map((d) => d.deviceId));
        const deviceFilter = String(parsedUrl.searchParams.get('deviceId') || '').trim();
        const statusFilter = String(parsedUrl.searchParams.get('status') || '').trim().toUpperCase();
        const typeFilter = String(parsedUrl.searchParams.get('commandType') || '').trim().toUpperCase();
        const fromFilter = Number(parsedUrl.searchParams.get('fromEpochMs') || 0) || 0;
        const toFilter = Number(parsedUrl.searchParams.get('toEpochMs') || 0) || 0;
        const includeResult = parsedUrl.searchParams.get('includeResult') === 'true';
        const rawLimit = Number(parsedUrl.searchParams.get('limit') ?? 50);
        const limit = Math.max(1, Math.min(200, Number.isFinite(rawLimit) ? Math.floor(rawLimit) : 50));
        const rawOffset = Number(parsedUrl.searchParams.get('offset') ?? 0);
        const offset = Math.max(0, Number.isFinite(rawOffset) ? Math.floor(rawOffset) : 0);

        const matched = Object.values(store.state.commands || {})
          .filter((c) => ownedIds.has(c.deviceId))
          .filter((c) => !deviceFilter || c.deviceId === deviceFilter)
          .filter((c) => !statusFilter || c.status === statusFilter)
          .filter((c) => !typeFilter || c.commandType === typeFilter)
          .filter((c) => !fromFilter || c.createdAtEpochMs >= fromFilter)
          .filter((c) => !toFilter || c.createdAtEpochMs <= toFilter)
          .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);

        const commands = matched.slice(offset, offset + limit).map((c) => serializeCommandHistoryEntry(c, includeResult, nowMs));
        return respond(200, {
          commands,
          total: matched.length,
          returned: commands.length,
          limit,
          offset,
          hasMore: offset + commands.length < matched.length,
          filters: {
            deviceId: deviceFilter || null,
            status: statusFilter || null,
            commandType: typeFilter || null,
            fromEpochMs: fromFilter || null,
            toEpochMs: toFilter || null,
          },
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'POST' && pathname === '/v1/commands') {
        const targetId = String(body.deviceId || auth.device.deviceId);
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const enq = commandCenter.enqueueCommand(
          {
            deviceId: targetId,
            sessionId: String(body.sessionId || auth.session?.sessionId || ''),
            ownerChatId,
            commandType: body.commandType,
            source: String(body.source || 'ANDROID'),
            payload: body.payload || {},
            autoAuthorize: Boolean(body.autoAuthorize),
            ttlMs: body.ttlMs,
          },
          nowMs,
        );
        if (!enq.ok) return respond(enq.status, { ...enq, requestId, serverTimeEpochMs: nowMs });
        return respond(201, { command: enq.command, serverTimeEpochMs: nowMs }, true);
      }

      const cmdAuthMatch = pathname.match(/^\/v1\/commands\/([^/]+)\/authorize$/);
      if (method === 'POST' && cmdAuthMatch) {
        const commandId = decodeURIComponent(cmdAuthMatch[1]);
        const cmd = (store.state.commands || {})[commandId];
        if (!cmd) return respond(404, { code: 'COMMAND_NOT_FOUND', message: 'Command not found.', requestId, serverTimeEpochMs: nowMs });
        const access = canAccessDevice(auth.device, cmd.deviceId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });

        const decision = String(body.decision || 'APPROVE').toUpperCase();
        if (decision === 'APPROVE' && cmd.requiresTotp) {
          const totpCheck = verifyOwnerTotpOrBackup(ownerChatId, body.totpCode, nowMs);
          if (!totpCheck.ok) {
            return respond(totpCheck.status, { ...totpCheck, requestId, serverTimeEpochMs: nowMs });
          }
        }
        const nextStatus = decision === 'REJECT' ? 'REJECTED' : decision === 'CANCEL' ? 'CANCELLED' : 'AUTHORIZED';
        const res = commandCenter.transitionCommand(
          commandId,
          nextStatus,
          { ownerChatId, summary: String(body.summary || `Command ${nextStatus.toLowerCase()} by owner.`) },
          nowMs,
        );
        if (!res.ok) return respond(res.status, { ...res, requestId, serverTimeEpochMs: nowMs });
        return respond(200, { command: res.command, serverTimeEpochMs: nowMs });
      }

      const cmdAckMatch = pathname.match(/^\/v1\/commands\/([^/]+)\/ack$/);
      if (method === 'POST' && cmdAckMatch) {
        const commandId = decodeURIComponent(cmdAckMatch[1]);
        const cmd = (store.state.commands || {})[commandId];
        if (!cmd) return respond(404, { code: 'COMMAND_NOT_FOUND', message: 'Command not found.', requestId, serverTimeEpochMs: nowMs });
        if (cmd.deviceId !== auth.device.deviceId) {
          return respond(403, { code: 'CROSS_DEVICE_FORBIDDEN', message: 'Only target device can acknowledge execution.', requestId, serverTimeEpochMs: nowMs });
        }
        const nextStatus = String(body.status || 'COMPLETED').toUpperCase();
        const res = commandCenter.transitionCommand(
          commandId,
          nextStatus,
          {
            summary: String(body.resultSummary || `Device updated state to ${nextStatus}`),
            result: body.result ?? null,
            errorCode: String(body.errorCode || ''),
          },
          nowMs,
        );
        if (!res.ok) return respond(res.status, { ...res, requestId, serverTimeEpochMs: nowMs });

        if (nextStatus === 'FAILED') {
          const failedDevice = store.state.devices[cmd.deviceId];
          const alertOwner = failedDevice?.pairedOperatorChatId || cmd.ownerChatId || ownerChatId;
          const pref = automationEngine.getNotificationPref(alertOwner, cmd.deviceId, 'COMMAND_FAILED');
          if (alertOwner && pref.enabled !== false && !automationEngine.isMaintenanceSuppressed(alertOwner, 'COMMAND_FAILED', nowMs)) {
            await automationEngine.raiseAlert(
              {
                ownerChatId: alertOwner,
                deviceId: cmd.deviceId,
                alertType: 'COMMAND_FAILED',
                severity: 'WARNING',
                dedupKey: `command_failed:${commandId}`,
                title: `Command Failed: ${cmd.commandType}`,
                message: `Command ${cmd.commandType} failed on ${failedDevice?.deviceModel || cmd.deviceId}: ${redactSecrets(String(body.errorCode || 'unknown error'))}.`,
              },
              nowMs,
            );
          }
        }

        if (cmd.commandType === 'NL_DEVICE_COMMAND' && cmd.ownerChatId && gateway?.tryReply) {
          const replyText = redactSecrets(String(body.resultSummary || res.command.resultSummary || `Command ${nextStatus}.`));
          await gateway.tryReply(cmd.ownerChatId, replyText);
        }

        return respond(200, { command: res.command, serverTimeEpochMs: nowMs });
      }

      // C3 + E2 + E3 Alerts & Notification Preferences
      if (method === 'GET' && pathname === '/v1/alerts') {
        const alerts = Object.values(store.state.alertEvents || {})
          .filter((a) => !a.ownerChatId || a.ownerChatId === ownerChatId || (a.deviceId && a.deviceId === auth.device.deviceId))
          .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);
        return respond(200, { alerts, serverTimeEpochMs: nowMs });
      }

      const alertAckMatch = pathname.match(/^\/v1\/alerts\/([^/]+)\/ack$/);
      if (method === 'POST' && alertAckMatch) {
        const alertId = decodeURIComponent(alertAckMatch[1]);
        const alert = (store.state.alertEvents || {})[alertId];
        if (!alert || (alert.ownerChatId && alert.ownerChatId !== ownerChatId)) {
          return respond(404, { code: 'ALERT_NOT_FOUND', message: 'Alert not found.', requestId, serverTimeEpochMs: nowMs });
        }
        alert.state = 'ACKNOWLEDGED';
        alert.acknowledgedAtEpochMs = nowMs;
        store.persist();
        return respond(200, { alert, serverTimeEpochMs: nowMs });
      }

      if (method === 'GET' && pathname === '/v1/notification-preferences') {
        const prefs = Object.values(store.state.notificationPreferences || {}).filter((p) => p.ownerChatId === ownerChatId);
        return respond(200, { preferences: prefs, serverTimeEpochMs: nowMs });
      }

      if (method === 'PUT' && pathname === '/v1/notification-preferences') {
        const targetDeviceId = String(body.deviceId || '*');
        if (targetDeviceId !== '*') {
          const access = canAccessDevice(auth.device, targetDeviceId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
          if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        }
        const alertType = String(body.alertType || 'ALL').toUpperCase();
        const prefId = `${ownerChatId}:${targetDeviceId}:${alertType}`;
        const pref = {
          prefId,
          ownerChatId,
          deviceId: targetDeviceId,
          alertType,
          enabled: body.enabled !== false,
          batteryThresholdPct: Math.max(5, Math.min(90, Number(body.batteryThresholdPct ?? 20))),
          hysteresisPct: Math.max(1, Math.min(25, Number(body.hysteresisPct ?? 5))),
          offlineGraceMs: Math.max(30_000, Math.min(86_400_000, Number(body.offlineGraceMs ?? 180_000))),
          dailyReportEnabled: Boolean(body.dailyReportEnabled),
          weeklyReportEnabled: Boolean(body.weeklyReportEnabled),
          reportHourUtc: Math.max(0, Math.min(23, Number(body.reportHourUtc ?? 8))),
          updatedAtEpochMs: nowMs,
        };
        store.state.notificationPreferences[prefId] = pref;
        store.persist();
        return respond(200, { preference: pref, serverTimeEpochMs: nowMs });
      }

      // D1 + D3 + D4 Security Center (2FA TOTP, Grants, Suspicious Activity)
      if (method === 'GET' && pathname === '/v1/security/status') {
        const factor = (store.state.ownerSecurityFactors || {})[ownerChatId];
        const grants = Object.values(store.state.timeLimitedGrants || {}).filter((g) => g.ownerChatId === ownerChatId);
        const events = Object.values(store.state.securityEvents || {})
          .filter((e) => !e.ownerChatId || e.ownerChatId === ownerChatId)
          .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);
        return respond(200, {
          totpEnrolled: Boolean(factor?.totpSecretEncrypted),
          totpVerified: Boolean(factor?.totpVerified),
          totpEnabled: Boolean(factor?.totpEnabled),
          remainingBackupCodes: (factor?.backupCodeHashes || []).length,
          lockedUntilEpochMs: Number(factor?.lockedUntilEpochMs || 0),
          activeGrants: grants.filter((g) => !g.revoked && g.expiresAtEpochMs > nowMs),
          securityEvents: events.slice(0, 50),
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'POST' && pathname === '/v1/security/totp/enroll') {
        const secretBase32 = generateTotpSecretBase32();
        const backupCodes = generateBackupCodes(8);
        store.state.ownerSecurityFactors[ownerChatId] = {
          ownerChatId,
          totpSecretEncrypted: encryptSecretString(secretBase32, config.tokenSecret),
          totpEnabled: false,
          totpVerified: false,
          backupCodeHashes: backupCodes.map((c) => sha256Hex(c)),
          failedAttempts: 0,
          lockedUntilEpochMs: 0,
          updatedAtEpochMs: nowMs,
        };
        store.recordAudit(
          {
            category: 'SECURITY',
            severity: 'INFO',
            deviceId: auth.device.deviceId,
            title: 'Owner 2FA (TOTP) Enrollment Started',
            detail: 'Generated new RFC 6238 TOTP secret & 8 single-use backup codes; awaiting verification.',
          },
          nowMs,
        );
        return respond(200, {
          enrolled: true,
          verified: false,
          secretBase32,
          otpauthUri: buildOtpAuthUri({ accountLabel: `TARMS:${ownerChatId}`, secretBase32 }),
          backupCodes,
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'POST' && pathname === '/v1/security/totp/verify') {
        const res = verifyOwnerTotpOrBackup(ownerChatId, body.code, nowMs);
        if (!res.ok) return respond(res.status, { ...res, requestId, serverTimeEpochMs: nowMs });
        return respond(200, { verified: true, totpEnabled: true, ...res, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/security/totp/disable') {
        const res = verifyOwnerTotpOrBackup(ownerChatId, body.code, nowMs);
        if (!res.ok) return respond(res.status, { ...res, requestId, serverTimeEpochMs: nowMs });
        delete store.state.ownerSecurityFactors[ownerChatId];
        store.recordAudit(
          {
            category: 'SECURITY',
            severity: 'WARNING',
            deviceId: auth.device.deviceId,
            title: 'Owner 2FA (TOTP) Disabled',
            detail: 'Owner verified TOTP and disabled 2FA protection.',
          },
          nowMs,
        );
        return respond(200, { disabled: true, serverTimeEpochMs: nowMs });
      }

      if (method === 'GET' && pathname === '/v1/security/events') {
        const events = Object.values(store.state.securityEvents || {})
          .filter((e) => !e.ownerChatId || e.ownerChatId === ownerChatId)
          .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);
        return respond(200, { events, serverTimeEpochMs: nowMs });
      }

      const secEvAckMatch = pathname.match(/^\/v1\/security\/events\/([^/]+)\/ack$/);
      if (method === 'POST' && secEvAckMatch) {
        const eventId = decodeURIComponent(secEvAckMatch[1]);
        const ev = (store.state.securityEvents || {})[eventId];
        if (!ev || (ev.ownerChatId && ev.ownerChatId !== ownerChatId)) {
          return respond(404, { code: 'SECURITY_EVENT_NOT_FOUND', message: 'Security event not found.', requestId, serverTimeEpochMs: nowMs });
        }
        ev.acknowledged = true;
        store.persist();
        return respond(200, { event: ev, serverTimeEpochMs: nowMs });
      }

      if (method === 'GET' && pathname === '/v1/grants') {
        const grants = Object.values(store.state.timeLimitedGrants || {})
          .filter((g) => g.ownerChatId === ownerChatId)
          .sort((a, b) => b.grantedAtEpochMs - a.grantedAtEpochMs);
        return respond(200, { grants, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/grants') {
        const targetId = String(body.deviceId || auth.device.deviceId);
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const scope = String(body.scope || 'GUIDED_SCREEN_SHARE').trim();
        const durationMinutes = Math.max(1, Math.min(240, Number(body.durationMinutes || 15)));
        const grantId = `grt_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
        const grant = {
          grantId,
          deviceId: targetId,
          ownerChatId,
          granteeLabel: String(body.granteeLabel || 'Support Technician').slice(0, 80),
          scope,
          grantedAtEpochMs: nowMs,
          expiresAtEpochMs: nowMs + durationMinutes * 60_000,
          revoked: false,
          reason: String(body.reason || 'Time-limited support window').slice(0, 200),
        };
        store.state.timeLimitedGrants[grantId] = grant;
        store.persist();
        return respond(201, { grant, serverTimeEpochMs: nowMs });
      }

      const grantRevokeMatch = pathname.match(/^\/v1\/grants\/([^/]+)\/revoke$/);
      if (method === 'POST' && grantRevokeMatch) {
        const grantId = decodeURIComponent(grantRevokeMatch[1]);
        const grant = (store.state.timeLimitedGrants || {})[grantId];
        if (!grant || grant.ownerChatId !== ownerChatId) {
          return respond(404, { code: 'GRANT_NOT_FOUND', message: 'Grant not found.', requestId, serverTimeEpochMs: nowMs });
        }
        grant.revoked = true;
        grant.reason = String(body.reason || 'Revoked by owner');
        store.persist();
        return respond(200, { grant, serverTimeEpochMs: nowMs });
      }

      // E1 + E4 + G3 Automation & Signed Canonical Reports
      if (method === 'POST' && pathname === '/v1/automation/tick') {
        const summary = await automationEngine.runTick(nowMs);
        return respond(200, { ...summary, serverTimeEpochMs: nowMs });
      }

      if (method === 'GET' && pathname === '/v1/reports') {
        const reports = Object.values(store.state.reportRuns || {})
          .filter((r) => !r.ownerChatId || r.ownerChatId === ownerChatId)
          .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs);
        return respond(200, {
          reports,
          serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'POST' && pathname === '/v1/reports/generate') {
        const targetId = body.deviceId ? String(body.deviceId) : '';
        if (targetId) {
          const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
          if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        }
        const run = automationEngine.generateSignedReport({
          ownerChatId,
          deviceId: targetId,
          cadence: String(body.cadence || 'ON_DEMAND'),
          nowMs,
        });
        return respond(201, {
          report: run,
          serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'POST' && pathname === '/v1/reports/verify') {
        const report = body.report && typeof body.report === 'object'
          ? body.report
          : (store.state.reportRuns || {})[String(body.runId || '')];
        if (!report || !report.summary) {
          return respond(404, { code: 'REPORT_NOT_FOUND', message: 'Report payload or runId not found.', requestId, serverTimeEpochMs: nowMs });
        }
        const canonical = canonicalJsonStringify(report.summary);
        const computedDigest = sha256Hex(canonical);
        const digestMatches = computedDigest === report.signedDigestHex;
        const signatureValid = Boolean(
          digestMatches &&
          verifyEcdsaSha256Signature(canonical, report.signatureBase64, signingKeyPair.publicKeyBase64),
        );
        return respond(200, {
          valid: signatureValid,
          digestMatches,
          computedDigest,
          signedDigestHex: report.signedDigestHex,
          serverSigningPublicKeyBase64: signingKeyPair.publicKeyBase64,
          serverTimeEpochMs: nowMs,
        });
      }

      if (method === 'GET' && pathname === '/v1/reports/schedules') {
        const schedules = Object.values(store.state.scheduledReports || {}).filter((s) => s.ownerChatId === ownerChatId);
        return respond(200, { schedules, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/reports/schedules') {
        const cadence = String(body.cadence || 'DAILY').toUpperCase() === 'WEEKLY' ? 'WEEKLY' : 'DAILY';
        const targetId = String(body.deviceId || '*');
        if (targetId !== '*') {
          const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
          if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        }
        const reportId = `sched_${nowMs}_${crypto.randomBytes(3).toString('hex')}`;
        const intervalMs = cadence === 'WEEKLY' ? 7 * 86_400_000 : 86_400_000;
        const sched = {
          reportId,
          ownerChatId,
          deviceId: targetId,
          cadence,
          nextRunEpochMs: Number(body.nextRunEpochMs || (nowMs + intervalMs)),
          lastRunEpochMs: null,
          enabled: body.enabled !== false,
          createdAtEpochMs: nowMs,
        };
        store.state.scheduledReports[reportId] = sched;
        store.persist();
        return respond(201, { schedule: sched, serverTimeEpochMs: nowMs });
      }

      // G6 Unified Session Timeline
      const sessTimelineMatch = pathname.match(/^\/v1\/sessions\/([^/]+)\/timeline$/);
      if (method === 'GET' && sessTimelineMatch) {
        const sessionId = decodeURIComponent(sessTimelineMatch[1]);
        const sess = store.state.sessions[sessionId];
        if (!sess) return respond(404, { code: 'SESSION_NOT_FOUND', message: 'Session not found.', requestId, serverTimeEpochMs: nowMs });
        const access = canAccessDevice(auth.device, sess.deviceId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const events = (store.state.sessionTimelineEvents || [])
          .filter((e) => e.sessionId === sessionId)
          .sort((a, b) => b.timestampEpochMs - a.timestampEpochMs);
        return respond(200, { sessionId, deviceId: sess.deviceId, events, serverTimeEpochMs: nowMs });
      }

      const devTimelineMatch = pathname.match(/^\/v1\/devices\/([^/]+)\/timeline$/);
      if (method === 'GET' && devTimelineMatch) {
        const targetId = decodeURIComponent(devTimelineMatch[1]);
        const access = canAccessDevice(auth.device, targetId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });
        const events = (store.state.sessionTimelineEvents || [])
          .filter((e) => e.deviceId === targetId)
          .sort((a, b) => b.timestampEpochMs - a.timestampEpochMs)
          .slice(0, 200);
        return respond(200, { deviceId: targetId, events, serverTimeEpochMs: nowMs });
      }

      // F1 WebRTC Screen Sharing Signaling & STUN/TURN REST Credentials
      const isSupportSessionActiveForWebRtc = (sessionId) => {
        const s = store.state.sessions[sessionId];
        return Boolean(
          s &&
          !s.revoked &&
          nowMs < s.expiresAtEpochMs &&
          Array.isArray(s.activeScopes) &&
          s.activeScopes.includes('GUIDED_SCREEN_SHARE'),
        );
      };

      if (method === 'GET' && pathname === '/v1/webrtc/ice-config') {
        return respond(200, { ...getIceConfig(nowMs, auth.device.deviceId), serverTimeEpochMs: nowMs });
      }

      if (method === 'GET' && pathname === '/v1/webrtc/sessions') {
        const ownedIds = new Set(getOwnedDevices(auth.device).map((d) => d.deviceId));
        const deviceFilter = String(parsedUrl.searchParams.get('deviceId') || '').trim();
        let mutated = false;
        const sessions = Object.values(store.state.webrtcSessions || {})
          .filter((ws) => ownedIds.has(ws.deviceId) && (!deviceFilter || ws.deviceId === deviceFilter))
          .map((ws) => {
            if (ws.state !== 'CLOSED' && (!isSupportSessionActiveForWebRtc(ws.sessionId) || nowMs >= ws.expiresAtEpochMs)) {
              const parent = store.state.sessions[ws.sessionId];
              ws.state = 'CLOSED';
              ws.closedReason = parent?.revoked ? 'Parent support session revoked' : 'Support or WebRTC session expired';
              ws.updatedAtEpochMs = nowMs;
              mutated = true;
            }
            return ws;
          })
          .filter((ws) => ws.state !== 'CLOSED')
          .sort((a, b) => b.updatedAtEpochMs - a.updatedAtEpochMs);
        if (mutated) store.persist();
        return respond(200, { webrtcSessions: sessions, serverTimeEpochMs: nowMs });
      }

      if (method === 'POST' && pathname === '/v1/webrtc/sessions/offer') {
        const sessionId = String(body.sessionId || auth.session?.sessionId || '');
        const session = store.state.sessions[sessionId];
        if (!session || session.deviceId !== auth.device.deviceId || (auth.session && auth.session.sessionId !== sessionId) || session.revoked || nowMs >= session.expiresAtEpochMs) {
          return respond(403, { code: 'SESSION_INVALID', message: 'Active non-expired session required for WebRTC signaling.', requestId, serverTimeEpochMs: nowMs });
        }
        if (!session.activeScopes.includes('GUIDED_SCREEN_SHARE')) {
          return respond(403, { code: 'SCOPE_NOT_AUTHORIZED', message: 'GUIDED_SCREEN_SHARE scope is required.', requestId, serverTimeEpochMs: nowMs });
        }
        if (body.consentGranted !== true) {
          return respond(403, { code: 'SCREEN_SHARE_CONSENT_REQUIRED', message: 'Explicit MediaProjection owner consent required.', requestId, serverTimeEpochMs: nowMs });
        }
        const offerSdp = String(body.offerSdp || '').trim();
        if (!offerSdp || !offerSdp.includes('v=0') || offerSdp.length > 65_536) {
          return respond(400, { code: 'OFFER_SDP_REQUIRED', message: 'Valid SDP offer payload is required.', requestId, serverTimeEpochMs: nowMs });
        }
        const iceConfig = getIceConfig(nowMs, auth.device.deviceId);
        const webrtcId = `rtc_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
        const ws = {
          webrtcId,
          sessionId,
          deviceId: auth.device.deviceId,
          ownerChatId,
          state: 'OFFER_CREATED',
          offerSdp,
          answerSdp: '',
          iceConfig,
          turnConfigured: iceConfig.turnConfigured,
          createdAtEpochMs: nowMs,
          updatedAtEpochMs: nowMs,
          expiresAtEpochMs: Math.min(session.expiresAtEpochMs, nowMs + 900_000),
          closedReason: '',
        };
        store.state.webrtcSessions[webrtcId] = ws;
        store.appendTimelineEvent(
          {
            sessionId,
            deviceId: auth.device.deviceId,
            eventType: 'WEBRTC_OFFER_CREATED',
            actor: 'DEVICE',
            summary: `Created WebRTC signaling channel ${webrtcId.slice(0, 12)}… (TURN=${iceConfig.turnConfigured}).`,
          },
          nowMs,
        );
        return respond(201, { webrtcSession: ws, iceConfig, serverTimeEpochMs: nowMs });
      }

      const rtcMatch = pathname.match(/^\/v1\/webrtc\/sessions\/([^/]+)(?:\/(answer|ice|close))?$/);
      if (rtcMatch) {
        const webrtcId = decodeURIComponent(rtcMatch[1]);
        const action = rtcMatch[2] || '';
        const ws = (store.state.webrtcSessions || {})[webrtcId];
        if (!ws) return respond(404, { code: 'WEBRTC_NOT_FOUND', message: 'WebRTC signaling session not found.', requestId, serverTimeEpochMs: nowMs });
        const access = canAccessDevice(auth.device, ws.deviceId, (ev) => automationEngine.evaluateSuspiciousActivity(ev, nowMs));
        if (!access.ok) return respond(access.status, { ...access, requestId, serverTimeEpochMs: nowMs });

        if (ws.state !== 'CLOSED' && (!isSupportSessionActiveForWebRtc(ws.sessionId) || nowMs >= ws.expiresAtEpochMs)) {
          const parent = store.state.sessions[ws.sessionId];
          ws.state = 'CLOSED';
          ws.closedReason = parent?.revoked
            ? 'Parent support session revoked'
            : !parent?.activeScopes?.includes('GUIDED_SCREEN_SHARE')
              ? 'GUIDED_SCREEN_SHARE scope no longer active'
              : 'Parent support session or WebRTC channel expired';
          ws.updatedAtEpochMs = nowMs;
          store.persist();
        }

        if (method === 'GET' && !action) {
          const candidates = Object.values(store.state.webrtcIceCandidates || {}).filter((c) => c.webrtcId === webrtcId);
          const freshIce = ws.state === 'CLOSED'
            ? null
            : (ws.iceConfig && ws.iceConfig.expiresAtEpochMs > nowMs ? ws.iceConfig : getIceConfig(nowMs, auth.device.deviceId));
          return respond(200, {
            webrtcSession: ws,
            iceConfig: freshIce,
            iceCandidates: candidates,
            serverTimeEpochMs: nowMs,
          });
        }

        if (method === 'POST' && action === 'answer') {
          if (ws.state === 'CLOSED' || nowMs >= ws.expiresAtEpochMs || !isSupportSessionActiveForWebRtc(ws.sessionId)) {
            return respond(409, { code: 'WEBRTC_CLOSED_OR_EXPIRED', message: 'WebRTC signaling session is closed, revoked, or expired.', requestId, serverTimeEpochMs: nowMs });
          }
          const answerSdp = String(body.answerSdp || '').trim();
          if (!answerSdp || !answerSdp.includes('v=0') || answerSdp.length > 65_536) {
            return respond(400, { code: 'ANSWER_SDP_REQUIRED', message: 'Valid answerSdp is required.', requestId, serverTimeEpochMs: nowMs });
          }
          ws.answerSdp = answerSdp;
          ws.state = 'ANSWER_SET';
          ws.updatedAtEpochMs = nowMs;
          store.appendTimelineEvent(
            {
              sessionId: ws.sessionId,
              deviceId: ws.deviceId,
              eventType: 'WEBRTC_ANSWER_SET',
              actor: 'OPERATOR',
              summary: `Remote peer set WebRTC SDP answer on ${webrtcId.slice(0, 12)}…`,
            },
            nowMs,
          );
          return respond(200, { webrtcSession: ws, serverTimeEpochMs: nowMs });
        }

        if (method === 'POST' && action === 'ice') {
          if (ws.state === 'CLOSED' || nowMs >= ws.expiresAtEpochMs || !isSupportSessionActiveForWebRtc(ws.sessionId)) {
            return respond(409, { code: 'WEBRTC_CLOSED_OR_EXPIRED', message: 'WebRTC signaling session is closed, revoked, or expired.', requestId, serverTimeEpochMs: nowMs });
          }
          const senderRole = String(body.senderRole || 'DEVICE').trim().toUpperCase();
          if (!['DEVICE', 'OPERATOR', 'VIEWER'].includes(senderRole)) {
            return respond(400, { code: 'INVALID_SENDER_ROLE', message: 'senderRole must be DEVICE, OPERATOR, or VIEWER.', requestId, serverTimeEpochMs: nowMs });
          }
          const candObj = body.candidate;
          const candLine = typeof candObj === 'object' && candObj !== null ? String(candObj.candidate || '').trim() : '';
          if (!candLine || candLine.length > 2048) {
            return respond(400, { code: 'INVALID_ICE_CANDIDATE', message: 'Valid ICE candidate string is required.', requestId, serverTimeEpochMs: nowMs });
          }
          const candidateId = `ice_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
          const rec = {
            candidateId,
            webrtcId,
            senderRole,
            candidate: {
              sdpMid: String(candObj.sdpMid ?? '0').slice(0, 64),
              sdpMLineIndex: Number.isFinite(Number(candObj.sdpMLineIndex)) ? Math.max(0, Math.trunc(Number(candObj.sdpMLineIndex))) : 0,
              candidate: candLine,
            },
            createdAtEpochMs: nowMs,
          };
          store.state.webrtcIceCandidates[candidateId] = rec;
          ws.updatedAtEpochMs = nowMs;
          store.persist();
          return respond(201, { iceCandidate: rec, serverTimeEpochMs: nowMs });
        }

        if (method === 'POST' && action === 'close') {
          ws.state = 'CLOSED';
          ws.closedReason = redactSecrets(String(body.reason || 'Closed by owner'));
          ws.updatedAtEpochMs = nowMs;
          const sess = store.state.sessions[ws.sessionId];
          if (sess) sess.screenShareActive = false;
          store.appendTimelineEvent(
            {
              sessionId: ws.sessionId,
              deviceId: ws.deviceId,
              eventType: 'WEBRTC_CLOSED',
              actor: 'OWNER',
              summary: `Closed WebRTC signaling ${webrtcId.slice(0, 12)}…: ${ws.closedReason}`,
            },
            nowMs,
          );
          return respond(200, { webrtcSession: ws, serverTimeEpochMs: nowMs });
        }
      }

      return null;
    },
  };
}
