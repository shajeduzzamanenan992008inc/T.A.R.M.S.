import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { openDatabase, verifyDatabaseReadiness } from './db.js';
import { redactSecrets } from './security.js';

const EMPTY_STATE = () => ({
  schemaVersion: 4,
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
  deviceGroups: {},
  deviceGroupMembers: {},
  deviceTags: {},
  devicePolicies: {},
  devicePolicyAssignments: {},
  telemetrySamples: [],
  appInventories: {},
  networkDiagnostics: [],
  commands: {},
  telegramCallbackNonces: {},
  notificationPreferences: {},
  alertEvents: {},
  ownerSecurityFactors: {},
  securityChallenges: {},
  timeLimitedGrants: {},
  maintenanceWindows: {},
  scheduledReports: {},
  reportRuns: {},
  webrtcSessions: {},
  webrtcIceCandidates: {},
  sessionTimelineEvents: [],
  securityEvents: {},
  backupVerifications: [],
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
      this.state = { ...EMPTY_STATE(), ...parsed, schemaVersion: 4 };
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

    // Migration 003 tables (guarded if table exists)
    if (this.hasTable('device_groups')) {
      for (const r of this.db.prepare('SELECT * FROM device_groups').all()) {
        next.deviceGroups[r.group_id] = {
          groupId: r.group_id,
          ownerChatId: r.owner_chat_id,
          name: r.name,
          description: r.description,
          colorHex: r.color_hex,
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM device_group_members').all()) {
        next.deviceGroupMembers[`${r.device_id}::${r.group_id}`] = {
          deviceId: r.device_id,
          groupId: r.group_id,
          addedAtEpochMs: r.added_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM device_tags').all()) {
        next.deviceTags[`${r.device_id}::${r.tag}`] = {
          deviceId: r.device_id,
          tag: r.tag,
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM device_policies').all()) {
        next.devicePolicies[r.policy_id] = {
          policyId: r.policy_id,
          ownerChatId: r.owner_chat_id,
          name: r.name,
          description: r.description,
          maxSessionMinutes: r.max_session_minutes,
          requireBiometric: Boolean(r.require_biometric),
          requireTotpSensitive: Boolean(r.require_totp_sensitive),
          allowDiagnostics: Boolean(r.allow_diagnostics),
          allowScreenShare: Boolean(r.allow_screen_share),
          allowAppInventory: Boolean(r.allow_app_inventory),
          lowBatteryThresholdPct: r.low_battery_threshold_pct,
          offlineGraceSeconds: r.offline_grace_seconds,
          maintenanceWindowId: r.maintenance_window_id,
          updatedAtEpochMs: r.updated_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM device_policy_assignments').all()) {
        next.devicePolicyAssignments[r.device_id] = {
          deviceId: r.device_id,
          policyId: r.policy_id,
          assignedAtEpochMs: r.assigned_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM device_telemetry_samples ORDER BY captured_at_epoch_ms DESC LIMIT 2000').all()) {
        next.telemetrySamples.push({
          sampleId: r.sample_id,
          deviceId: r.device_id,
          capturedAtEpochMs: r.captured_at_epoch_ms,
          batteryPercent: r.battery_percent,
          batteryHealth: r.battery_health,
          temperatureCelsius: r.temperature_celsius,
          isCharging: Boolean(r.is_charging),
          ramUsedMb: r.ram_used_mb,
          ramTotalMb: r.ram_total_mb,
          storageUsedGb: r.storage_used_gb,
          storageTotalGb: r.storage_total_gb,
          networkTransport: r.network_transport,
          uptimeMs: r.uptime_ms,
          androidRelease: r.android_release,
          sdkInt: r.sdk_int,
          stale: Boolean(r.stale),
        });
      }
      for (const r of this.db.prepare('SELECT * FROM app_inventories').all()) {
        next.appInventories[r.device_id] = {
          deviceId: r.device_id,
          capturedAtEpochMs: r.captured_at_epoch_ms,
          consentGranted: Boolean(r.consent_granted),
          apps: safeJsonParse(r.apps_json, []),
        };
      }
      for (const r of this.db.prepare('SELECT * FROM network_diagnostics ORDER BY captured_at_epoch_ms DESC LIMIT 500').all()) {
        next.networkDiagnostics.push({
          diagId: r.diag_id,
          deviceId: r.device_id,
          capturedAtEpochMs: r.captured_at_epoch_ms,
          transport: r.transport,
          isMetered: Boolean(r.is_metered),
          isValidated: Boolean(r.is_validated),
          dnsOk: Boolean(r.dns_ok),
          dnsLatencyMs: r.dns_latency_ms,
          backendReachable: Boolean(r.backend_reachable),
          backendLatencyMs: r.backend_latency_ms,
          details: safeJsonParse(r.details_json, {}),
        });
      }
      for (const r of this.db.prepare('SELECT * FROM commands').all()) {
        next.commands[r.command_id] = {
          commandId: r.command_id,
          deviceId: r.device_id,
          sessionId: r.session_id,
          ownerChatId: r.owner_chat_id,
          commandType: r.command_type,
          source: r.source,
          status: r.status,
          payload: safeJsonParse(r.payload_json, {}),
          requiresApproval: Boolean(r.requires_approval),
          requiresTotp: Boolean(r.requires_totp),
          requiresBiometric: Boolean(r.requires_biometric),
          createdAtEpochMs: r.created_at_epoch_ms,
          authorizedAtEpochMs: r.authorized_at_epoch_ms || undefined,
          deliveredAtEpochMs: r.delivered_at_epoch_ms || undefined,
          executedAtEpochMs: r.executed_at_epoch_ms || undefined,
          expiresAtEpochMs: r.expires_at_epoch_ms,
          resultSummary: r.result_summary || '',
          result: r.result_json ? safeJsonParse(r.result_json, null) : null,
          errorCode: r.error_code || '',
        };
      }
      for (const r of this.db.prepare('SELECT * FROM telegram_callback_nonces').all()) {
        next.telegramCallbackNonces[r.nonce] = {
          nonce: r.nonce,
          ownerChatId: r.owner_chat_id,
          action: r.action,
          payload: safeJsonParse(r.payload_json, {}),
          expiresAtEpochMs: r.expires_at_epoch_ms,
          consumedAtEpochMs: r.consumed_at_epoch_ms || undefined,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM notification_preferences').all()) {
        next.notificationPreferences[r.pref_key] = {
          prefKey: r.pref_key,
          ownerChatId: r.owner_chat_id,
          deviceId: r.device_id,
          alertType: r.alert_type,
          enabled: Boolean(r.enabled),
          batteryThresholdPct: r.battery_threshold_pct,
          hysteresisPct: r.hysteresis_pct,
          offlineGraceMs: r.offline_grace_ms,
          dailyReportEnabled: Boolean(r.daily_report_enabled),
          weeklyReportEnabled: Boolean(r.weekly_report_enabled),
          reportHourUtc: r.report_hour_utc,
          updatedAtEpochMs: r.updated_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM alert_events').all()) {
        next.alertEvents[r.alert_id] = {
          alertId: r.alert_id,
          ownerChatId: r.owner_chat_id,
          deviceId: r.device_id,
          alertType: r.alert_type,
          severity: r.severity,
          dedupKey: r.dedup_key,
          title: r.title,
          message: r.message,
          state: r.state,
          dispatchedTelegram: Boolean(r.dispatched_telegram),
          retryCount: r.retry_count,
          createdAtEpochMs: r.created_at_epoch_ms,
          resolvedAtEpochMs: r.resolved_at_epoch_ms || undefined,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM owner_security_factors').all()) {
        next.ownerSecurityFactors[r.owner_chat_id] = {
          ownerChatId: r.owner_chat_id,
          totpSecretEncrypted: r.totp_secret_encrypted,
          totpEnabled: Boolean(r.totp_enabled),
          totpVerified: Boolean(r.totp_verified),
          backupCodesHashes: safeJsonParse(r.backup_codes_hashes_json, []),
          failedAttempts: r.failed_attempts,
          lockedUntilEpochMs: r.locked_until_epoch_ms,
          enrolledAtEpochMs: r.enrolled_at_epoch_ms || undefined,
          updatedAtEpochMs: r.updated_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM security_challenges').all()) {
        next.securityChallenges[r.challenge_id] = {
          challengeId: r.challenge_id,
          ownerChatId: r.owner_chat_id,
          deviceId: r.device_id,
          actionType: r.action_type,
          targetId: r.target_id,
          status: r.status,
          expiresAtEpochMs: r.expires_at_epoch_ms,
          verifiedAtEpochMs: r.verified_at_epoch_ms || undefined,
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM time_limited_grants').all()) {
        next.timeLimitedGrants[r.grant_id] = {
          grantId: r.grant_id,
          deviceId: r.device_id,
          ownerChatId: r.owner_chat_id,
          scopes: safeJsonParse(r.scopes_json, []),
          maxDurationMs: r.max_duration_ms,
          expiresAtEpochMs: r.expires_at_epoch_ms,
          revoked: Boolean(r.revoked),
          reason: r.reason,
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM maintenance_windows').all()) {
        next.maintenanceWindows[r.window_id] = {
          windowId: r.window_id,
          ownerChatId: r.owner_chat_id,
          name: r.name,
          startEpochMs: r.start_epoch_ms,
          endEpochMs: r.end_epoch_ms,
          suppressOfflineAlerts: Boolean(r.suppress_offline_alerts),
          suppressBatteryAlerts: Boolean(r.suppress_battery_alerts),
          neverSuppressSecurity: Boolean(r.never_suppress_security),
          active: Boolean(r.active),
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM scheduled_reports').all()) {
        next.scheduledReports[r.report_id] = {
          reportId: r.report_id,
          ownerChatId: r.owner_chat_id,
          deviceId: r.device_id,
          cadence: r.cadence,
          nextRunEpochMs: r.next_run_epoch_ms,
          lastRunEpochMs: r.last_run_epoch_ms || undefined,
          enabled: Boolean(r.enabled),
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM report_runs').all()) {
        next.reportRuns[r.run_id] = {
          runId: r.run_id,
          reportId: r.report_id,
          ownerChatId: r.owner_chat_id,
          deviceId: r.device_id,
          cadence: r.cadence,
          status: r.status,
          summary: safeJsonParse(r.summary_json, {}),
          signedDigestHex: r.signed_digest_hex,
          signatureBase64: r.signature_base64,
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM webrtc_sessions').all()) {
        next.webrtcSessions[r.webrtc_id] = {
          webrtcId: r.webrtc_id,
          sessionId: r.session_id,
          deviceId: r.device_id,
          ownerChatId: r.owner_chat_id,
          state: r.state,
          offerSdp: r.offer_sdp,
          answerSdp: r.answer_sdp,
          iceConfig: safeJsonParse(r.ice_config_json, {}),
          turnConfigured: Boolean(r.turn_configured),
          createdAtEpochMs: r.created_at_epoch_ms,
          updatedAtEpochMs: r.updated_at_epoch_ms,
          expiresAtEpochMs: r.expires_at_epoch_ms,
          closedReason: r.closed_reason,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM webrtc_ice_candidates').all()) {
        next.webrtcIceCandidates[r.candidate_id] = {
          candidateId: r.candidate_id,
          webrtcId: r.webrtc_id,
          senderRole: r.sender_role,
          candidate: safeJsonParse(r.candidate_json, {}),
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM session_timeline_events ORDER BY timestamp_epoch_ms DESC LIMIT 2000').all()) {
        next.sessionTimelineEvents.push({
          eventId: r.event_id,
          sessionId: r.session_id,
          deviceId: r.device_id,
          eventType: r.event_type,
          actor: r.actor,
          summary: r.summary,
          metadata: safeJsonParse(r.metadata_json, {}),
          timestampEpochMs: r.timestamp_epoch_ms,
        });
      }
      for (const r of this.db.prepare('SELECT * FROM security_events').all()) {
        next.securityEvents[r.event_id] = {
          eventId: r.event_id,
          deviceId: r.device_id,
          ownerChatId: r.owner_chat_id,
          ruleId: r.rule_id,
          severity: r.severity,
          title: r.title,
          explanation: r.explanation,
          evidence: safeJsonParse(r.evidence_json, {}),
          acknowledged: Boolean(r.acknowledged),
          createdAtEpochMs: r.created_at_epoch_ms,
        };
      }
      for (const r of this.db.prepare('SELECT * FROM backup_verifications ORDER BY created_at_epoch_ms DESC LIMIT 100').all()) {
        next.backupVerifications.push({
          backupId: r.backup_id,
          fileHashSha256: r.file_hash_sha256,
          sizeBytes: r.size_bytes,
          integrityStatus: r.integrity_status,
          verifiedTablesCount: r.verified_tables_count,
          createdAtEpochMs: r.created_at_epoch_ms,
        });
      }
    }

    this.state = next;
  }

  hasTable(name) {
    const row = this.db.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name=?").get(name);
    return Boolean(row);
  }

  persist() {
    this.db.exec('BEGIN IMMEDIATE;');
    try {
      // Non-cascading upsert for devices & sessions so ON DELETE CASCADE child tables are preserved
      const upsertDevice = this.db.prepare(`
        INSERT INTO devices (
          device_id, device_model, android_release, sdk_int, public_key_algorithm,
          device_public_key_base64, public_key_fingerprint, app_version, device_token_hash,
          paired_operator_chat_id, registered_at_epoch_ms, status
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(device_id) DO UPDATE SET
          device_model = excluded.device_model,
          android_release = excluded.android_release,
          sdk_int = excluded.sdk_int,
          public_key_algorithm = excluded.public_key_algorithm,
          device_public_key_base64 = excluded.device_public_key_base64,
          public_key_fingerprint = excluded.public_key_fingerprint,
          app_version = excluded.app_version,
          device_token_hash = excluded.device_token_hash,
          paired_operator_chat_id = excluded.paired_operator_chat_id,
          registered_at_epoch_ms = excluded.registered_at_epoch_ms,
          status = excluded.status
      `);
      for (const d of Object.values(this.state.devices)) {
        upsertDevice.run(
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

      const upsertSession = this.db.prepare(`
        INSERT INTO sessions (
          session_id, device_id, pairing_session_id, operator_label, operator_chat_id,
          session_token_hash, refresh_token_hash, granted_scopes_json, active_scopes_json,
          started_at_epoch_ms, expires_at_epoch_ms, token_expires_at_epoch_ms,
          last_heartbeat_epoch_ms, status, is_session_started, revoked, revocation_reason,
          screen_share_active
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(session_id) DO UPDATE SET
          device_id = excluded.device_id,
          pairing_session_id = excluded.pairing_session_id,
          operator_label = excluded.operator_label,
          operator_chat_id = excluded.operator_chat_id,
          session_token_hash = excluded.session_token_hash,
          refresh_token_hash = excluded.refresh_token_hash,
          granted_scopes_json = excluded.granted_scopes_json,
          active_scopes_json = excluded.active_scopes_json,
          started_at_epoch_ms = excluded.started_at_epoch_ms,
          expires_at_epoch_ms = excluded.expires_at_epoch_ms,
          token_expires_at_epoch_ms = excluded.token_expires_at_epoch_ms,
          last_heartbeat_epoch_ms = excluded.last_heartbeat_epoch_ms,
          status = excluded.status,
          is_session_started = excluded.is_session_started,
          revoked = excluded.revoked,
          revocation_reason = excluded.revocation_reason,
          screen_share_active = excluded.screen_share_active
      `);
      for (const s of Object.values(this.state.sessions)) {
        if (!this.state.devices[s.deviceId]) continue;
        upsertSession.run(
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

      this.db.exec(`
        DELETE FROM pairing_challenges;
        DELETE FROM consumed_code_hashes;
        DELETE FROM diagnostic_requests;
        DELETE FROM uninstall_requests;
        DELETE FROM telegram_connections;
        DELETE FROM processed_telegram_updates;
        DELETE FROM idempotency_records;
        DELETE FROM audit_events;
        DELETE FROM server_metadata;
      `);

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

      if (this.hasTable('device_groups')) {
        this.persistAdvancedTables();
      }

      // Remove stale devices/sessions no longer present in state (after child sync)
      const activeDeviceIds = new Set(Object.keys(this.state.devices));
      for (const r of this.db.prepare('SELECT device_id FROM devices').all()) {
        if (!activeDeviceIds.has(r.device_id)) {
          this.db.prepare('DELETE FROM devices WHERE device_id = ?').run(r.device_id);
        }
      }
      const activeSessionIds = new Set(Object.keys(this.state.sessions));
      for (const r of this.db.prepare('SELECT session_id FROM sessions').all()) {
        if (!activeSessionIds.has(r.session_id)) {
          this.db.prepare('DELETE FROM sessions WHERE session_id = ?').run(r.session_id);
        }
      }

      this.db.exec('COMMIT;');
    } catch (err) {
      try {
        this.db.exec('ROLLBACK;');
      } catch {
      }
      throw err;
    }
  }

  persistAdvancedTables() {
    this.db.exec(`
      DELETE FROM device_group_members;
      DELETE FROM device_groups;
      DELETE FROM device_tags;
      DELETE FROM device_policy_assignments;
      DELETE FROM device_policies;
      DELETE FROM device_telemetry_samples;
      DELETE FROM app_inventories;
      DELETE FROM network_diagnostics;
      DELETE FROM commands;
      DELETE FROM telegram_callback_nonces;
      DELETE FROM notification_preferences;
      DELETE FROM alert_events;
      DELETE FROM owner_security_factors;
      DELETE FROM security_challenges;
      DELETE FROM time_limited_grants;
      DELETE FROM maintenance_windows;
      DELETE FROM scheduled_reports;
      DELETE FROM report_runs;
      DELETE FROM webrtc_ice_candidates;
      DELETE FROM webrtc_sessions;
      DELETE FROM session_timeline_events;
      DELETE FROM security_events;
      DELETE FROM backup_verifications;
    `);

    const insGroup = this.db.prepare('INSERT INTO device_groups (group_id, owner_chat_id, name, description, color_hex, created_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?)');
    for (const g of Object.values(this.state.deviceGroups || {})) {
      insGroup.run(String(g.groupId), String(g.ownerChatId || ''), String(g.name), String(g.description || ''), String(g.colorHex || '#38BDF8'), Number(g.createdAtEpochMs || 0));
    }

    const insGroupMember = this.db.prepare('INSERT INTO device_group_members (device_id, group_id, added_at_epoch_ms) VALUES (?, ?, ?)');
    for (const m of Object.values(this.state.deviceGroupMembers || {})) {
      if (!this.state.devices[m.deviceId] || !this.state.deviceGroups[m.groupId]) continue;
      insGroupMember.run(String(m.deviceId), String(m.groupId), Number(m.addedAtEpochMs || 0));
    }

    const insTag = this.db.prepare('INSERT INTO device_tags (device_id, tag, created_at_epoch_ms) VALUES (?, ?, ?)');
    for (const t of Object.values(this.state.deviceTags || {})) {
      if (!this.state.devices[t.deviceId]) continue;
      insTag.run(String(t.deviceId), String(t.tag), Number(t.createdAtEpochMs || 0));
    }

    const insPolicy = this.db.prepare(`
      INSERT INTO device_policies (
        policy_id, owner_chat_id, name, description, max_session_minutes,
        require_biometric, require_totp_sensitive, allow_diagnostics, allow_screen_share,
        allow_app_inventory, low_battery_threshold_pct, offline_grace_seconds,
        maintenance_window_id, updated_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const p of Object.values(this.state.devicePolicies || {})) {
      insPolicy.run(
        String(p.policyId),
        String(p.ownerChatId || ''),
        String(p.name),
        String(p.description || ''),
        Number(p.maxSessionMinutes || 30),
        p.requireBiometric ? 1 : 0,
        p.requireTotpSensitive ? 1 : 0,
        p.allowDiagnostics === false ? 0 : 1,
        p.allowScreenShare === false ? 0 : 1,
        p.allowAppInventory ? 1 : 0,
        Number(p.lowBatteryThresholdPct || 20),
        Number(p.offlineGraceSeconds || 180),
        String(p.maintenanceWindowId || ''),
        Number(p.updatedAtEpochMs || 0),
      );
    }

    const insPolicyAssign = this.db.prepare('INSERT INTO device_policy_assignments (device_id, policy_id, assigned_at_epoch_ms) VALUES (?, ?, ?)');
    for (const a of Object.values(this.state.devicePolicyAssignments || {})) {
      if (!this.state.devices[a.deviceId] || !this.state.devicePolicies[a.policyId]) continue;
      insPolicyAssign.run(String(a.deviceId), String(a.policyId), Number(a.assignedAtEpochMs || 0));
    }

    const insSample = this.db.prepare(`
      INSERT INTO device_telemetry_samples (
        sample_id, device_id, captured_at_epoch_ms, battery_percent, battery_health,
        temperature_celsius, is_charging, ram_used_mb, ram_total_mb,
        storage_used_gb, storage_total_gb, network_transport, uptime_ms,
        android_release, sdk_int, stale
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const s of (this.state.telemetrySamples || []).slice(0, 2000)) {
      if (!this.state.devices[s.deviceId]) continue;
      insSample.run(
        String(s.sampleId),
        String(s.deviceId),
        Number(s.capturedAtEpochMs || 0),
        Number(s.batteryPercent ?? -1),
        String(s.batteryHealth || 'UNKNOWN'),
        s.temperatureCelsius != null ? Number(s.temperatureCelsius) : null,
        s.isCharging ? 1 : 0,
        Number(s.ramUsedMb || 0),
        Number(s.ramTotalMb || 0),
        Number(s.storageUsedGb || 0),
        Number(s.storageTotalGb || 0),
        String(s.networkTransport || 'NONE'),
        Number(s.uptimeMs || 0),
        String(s.androidRelease || 'unknown'),
        Number(s.sdkInt || 0),
        s.stale ? 1 : 0,
      );
    }

    const insInv = this.db.prepare('INSERT INTO app_inventories (device_id, captured_at_epoch_ms, consent_granted, apps_json) VALUES (?, ?, ?, ?)');
    for (const inv of Object.values(this.state.appInventories || {})) {
      if (!this.state.devices[inv.deviceId]) continue;
      insInv.run(String(inv.deviceId), Number(inv.capturedAtEpochMs || 0), inv.consentGranted ? 1 : 0, JSON.stringify(inv.apps || []));
    }

    const insNetDiag = this.db.prepare(`
      INSERT INTO network_diagnostics (
        diag_id, device_id, captured_at_epoch_ms, transport, is_metered, is_validated,
        dns_ok, dns_latency_ms, backend_reachable, backend_latency_ms, details_json
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const nd of (this.state.networkDiagnostics || []).slice(0, 500)) {
      if (!this.state.devices[nd.deviceId]) continue;
      insNetDiag.run(
        String(nd.diagId),
        String(nd.deviceId),
        Number(nd.capturedAtEpochMs || 0),
        String(nd.transport || 'NONE'),
        nd.isMetered ? 1 : 0,
        nd.isValidated ? 1 : 0,
        nd.dnsOk ? 1 : 0,
        Number(nd.dnsLatencyMs || 0),
        nd.backendReachable ? 1 : 0,
        Number(nd.backendLatencyMs || 0),
        JSON.stringify(nd.details || {}),
      );
    }

    const insCmd = this.db.prepare(`
      INSERT INTO commands (
        command_id, device_id, session_id, owner_chat_id, command_type, source, status,
        payload_json, requires_approval, requires_totp, requires_biometric,
        created_at_epoch_ms, authorized_at_epoch_ms, delivered_at_epoch_ms, executed_at_epoch_ms,
        expires_at_epoch_ms, result_summary, result_json, error_code
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const c of Object.values(this.state.commands || {})) {
      if (!this.state.devices[c.deviceId]) continue;
      insCmd.run(
        String(c.commandId),
        String(c.deviceId),
        String(c.sessionId || ''),
        String(c.ownerChatId || ''),
        String(c.commandType),
        String(c.source || 'API'),
        String(c.status),
        JSON.stringify(c.payload || {}),
        c.requiresApproval ? 1 : 0,
        c.requiresTotp ? 1 : 0,
        c.requiresBiometric ? 1 : 0,
        Number(c.createdAtEpochMs || 0),
        c.authorizedAtEpochMs != null ? Number(c.authorizedAtEpochMs) : null,
        c.deliveredAtEpochMs != null ? Number(c.deliveredAtEpochMs) : null,
        c.executedAtEpochMs != null ? Number(c.executedAtEpochMs) : null,
        Number(c.expiresAtEpochMs || 0),
        String(c.resultSummary || ''),
        c.result ? JSON.stringify(c.result) : null,
        String(c.errorCode || ''),
      );
    }

    const insCb = this.db.prepare('INSERT INTO telegram_callback_nonces (nonce, owner_chat_id, action, payload_json, expires_at_epoch_ms, consumed_at_epoch_ms) VALUES (?, ?, ?, ?, ?, ?)');
    for (const cb of Object.values(this.state.telegramCallbackNonces || {})) {
      insCb.run(
        String(cb.nonce),
        String(cb.ownerChatId || ''),
        String(cb.action),
        JSON.stringify(cb.payload || {}),
        Number(cb.expiresAtEpochMs || 0),
        cb.consumedAtEpochMs != null ? Number(cb.consumedAtEpochMs) : null,
      );
    }

    const insPref = this.db.prepare(`
      INSERT INTO notification_preferences (
        pref_key, owner_chat_id, device_id, alert_type, enabled, battery_threshold_pct,
        hysteresis_pct, offline_grace_ms, daily_report_enabled, weekly_report_enabled,
        report_hour_utc, updated_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const np of Object.values(this.state.notificationPreferences || {})) {
      insPref.run(
        String(np.prefKey),
        String(np.ownerChatId),
        String(np.deviceId || '*'),
        String(np.alertType || 'ALL'),
        np.enabled === false ? 0 : 1,
        Number(np.batteryThresholdPct ?? 20),
        Number(np.hysteresisPct ?? 5),
        Number(np.offlineGraceMs ?? 180000),
        np.dailyReportEnabled ? 1 : 0,
        np.weeklyReportEnabled ? 1 : 0,
        Number(np.reportHourUtc ?? 8),
        Number(np.updatedAtEpochMs || 0),
      );
    }

    const insAlert = this.db.prepare(`
      INSERT INTO alert_events (
        alert_id, owner_chat_id, device_id, alert_type, severity, dedup_key,
        title, message, state, dispatched_telegram, retry_count,
        created_at_epoch_ms, resolved_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const a of Object.values(this.state.alertEvents || {})) {
      if (a.deviceId && !this.state.devices[a.deviceId]) continue;
      insAlert.run(
        String(a.alertId),
        String(a.ownerChatId || ''),
        a.deviceId ? String(a.deviceId) : null,
        String(a.alertType),
        String(a.severity || 'WARNING'),
        String(a.dedupKey || ''),
        String(a.title),
        String(a.message),
        String(a.state || 'OPEN'),
        a.dispatchedTelegram ? 1 : 0,
        Number(a.retryCount || 0),
        Number(a.createdAtEpochMs || 0),
        a.resolvedAtEpochMs != null ? Number(a.resolvedAtEpochMs) : null,
      );
    }

    const insFactor = this.db.prepare(`
      INSERT INTO owner_security_factors (
        owner_chat_id, totp_secret_encrypted, totp_enabled, totp_verified,
        backup_codes_hashes_json, failed_attempts, locked_until_epoch_ms,
        enrolled_at_epoch_ms, updated_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const f of Object.values(this.state.ownerSecurityFactors || {})) {
      insFactor.run(
        String(f.ownerChatId),
        String(f.totpSecretEncrypted || ''),
        f.totpEnabled ? 1 : 0,
        f.totpVerified ? 1 : 0,
        JSON.stringify(f.backupCodesHashes || []),
        Number(f.failedAttempts || 0),
        Number(f.lockedUntilEpochMs || 0),
        f.enrolledAtEpochMs != null ? Number(f.enrolledAtEpochMs) : null,
        Number(f.updatedAtEpochMs || 0),
      );
    }

    const insChallenge = this.db.prepare(`
      INSERT INTO security_challenges (
        challenge_id, owner_chat_id, device_id, action_type, target_id, status,
        expires_at_epoch_ms, verified_at_epoch_ms, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const sc of Object.values(this.state.securityChallenges || {})) {
      insChallenge.run(
        String(sc.challengeId),
        String(sc.ownerChatId),
        String(sc.deviceId || ''),
        String(sc.actionType),
        String(sc.targetId || ''),
        String(sc.status || 'PENDING'),
        Number(sc.expiresAtEpochMs || 0),
        sc.verifiedAtEpochMs != null ? Number(sc.verifiedAtEpochMs) : null,
        Number(sc.createdAtEpochMs || 0),
      );
    }

    const insGrant = this.db.prepare(`
      INSERT INTO time_limited_grants (
        grant_id, device_id, owner_chat_id, scopes_json, max_duration_ms,
        expires_at_epoch_ms, revoked, reason, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const g of Object.values(this.state.timeLimitedGrants || {})) {
      if (!this.state.devices[g.deviceId]) continue;
      insGrant.run(
        String(g.grantId),
        String(g.deviceId),
        String(g.ownerChatId || ''),
        JSON.stringify(g.scopes || []),
        Number(g.maxDurationMs || 900000),
        Number(g.expiresAtEpochMs || 0),
        g.revoked ? 1 : 0,
        String(g.reason || ''),
        Number(g.createdAtEpochMs || 0),
      );
    }

    const insMaint = this.db.prepare(`
      INSERT INTO maintenance_windows (
        window_id, owner_chat_id, name, start_epoch_ms, end_epoch_ms,
        suppress_offline_alerts, suppress_battery_alerts, never_suppress_security,
        active, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const mw of Object.values(this.state.maintenanceWindows || {})) {
      insMaint.run(
        String(mw.windowId),
        String(mw.ownerChatId || ''),
        String(mw.name),
        Number(mw.startEpochMs || 0),
        Number(mw.endEpochMs || 0),
        mw.suppressOfflineAlerts ? 1 : 0,
        mw.suppressBatteryAlerts ? 1 : 0,
        mw.neverSuppressSecurity === false ? 0 : 1,
        mw.active === false ? 0 : 1,
        Number(mw.createdAtEpochMs || 0),
      );
    }

    const insSched = this.db.prepare(`
      INSERT INTO scheduled_reports (
        report_id, owner_chat_id, device_id, cadence, next_run_epoch_ms,
        last_run_epoch_ms, enabled, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const sr of Object.values(this.state.scheduledReports || {})) {
      insSched.run(
        String(sr.reportId),
        String(sr.ownerChatId || ''),
        String(sr.deviceId || '*'),
        String(sr.cadence || 'DAILY'),
        Number(sr.nextRunEpochMs || 0),
        sr.lastRunEpochMs != null ? Number(sr.lastRunEpochMs) : null,
        sr.enabled === false ? 0 : 1,
        Number(sr.createdAtEpochMs || 0),
      );
    }

    const insRun = this.db.prepare(`
      INSERT INTO report_runs (
        run_id, report_id, owner_chat_id, device_id, cadence, status,
        summary_json, signed_digest_hex, signature_base64, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const rr of Object.values(this.state.reportRuns || {})) {
      insRun.run(
        String(rr.runId),
        String(rr.reportId || ''),
        String(rr.ownerChatId || ''),
        String(rr.deviceId || ''),
        String(rr.cadence || 'ON_DEMAND'),
        String(rr.status || 'GENERATED'),
        JSON.stringify(rr.summary || {}),
        String(rr.signedDigestHex || ''),
        String(rr.signatureBase64 || ''),
        Number(rr.createdAtEpochMs || 0),
      );
    }

    const insWebrtc = this.db.prepare(`
      INSERT INTO webrtc_sessions (
        webrtc_id, session_id, device_id, owner_chat_id, state,
        offer_sdp, answer_sdp, ice_config_json, turn_configured,
        created_at_epoch_ms, updated_at_epoch_ms, expires_at_epoch_ms, closed_reason
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const ws of Object.values(this.state.webrtcSessions || {})) {
      if (!this.state.devices[ws.deviceId] || !this.state.sessions[ws.sessionId]) continue;
      insWebrtc.run(
        String(ws.webrtcId),
        String(ws.sessionId),
        String(ws.deviceId),
        String(ws.ownerChatId || ''),
        String(ws.state || 'NEGOTIATING'),
        String(ws.offerSdp || ''),
        String(ws.answerSdp || ''),
        JSON.stringify(ws.iceConfig || {}),
        ws.turnConfigured ? 1 : 0,
        Number(ws.createdAtEpochMs || 0),
        Number(ws.updatedAtEpochMs || 0),
        Number(ws.expiresAtEpochMs || 0),
        String(ws.closedReason || ''),
      );
    }

    const insIce = this.db.prepare(`
      INSERT INTO webrtc_ice_candidates (
        candidate_id, webrtc_id, sender_role, candidate_json, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?)
    `);
    for (const ice of Object.values(this.state.webrtcIceCandidates || {})) {
      if (!this.state.webrtcSessions[ice.webrtcId]) continue;
      insIce.run(
        String(ice.candidateId),
        String(ice.webrtcId),
        String(ice.senderRole || 'DEVICE'),
        JSON.stringify(ice.candidate || {}),
        Number(ice.createdAtEpochMs || 0),
      );
    }

    const insTimeline = this.db.prepare(`
      INSERT INTO session_timeline_events (
        event_id, session_id, device_id, event_type, actor, summary, metadata_json, timestamp_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const te of (this.state.sessionTimelineEvents || []).slice(0, 2000)) {
      insTimeline.run(
        String(te.eventId),
        String(te.sessionId || ''),
        String(te.deviceId || ''),
        String(te.eventType),
        String(te.actor || ''),
        String(te.summary),
        JSON.stringify(te.metadata || {}),
        Number(te.timestampEpochMs || 0),
      );
    }

    const insSecEv = this.db.prepare(`
      INSERT INTO security_events (
        event_id, device_id, owner_chat_id, rule_id, severity, title,
        explanation, evidence_json, acknowledged, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `);
    for (const se of Object.values(this.state.securityEvents || {})) {
      insSecEv.run(
        String(se.eventId),
        String(se.deviceId || ''),
        String(se.ownerChatId || ''),
        String(se.ruleId),
        String(se.severity || 'WARNING'),
        String(se.title),
        String(se.explanation),
        JSON.stringify(se.evidence || {}),
        se.acknowledged ? 1 : 0,
        Number(se.createdAtEpochMs || 0),
      );
    }

    const insBackup = this.db.prepare(`
      INSERT INTO backup_verifications (
        backup_id, file_hash_sha256, size_bytes, integrity_status, verified_tables_count, created_at_epoch_ms
      ) VALUES (?, ?, ?, ?, ?, ?)
    `);
    for (const bv of (this.state.backupVerifications || []).slice(0, 100)) {
      insBackup.run(
        String(bv.backupId),
        String(bv.fileHashSha256),
        Number(bv.sizeBytes || 0),
        String(bv.integrityStatus || 'UNKNOWN'),
        Number(bv.verifiedTablesCount || 0),
        Number(bv.createdAtEpochMs || 0),
      );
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

  appendTimelineEvent({ sessionId = '', deviceId = '', eventType, actor = 'SYSTEM', summary, metadata = {} }, nowMs) {
    const entry = {
      eventId: `tl_${nowMs}_${crypto.randomBytes(4).toString('hex')}`,
      sessionId: String(sessionId || ''),
      deviceId: String(deviceId || ''),
      eventType: String(eventType || 'EVENT'),
      actor: redactSecrets(String(actor || 'SYSTEM')),
      summary: redactSecrets(String(summary || '')),
      metadata,
      timestampEpochMs: nowMs,
    };
    this.state.sessionTimelineEvents.unshift(entry);
    if (this.state.sessionTimelineEvents.length > 2000) {
      this.state.sessionTimelineEvents.length = 2000;
    }
    this.persist();
    return entry;
  }

  recordSecurityEvent({ deviceId = '', ownerChatId = '', ruleId, severity = 'WARNING', title, explanation, evidence = {} }, nowMs) {
    const eventId = `sec_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
    const entry = {
      eventId,
      deviceId: String(deviceId || ''),
      ownerChatId: String(ownerChatId || ''),
      ruleId: String(ruleId || 'RULE_UNKNOWN'),
      severity: String(severity),
      title: redactSecrets(String(title)),
      explanation: redactSecrets(String(explanation)),
      evidence,
      acknowledged: false,
      createdAtEpochMs: nowMs,
    };
    this.state.securityEvents[eventId] = entry;
    this.persist();
    return entry;
  }

  createVerifiedBackup(backupPath, nowMs = this.now(), options = {}) {
    const resolved = path.resolve(backupPath);
    if (options.allowedDir) {
      const allowedBase = path.resolve(options.allowedDir);
      if (!resolved.startsWith(allowedBase + path.sep)) {
        const err = new Error('Backup target outside configured backup directory.');
        err.code = 'BACKUP_PATH_OUTSIDE_ALLOWED_DIR';
        throw err;
      }
    }
    fs.mkdirSync(path.dirname(resolved), { recursive: true });
    if (fs.existsSync(resolved)) {
      fs.unlinkSync(resolved);
    }
    this.persist();
    // SQLite VACUUM INTO performs an atomic, transactionally consistent online backup without locking WAL readers.
    const escapedPath = resolved.replace(/'/g, "''");
    this.db.exec(`VACUUM INTO '${escapedPath}';`);

    const verification = SqliteStore.verifyBackupArchive(resolved, options);
    const rec = {
      backupId: `bkp_${nowMs}_${crypto.randomBytes(3).toString('hex')}`,
      filename: path.basename(resolved),
      fileHashSha256: verification.fileHashSha256,
      sizeBytes: verification.sizeBytes,
      integrityStatus: verification.ok ? 'OK' : verification.integrityStatus,
      verifiedTablesCount: verification.verifiedTablesCount,
      createdAtEpochMs: nowMs,
    };
    this.state.backupVerifications.unshift(rec);
    if (this.state.backupVerifications.length > 100) {
      this.state.backupVerifications.length = 100;
    }
    this.persist();
    return { ...rec, ok: verification.ok };
  }

  static verifyBackupArchive(backupPath, options = {}) {
    const resolved = path.resolve(backupPath);
    const filename = path.basename(resolved);
    if (options.allowedDir) {
      const allowedBase = path.resolve(options.allowedDir);
      if (!resolved.startsWith(allowedBase + path.sep)) {
        return {
          ok: false,
          filename,
          fileHashSha256: '',
          sizeBytes: 0,
          integrityStatus: 'BACKUP_PATH_OUTSIDE_ALLOWED_DIR',
          verifiedTablesCount: 0,
        };
      }
    }
    if (!fs.existsSync(resolved)) {
      return { ok: false, filename, fileHashSha256: '', sizeBytes: 0, integrityStatus: 'FILE_MISSING', verifiedTablesCount: 0 };
    }
    const bytes = fs.readFileSync(resolved);
    const fileHashSha256 = crypto.createHash('sha256').update(bytes).digest('hex');
    const sizeBytes = bytes.length;
    let checkDb;
    try {
      checkDb = new DatabaseSync(resolved, { readOnly: true });
      const integrityRow = checkDb.prepare('PRAGMA integrity_check;').get();
      const integrityStatus = integrityRow ? String(Object.values(integrityRow)[0]) : 'unknown';
      const tableCountRow = checkDb.prepare("SELECT COUNT(*) AS cnt FROM sqlite_master WHERE type='table'").get();
      const verifiedTablesCount = Number(tableCountRow?.cnt || 0);
      return {
        ok: integrityStatus === 'ok' && verifiedTablesCount > 0,
        filename,
        fileHashSha256,
        sizeBytes,
        integrityStatus,
        verifiedTablesCount,
      };
    } catch {
      return {
        ok: false,
        filename,
        fileHashSha256,
        sizeBytes,
        integrityStatus: 'CORRUPT_OR_UNREADABLE',
        verifiedTablesCount: 0,
      };
    } finally {
      try {
        checkDb?.close();
      } catch {
      }
    }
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

  appendTimelineEvent({ sessionId = '', deviceId = '', eventType, actor = 'SYSTEM', summary, metadata = {} }, nowMs) {
    const entry = {
      eventId: `tl_${nowMs}_${crypto.randomBytes(4).toString('hex')}`,
      sessionId: String(sessionId || ''),
      deviceId: String(deviceId || ''),
      eventType: String(eventType || 'EVENT'),
      actor: redactSecrets(String(actor || 'SYSTEM')),
      summary: redactSecrets(String(summary || '')),
      metadata,
      timestampEpochMs: nowMs,
    };
    this.state.sessionTimelineEvents.unshift(entry);
    this.persist();
    return entry;
  }

  recordSecurityEvent({ deviceId = '', ownerChatId = '', ruleId, severity = 'WARNING', title, explanation, evidence = {} }, nowMs) {
    const eventId = `sec_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
    const entry = {
      eventId,
      deviceId: String(deviceId || ''),
      ownerChatId: String(ownerChatId || ''),
      ruleId: String(ruleId || 'RULE_UNKNOWN'),
      severity: String(severity),
      title: redactSecrets(String(title)),
      explanation: redactSecrets(String(explanation)),
      evidence,
      acknowledged: false,
      createdAtEpochMs: nowMs,
    };
    this.state.securityEvents[eventId] = entry;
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
