import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { openDatabase, verifyDatabaseReadiness } from './db.js';
import { redactSecrets } from './security.js';

const EMPTY_STATE = () => ({
  schemaVersion: 3,
  devices: {},
  pairingChallenges: {},
  consumedCodeHashes: {},
  sessions: {},
  diagnosticRequests: {},
  uninstallRequests: {},
  serverMetadata: {},
  telegramConnections: {},
  processedTelegramUpdates: {},
  idempotency: {},
  auditEvents: [],
});

export class SqliteStore {
  constructor(dbPath = './data/tarms.db', { legacyJsonPath = null, now = () => Date.now() } = {}) {
    this.dbPath = dbPath;
    this.now = now;
    const { db, migrationsApplied } = openDatabase(dbPath, { now });
    this.db = db;
    this.migrationsApplied = migrationsApplied;
    this.state = EMPTY_STATE();
    this.load();
    this.maybeImportLegacyJson(legacyJsonPath);
  }

  maybeImportLegacyJson(legacyJsonPath) {
    if (!legacyJsonPath || !fs.existsSync(legacyJsonPath)) return;
    if (Object.keys(this.state.devices).length > 0 || Object.keys(this.state.telegramConnections).length > 0) {
      return;
    }
    try {
      const parsed = JSON.parse(fs.readFileSync(legacyJsonPath, 'utf8'));
      this.state = { ...EMPTY_STATE(), ...parsed, schemaVersion: 3 };
      this.persist();
    } catch {
    }
  }

  load() {
    const next = EMPTY_STATE();

    for (const r of this.db.prepare('SELECT * FROM devices').all()) {
      next.devices[r.device_id] = {
        deviceId: r.device_id,
        deviceModel: r.device_model,
        androidRelease: r.android_release,
        sdkInt: r.sdk_int,
        publicKeyAlgorithm: r.public_key_algorithm,
        devicePublicKeyBase64: r.device_public_key_base64,
        publicKeyFingerprint: r.public_key_fingerprint,
        appVersion: r.app_version,
        deviceTokenHash: r.device_token_hash,
        pairedOperatorChatId: r.paired_operator_chat_id,
        registeredAtEpochMs: r.registered_at_epoch_ms,
        status: r.status,
      };
    }

    for (const r of this.db.prepare('SELECT * FROM pairing_challenges').all()) {
      next.pairingChallenges[r.device_id] = {
        pairingRequestId: r.pairing_request_id,
        deviceId: r.device_id,
        codeHash: r.code_hash,
        expiresAtEpochMs: r.expires_at_epoch_ms,
        attemptsUsed: r.attempts_used,
        maxAttempts: r.max_attempts,
        lockedUntilEpochMs: r.locked_until_epoch_ms,
        consumed: Boolean(r.consumed),
        issuedAtEpochMs: r.issued_at_epoch_ms,
      };
    }

    for (const r of this.db.prepare('SELECT * FROM consumed_code_hashes').all()) {
      next.consumedCodeHashes[r.code_hash] = r.consumed_at_epoch_ms;
    }

    for (const r of this.db.prepare('SELECT * FROM sessions').all()) {
      next.sessions[r.session_id] = {
        sessionId: r.session_id,
        deviceId: r.device_id,
        pairingSessionId: r.pairing_session_id,
        operatorLabel: r.operator_label,
        operatorChatId: r.operator_chat_id,
        sessionTokenHash: r.session_token_hash,
        refreshTokenHash: r.refresh_token_hash,
        grantedScopes: safeJsonParse(r.granted_scopes_json, []),
        activeScopes: safeJsonParse(r.active_scopes_json, []),
        startedAtEpochMs: r.started_at_epoch_ms,
        expiresAtEpochMs: r.expires_at_epoch_ms,
        tokenExpiresAtEpochMs: r.token_expires_at_epoch_ms,
        lastHeartbeatEpochMs: r.last_heartbeat_epoch_ms,
        status: r.status,
        isSessionStarted: Boolean(r.is_session_started),
        revoked: Boolean(r.revoked),
        revocationReason: r.revocation_reason,
        screenShareActive: Boolean(r.screen_share_active),
      };
    }

    for (const r of this.db.prepare('SELECT * FROM diagnostic_requests').all()) {
      next.diagnosticRequests[r.request_id] = {
        requestId: r.request_id,
        deviceId: r.device_id,
        sessionId: r.session_id,
        requestedScope: r.requested_scope,
        reason: r.reason,
        requestedByOperator: r.requested_by_operator,
        issuedAtEpochMs: r.issued_at_epoch_ms,
        expiresAtEpochMs: r.expires_at_epoch_ms,
        completedAtEpochMs: r.completed_at_epoch_ms || undefined,
        serverAuthorized: Boolean(r.server_authorized),
        status: r.status,
        snapshot: r.snapshot_json ? safeJsonParse(r.snapshot_json, null) : null,
      };
    }

    for (const r of this.db.prepare('SELECT * FROM uninstall_requests').all()) {
      next.uninstallRequests[r.request_id] = {
        requestId: r.request_id,
        confirmId: r.confirm_id,
        deviceId: r.device_id,
        sessionId: r.session_id,
        requestedByChatId: r.requested_by_chat_id,
        requestedByOperator: r.requested_by_operator,
        targetPackageName: r.target_package_name,
        reason: r.reason,
        nonce: r.nonce,
        issuedAtEpochMs: r.issued_at_epoch_ms,
        confirmExpiresAtEpochMs: r.confirm_expires_at_epoch_ms,
        expiresAtEpochMs: r.expires_at_epoch_ms,
        confirmedAtEpochMs: r.confirmed_at_epoch_ms || undefined,
        completedAtEpochMs: r.completed_at_epoch_ms || undefined,
        serverSignatureBase64: r.server_signature_base64 || '',
        status: r.status,
        outcomeDetail: r.outcome_detail || '',
      };
    }

    for (const r of this.db.prepare('SELECT * FROM server_metadata').all()) {
      next.serverMetadata[r.meta_key] = r.meta_value;
    }

    for (const r of this.db.prepare('SELECT * FROM telegram_connections').all()) {
      next.telegramConnections[r.conn_hash] = {
        connHash: r.conn_hash,
        encryptedBotToken: r.encrypted_bot_token,
        chatId: r.chat_id,
        chatIdMasked: r.chat_id_masked,
        botId: r.bot_id,
        botUsername: r.bot_username,
        botDisplayName: r.bot_display_name,
        chatTitle: r.chat_title,
        chatType: r.chat_type,
        createdAtEpochMs: r.created_at_epoch_ms,
        verifiedAtEpochMs: r.verified_at_epoch_ms,
        revoked: Boolean(r.revoked),
      };
    }

    for (const r of this.db.prepare('SELECT * FROM processed_telegram_updates').all()) {
      next.processedTelegramUpdates[r.update_key] = r.processed_at_epoch_ms;
    }

    for (const r of this.db.prepare('SELECT * FROM idempotency_records').all()) {
      next.idempotency[r.idem_key] = {
        statusCode: r.status_code,
        body: safeJsonParse(r.body_json, {}),
        expiresAtEpochMs: r.expires_at_epoch_ms,
      };
    }

    for (const r of this.db.prepare('SELECT * FROM audit_events ORDER BY timestamp_epoch_ms DESC, seq ASC').all()) {
      next.auditEvents.push({
        id: r.id,
        timestampEpochMs: r.timestamp_epoch_ms,
        category: r.category,
        severity: r.severity,
        deviceId: r.device_id,
        sessionId: r.session_id,
        title: r.title,
        detail: r.detail,
      });
    }

    this.state = next;
  }

  persist() {
    this.db.exec('BEGIN IMMEDIATE;');
    try {
      this.db.exec(`
        DELETE FROM uninstall_requests;
        DELETE FROM diagnostic_requests;
        DELETE FROM pairing_challenges;
        DELETE FROM sessions;
        DELETE FROM devices;
        DELETE FROM consumed_code_hashes;
        DELETE FROM telegram_connections;
        DELETE FROM processed_telegram_updates;
        DELETE FROM idempotency_records;
        DELETE FROM audit_events;
        DELETE FROM server_metadata;
      `);

      const insertDevice = this.db.prepare(`
        INSERT INTO devices (
          device_id, device_model, android_release, sdk_int, public_key_algorithm,
          device_public_key_base64, public_key_fingerprint, app_version, device_token_hash,
          paired_operator_chat_id, registered_at_epoch_ms, status
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const d of Object.values(this.state.devices)) {
        insertDevice.run(
          String(d.deviceId),
          String(d.deviceModel || 'Android Device'),
          String(d.androidRelease || 'unknown'),
          Number(d.sdkInt || 0),
          String(d.publicKeyAlgorithm || 'SHA256withECDSA'),
          String(d.devicePublicKeyBase64 || ''),
          String(d.publicKeyFingerprint || ''),
          String(d.appVersion || '1.0.0'),
          String(d.deviceTokenHash || ''),
          String(d.pairedOperatorChatId || ''),
          Number(d.registeredAtEpochMs || 0),
          d.status === 'UNPAIRED' ? 'UNPAIRED' : 'ACTIVE',
        );
      }

      const insertChallenge = this.db.prepare(`
        INSERT INTO pairing_challenges (
          device_id, pairing_request_id, code_hash, expires_at_epoch_ms,
          attempts_used, max_attempts, locked_until_epoch_ms, consumed, issued_at_epoch_ms
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const c of Object.values(this.state.pairingChallenges)) {
        if (!this.state.devices[c.deviceId]) continue;
        insertChallenge.run(
          String(c.deviceId),
          String(c.pairingRequestId),
          String(c.codeHash),
          Number(c.expiresAtEpochMs || 0),
          Number(c.attemptsUsed || 0),
          Number(c.maxAttempts || 3),
          Number(c.lockedUntilEpochMs || 0),
          c.consumed ? 1 : 0,
          Number(c.issuedAtEpochMs || 0),
        );
      }

      const insertConsumed = this.db.prepare(`
        INSERT INTO consumed_code_hashes (code_hash, consumed_at_epoch_ms) VALUES (?, ?)
      `);
      for (const [codeHash, ts] of Object.entries(this.state.consumedCodeHashes)) {
        insertConsumed.run(String(codeHash), Number(ts || 0));
      }

      const insertSession = this.db.prepare(`
        INSERT INTO sessions (
          session_id, device_id, pairing_session_id, operator_label, operator_chat_id,
          session_token_hash, refresh_token_hash, granted_scopes_json, active_scopes_json,
          started_at_epoch_ms, expires_at_epoch_ms, token_expires_at_epoch_ms,
          last_heartbeat_epoch_ms, status, is_session_started, revoked, revocation_reason,
          screen_share_active
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const s of Object.values(this.state.sessions)) {
        if (!this.state.devices[s.deviceId]) continue;
        insertSession.run(
          String(s.sessionId),
          String(s.deviceId),
          String(s.pairingSessionId || s.sessionId),
          String(s.operatorLabel || 'Authorized Operator'),
          String(s.operatorChatId || ''),
          String(s.sessionTokenHash || ''),
          String(s.refreshTokenHash || ''),
          JSON.stringify(s.grantedScopes || []),
          JSON.stringify(s.activeScopes || []),
          Number(s.startedAtEpochMs || 0),
          Number(s.expiresAtEpochMs || 0),
          Number(s.tokenExpiresAtEpochMs || 0),
          Number(s.lastHeartbeatEpochMs || 0),
          String(s.status || 'PAIRED'),
          s.isSessionStarted ? 1 : 0,
          s.revoked ? 1 : 0,
          String(s.revocationReason || ''),
          s.screenShareActive ? 1 : 0,
        );
      }

      const insertDiag = this.db.prepare(`
        INSERT INTO diagnostic_requests (
          request_id, device_id, session_id, requested_scope, reason, requested_by_operator,
          issued_at_epoch_ms, expires_at_epoch_ms, completed_at_epoch_ms, server_authorized,
          status, snapshot_json
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const r of Object.values(this.state.diagnosticRequests)) {
        if (!this.state.devices[r.deviceId] || !this.state.sessions[r.sessionId]) continue;
        insertDiag.run(
          String(r.requestId),
          String(r.deviceId),
          String(r.sessionId),
          String(r.requestedScope || 'DIAGNOSTICS_READ_ONLY'),
          String(r.reason || ''),
          String(r.requestedByOperator || ''),
          Number(r.issuedAtEpochMs || 0),
          Number(r.expiresAtEpochMs || 0),
          r.completedAtEpochMs != null ? Number(r.completedAtEpochMs) : null,
          r.serverAuthorized === false ? 0 : 1,
          String(r.status || 'PENDING_OWNER_APPROVAL'),
          r.snapshot ? JSON.stringify(r.snapshot) : null,
        );
      }

      const insertUninstall = this.db.prepare(`
        INSERT INTO uninstall_requests (
          request_id, confirm_id, device_id, session_id, requested_by_chat_id,
          requested_by_operator, target_package_name, reason, nonce,
          issued_at_epoch_ms, confirm_expires_at_epoch_ms, expires_at_epoch_ms,
          confirmed_at_epoch_ms, completed_at_epoch_ms, server_signature_base64,
          status, outcome_detail
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const u of Object.values(this.state.uninstallRequests || {})) {
        if (!this.state.devices[u.deviceId] || !this.state.sessions[u.sessionId]) continue;
        insertUninstall.run(
          String(u.requestId),
          String(u.confirmId),
          String(u.deviceId),
          String(u.sessionId),
          String(u.requestedByChatId || ''),
          String(u.requestedByOperator || ''),
          String(u.targetPackageName || 'com.tarms.app'),
          String(u.reason || ''),
          String(u.nonce || ''),
          Number(u.issuedAtEpochMs || 0),
          Number(u.confirmExpiresAtEpochMs || 0),
          Number(u.expiresAtEpochMs || 0),
          u.confirmedAtEpochMs != null ? Number(u.confirmedAtEpochMs) : null,
          u.completedAtEpochMs != null ? Number(u.completedAtEpochMs) : null,
          String(u.serverSignatureBase64 || ''),
          String(u.status || 'AWAITING_TELEGRAM_CONFIRM'),
          String(u.outcomeDetail || ''),
        );
      }

      const insertMeta = this.db.prepare(`
        INSERT INTO server_metadata (meta_key, meta_value) VALUES (?, ?)
      `);
      for (const [k, v] of Object.entries(this.state.serverMetadata || {})) {
        insertMeta.run(String(k), String(v));
      }

      const insertTgConn = this.db.prepare(`
        INSERT INTO telegram_connections (
          conn_hash, encrypted_bot_token, chat_id, chat_id_masked, bot_id, bot_username,
          bot_display_name, chat_title, chat_type, created_at_epoch_ms, verified_at_epoch_ms, revoked
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const c of Object.values(this.state.telegramConnections)) {
        insertTgConn.run(
          String(c.connHash),
          String(c.encryptedBotToken || ''),
          String(c.chatId || ''),
          String(c.chatIdMasked || ''),
          Number(c.botId || 0),
          String(c.botUsername || ''),
          String(c.botDisplayName || ''),
          String(c.chatTitle || ''),
          String(c.chatType || 'private'),
          Number(c.createdAtEpochMs || 0),
          Number(c.verifiedAtEpochMs || 0),
          c.revoked ? 1 : 0,
        );
      }

      const updateEntries = Object.entries(this.state.processedTelegramUpdates)
        .sort((a, b) => Number(a[1] || 0) - Number(b[1] || 0));
      if (updateEntries.length > 5000) {
        const trimCount = updateEntries.length - 5000;
        for (let i = 0; i < trimCount; i += 1) {
          delete this.state.processedTelegramUpdates[updateEntries[i][0]];
        }
      }
      const insertTgUpdate = this.db.prepare(`
        INSERT INTO processed_telegram_updates (update_key, processed_at_epoch_ms) VALUES (?, ?)
      `);
      for (const [key, ts] of Object.entries(this.state.processedTelegramUpdates)) {
        insertTgUpdate.run(String(key), Number(ts || 0));
      }

      const insertIdem = this.db.prepare(`
        INSERT INTO idempotency_records (idem_key, status_code, body_json, expires_at_epoch_ms) VALUES (?, ?, ?, ?)
      `);
      for (const [key, rec] of Object.entries(this.state.idempotency)) {
        insertIdem.run(
          String(key),
          Number(rec.statusCode || 200),
          JSON.stringify(rec.body || {}),
          Number(rec.expiresAtEpochMs || 0),
        );
      }

      const insertAudit = this.db.prepare(`
        INSERT INTO audit_events (
          id, seq, timestamp_epoch_ms, category, severity, device_id, session_id, title, detail
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      this.state.auditEvents.forEach((e, idx) => {
        insertAudit.run(
          String(e.id),
          idx,
          Number(e.timestampEpochMs || 0),
          String(e.category || 'SYSTEM'),
          String(e.severity || 'INFO'),
          String(e.deviceId || ''),
          String(e.sessionId || ''),
          String(e.title || ''),
          String(e.detail || ''),
        );
      });

      this.db.exec('COMMIT;');
    } catch (err) {
      try {
        this.db.exec('ROLLBACK;');
      } catch {
      }
      throw err;
    }
  }

  recordAudit(event, nowMs) {
    const entry = {
      id: `aud_${nowMs}_${this.state.auditEvents.length + 1}_${crypto.randomBytes(3).toString('hex')}`,
      timestampEpochMs: nowMs,
      category: String(event.category || 'SYSTEM'),
      severity: String(event.severity || 'INFO'),
      deviceId: event.deviceId ? String(event.deviceId) : '',
      sessionId: event.sessionId ? String(event.sessionId) : '',
      title: redactSecrets(String(event.title || 'Security Event')),
      detail: redactSecrets(String(event.detail || '')),
    };
    this.state.auditEvents.unshift(entry);
    if (this.state.auditEvents.length > 500) {
      this.state.auditEvents.length = 500;
    }
    this.persist();
    return entry;
  }

  getIdempotent(key, nowMs) {
    if (!key) return null;
    const rec = this.state.idempotency[key];
    if (!rec) return null;
    if (rec.expiresAtEpochMs <= nowMs) {
      delete this.state.idempotency[key];
      this.persist();
      return null;
    }
    return rec;
  }

  saveIdempotent(key, statusCode, body, nowMs, ttlMs = 300_000) {
    if (!key) return;
    for (const [existingKey, rec] of Object.entries(this.state.idempotency)) {
      if (rec && rec.expiresAtEpochMs <= nowMs) {
        delete this.state.idempotency[existingKey];
      }
    }
    this.state.idempotency[key] = {
      statusCode,
      body,
      expiresAtEpochMs: nowMs + ttlMs,
    };
    const keys = Object.keys(this.state.idempotency);
    if (keys.length > 500) {
      for (const oldKey of keys.slice(0, keys.length - 500)) {
        delete this.state.idempotency[oldKey];
      }
    }
    this.persist();
  }

  checkReadiness() {
    return verifyDatabaseReadiness(this.db);
  }

  close() {
    if (this.db) {
      this.db.close();
      this.db = null;
    }
  }
}

export class FileBackedStore {
  constructor(filePath = null) {
    this.filePath = filePath;
    this.state = EMPTY_STATE();
    if (this.filePath) {
      this.load();
    }
  }

  load() {
    if (!this.filePath || !fs.existsSync(this.filePath)) {
      this.state = EMPTY_STATE();
      return;
    }
    try {
      const raw = fs.readFileSync(this.filePath, 'utf8');
      const parsed = JSON.parse(raw);
      this.state = { ...EMPTY_STATE(), ...parsed };
    } catch {
      this.state = EMPTY_STATE();
    }
  }

  persist() {
    if (!this.filePath) return;
    const dir = path.dirname(this.filePath);
    fs.mkdirSync(dir, { recursive: true });
    const tmp = `${this.filePath}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(this.state, null, 2), { encoding: 'utf8', mode: 0o600 });
    fs.renameSync(tmp, this.filePath);
  }

  recordAudit(event, nowMs) {
    const entry = {
      id: `aud_${nowMs}_${this.state.auditEvents.length + 1}`,
      timestampEpochMs: nowMs,
      category: String(event.category || 'SYSTEM'),
      severity: String(event.severity || 'INFO'),
      deviceId: event.deviceId ? String(event.deviceId) : '',
      sessionId: event.sessionId ? String(event.sessionId) : '',
      title: redactSecrets(String(event.title || 'Security Event')),
      detail: redactSecrets(String(event.detail || '')),
    };
    this.state.auditEvents.unshift(entry);
    if (this.state.auditEvents.length > 500) {
      this.state.auditEvents.length = 500;
    }
    this.persist();
    return entry;
  }

  getIdempotent(key, nowMs) {
    if (!key) return null;
    const rec = this.state.idempotency[key];
    if (!rec) return null;
    if (rec.expiresAtEpochMs <= nowMs) {
      delete this.state.idempotency[key];
      return null;
    }
    return rec;
  }

  saveIdempotent(key, statusCode, body, nowMs, ttlMs = 300_000) {
    if (!key) return;
    this.state.idempotency[key] = {
      statusCode,
      body,
      expiresAtEpochMs: nowMs + ttlMs,
    };
    const keys = Object.keys(this.state.idempotency);
    if (keys.length > 500) {
      for (const oldKey of keys.slice(0, keys.length - 500)) {
        delete this.state.idempotency[oldKey];
      }
    }
    this.persist();
  }

  checkReadiness() {
    return { ok: true, driver: 'json-file', integrity: 'ok', migrationsApplied: 0 };
  }

  close() {}
}

function safeJsonParse(raw, fallback) {
  try {
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}
