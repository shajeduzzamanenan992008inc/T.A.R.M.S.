import crypto from 'node:crypto';
import {
  canonicalJsonStringify,
  redactSecrets,
  sha256Hex,
} from './security.js';

export class AutomationEngine {
  constructor({ store, config, gateway = null, signReportPayload = null, now = () => Date.now() }) {
    this.store = store;
    this.config = config;
    this.gateway = gateway;
    this.signReportPayload = signReportPayload;
    this.now = now;
  }

  getNotificationPref(ownerChatId, deviceId, alertType) {
    const prefs = Object.values(this.store.state.notificationPreferences || {});
    return (
      prefs.find((p) => p.ownerChatId === ownerChatId && p.deviceId === deviceId && p.alertType === alertType) ||
      prefs.find((p) => p.ownerChatId === ownerChatId && p.deviceId === '*' && p.alertType === alertType) ||
      prefs.find((p) => p.ownerChatId === ownerChatId && p.deviceId === deviceId && p.alertType === 'ALL') ||
      prefs.find((p) => p.ownerChatId === ownerChatId && p.deviceId === '*' && p.alertType === 'ALL') || {
        enabled: true,
        batteryThresholdPct: this.config.lowBatteryDefaultPct ?? 20,
        hysteresisPct: 5,
        offlineGraceMs: this.config.offlineGraceDefaultMs ?? 180_000,
        dailyReportEnabled: false,
        weeklyReportEnabled: false,
        reportHourUtc: 8,
      }
    );
  }

  getDevicePolicy(deviceId) {
    const assignment = (this.store.state.devicePolicyAssignments || {})[deviceId];
    if (!assignment) return null;
    return (this.store.state.devicePolicies || {})[assignment.policyId] || null;
  }

  isMaintenanceSuppressed(ownerChatId, alertType, nowMs) {
    // Security alerts MUST NEVER be suppressed by maintenance windows.
    if (alertType === 'SECURITY_ALERT' || alertType === 'SUSPICIOUS_ACTIVITY') {
      return false;
    }
    const windows = Object.values(this.store.state.maintenanceWindows || {});
    return windows.some((mw) => {
      if (!mw.active) return false;
      if (mw.ownerChatId && ownerChatId && mw.ownerChatId !== ownerChatId) return false;
      if (nowMs < mw.startEpochMs || nowMs > mw.endEpochMs) return false;
      if (alertType === 'DEVICE_OFFLINE') return Boolean(mw.suppressOfflineAlerts);
      if (alertType === 'LOW_BATTERY') return Boolean(mw.suppressBatteryAlerts);
      return false;
    });
  }

  async evaluateTelemetrySample(device, sample, nowMs = this.now()) {
    const ownerChatId = device.pairedOperatorChatId || this.config.allowedChatIds[0] || '';
    const policy = this.getDevicePolicy(device.deviceId);
    const pref = this.getNotificationPref(ownerChatId, device.deviceId, 'LOW_BATTERY');
    const threshold = policy?.lowBatteryThresholdPct ?? pref.batteryThresholdPct ?? 20;
    const hysteresis = pref.hysteresisPct ?? 5;
    const dedupKey = `low_battery:${device.deviceId}`;

    const openAlert = Object.values(this.store.state.alertEvents || {}).find(
      (a) => a.dedupKey === dedupKey && a.state === 'OPEN',
    );

    if (sample.batteryPercent >= 0 && sample.batteryPercent <= threshold && !sample.isCharging) {
      if (!openAlert && pref.enabled !== false && !this.isMaintenanceSuppressed(ownerChatId, 'LOW_BATTERY', nowMs)) {
        await this.raiseAlert(
          {
            ownerChatId,
            deviceId: device.deviceId,
            alertType: 'LOW_BATTERY',
            severity: sample.batteryPercent <= 10 ? 'CRITICAL' : 'WARNING',
            dedupKey,
            title: `Low Battery on ${device.deviceModel}`,
            message: `${device.deviceModel} battery is at ${sample.batteryPercent}% (threshold ${threshold}%, not charging).`,
          },
          nowMs,
        );
      }
    } else if (openAlert && (sample.isCharging || sample.batteryPercent >= threshold + hysteresis)) {
      openAlert.state = 'RESOLVED';
      openAlert.resolvedAtEpochMs = nowMs;
      this.store.persist();
    }

    // Resolve any open offline alert if telemetry was just uploaded
    const offlineKey = `offline:${device.deviceId}`;
    const openOffline = Object.values(this.store.state.alertEvents || {}).find(
      (a) => a.dedupKey === offlineKey && a.state === 'OPEN',
    );
    if (openOffline) {
      openOffline.state = 'RESOLVED';
      openOffline.resolvedAtEpochMs = nowMs;
      this.store.persist();
      const recoveredPref = this.getNotificationPref(ownerChatId, device.deviceId, 'DEVICE_RECOVERED');
      if (recoveredPref.enabled !== false && !this.isMaintenanceSuppressed(ownerChatId, 'DEVICE_RECOVERED', nowMs)) {
        await this.raiseAlert(
          {
            ownerChatId,
            deviceId: device.deviceId,
            alertType: 'DEVICE_RECOVERED',
            severity: 'INFO',
            dedupKey: `recovered:${device.deviceId}:${nowMs}`,
            title: `${device.deviceModel} Back Online`,
            message: `${device.deviceModel} reconnected and resumed telemetry reporting.`,
          },
          nowMs,
          true,
        );
      }
    }
  }

  async raiseAlert({ ownerChatId = '', deviceId = '', alertType, severity = 'WARNING', dedupKey, title, message }, nowMs = this.now(), autoResolve = false) {
    if (dedupKey) {
      const existing = Object.values(this.store.state.alertEvents || {}).find(
        (a) => a.dedupKey === dedupKey && a.state === 'OPEN',
      );
      if (existing) {
        return { deduplicated: true, alert: existing };
      }
    }

    const alertId = `alt_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
    const alert = {
      alertId,
      ownerChatId,
      deviceId: deviceId || null,
      alertType,
      severity,
      dedupKey: dedupKey || alertId,
      title: redactSecrets(title),
      message: redactSecrets(message),
      state: autoResolve ? 'RESOLVED' : 'OPEN',
      dispatchedTelegram: false,
      retryCount: 0,
      createdAtEpochMs: nowMs,
      resolvedAtEpochMs: autoResolve ? nowMs : undefined,
    };
    this.store.state.alertEvents[alertId] = alert;

    if (this.gateway && ownerChatId) {
      const maxRetries = 3;
      for (let attempt = 1; attempt <= maxRetries; attempt += 1) {
        try {
          const sent = await this.gateway.sendAlertMessage(ownerChatId, alert);
          if (sent) {
            alert.dispatchedTelegram = true;
            break;
          }
          alert.retryCount = attempt;
        } catch {
          alert.retryCount = attempt;
        }
      }
    }

    this.store.recordAudit(
      {
        category: alertType === 'SECURITY_ALERT' || alertType === 'SUSPICIOUS_ACTIVITY' ? 'SECURITY' : 'SYSTEM',
        severity: severity === 'CRITICAL' ? 'SECURITY_ALERT' : 'WARNING',
        deviceId: deviceId || '',
        title: alert.title,
        detail: alert.message,
      },
      nowMs,
    );
    return { deduplicated: false, alert };
  }

  async runTick(nowMs = this.now()) {
    const summary = {
      expiredSessions: 0,
      expiredGrants: 0,
      expiredCommands: 0,
      offlineAlertsRaised: 0,
      recoveryAlertsRaised: 0,
      reportsGenerated: 0,
      evaluatedAtEpochMs: nowMs,
    };

    // 1. Authoritative Session Expiration Sweeper (E4)
    let sessionChanged = false;
    for (const s of Object.values(this.store.state.sessions || {})) {
      if (!s.revoked && s.status !== 'EXPIRED' && s.status !== 'UNPAIRED' && nowMs >= s.expiresAtEpochMs) {
        s.status = 'EXPIRED';
        s.screenShareActive = false;
        sessionChanged = true;
        summary.expiredSessions += 1;
        this.store.appendTimelineEvent(
          {
            sessionId: s.sessionId,
            deviceId: s.deviceId,
            eventType: 'SESSION_EXPIRED',
            actor: 'AUTOMATION_ENGINE',
            summary: `Session ${s.sessionId.slice(0, 10)}… expired automatically on authoritative server clock.`,
          },
          nowMs,
        );
        // Close any negotiating/active WebRTC signaling bound to this expired session
        for (const ws of Object.values(this.store.state.webrtcSessions || {})) {
          if (ws.sessionId === s.sessionId && ws.state !== 'CLOSED') {
            ws.state = 'CLOSED';
            ws.closedReason = 'Session expired automatically';
            ws.updatedAtEpochMs = nowMs;
          }
        }
      }
    }
    if (sessionChanged) {
      this.store.persist();
    }

    // 2. Time-limited access grant expiration (D3)
    let grantChanged = false;
    for (const g of Object.values(this.store.state.timeLimitedGrants || {})) {
      if (!g.revoked && nowMs >= g.expiresAtEpochMs) {
        g.revoked = true;
        g.reason = g.reason ? `${g.reason} (Expired)` : 'Expired automatically';
        grantChanged = true;
        summary.expiredGrants += 1;
      }
    }
    if (grantChanged) {
      this.store.persist();
    }

    // 3. Command timeout expiration (C2)
    let cmdChanged = false;
    for (const cmd of Object.values(this.store.state.commands || {})) {
      if (['PENDING', 'AUTHORIZED', 'DELIVERED', 'AWAITING_DEVICE_APPROVAL', 'EXECUTING'].includes(cmd.status) && nowMs >= cmd.expiresAtEpochMs) {
        cmd.status = 'EXPIRED';
        cmd.errorCode = 'COMMAND_EXPIRED';
        cmd.resultSummary = 'Command expired before completion.';
        cmd.executedAtEpochMs = nowMs;
        cmdChanged = true;
        summary.expiredCommands += 1;
      }
    }
    if (cmdChanged) {
      this.store.persist();
    }

    // 4. Offline alerts with grace period & recovery notifications (E3)
    for (const device of Object.values(this.store.state.devices || {})) {
      if (device.status !== 'ACTIVE') continue; // Exclude unpaired/revoked devices
      const sessions = Object.values(this.store.state.sessions || {}).filter(
        (s) => s.deviceId === device.deviceId,
      );
      const latestSession = sessions.sort((a, b) => (b.lastHeartbeatEpochMs || 0) - (a.lastHeartbeatEpochMs || 0))[0];
      const latestSample = (this.store.state.telemetrySamples || [])
        .filter((t) => t.deviceId === device.deviceId)
        .sort((a, b) => b.capturedAtEpochMs - a.capturedAtEpochMs)[0];

      const lastSeen = Math.max(
        latestSession?.lastHeartbeatEpochMs || 0,
        latestSample?.capturedAtEpochMs || 0,
        device.registeredAtEpochMs || 0,
      );
      if (!lastSeen) continue;

      const ownerChatId = device.pairedOperatorChatId || this.config.allowedChatIds[0] || '';
      const policy = this.getDevicePolicy(device.deviceId);
      const pref = this.getNotificationPref(ownerChatId, device.deviceId, 'DEVICE_OFFLINE');
      const graceMs = policy ? policy.offlineGraceSeconds * 1000 : (pref.offlineGraceMs ?? 180_000);
      const dedupKey = `offline:${device.deviceId}`;
      const openOffline = Object.values(this.store.state.alertEvents || {}).find(
        (a) => a.dedupKey === dedupKey && a.state === 'OPEN',
      );

      if (nowMs - lastSeen > graceMs) {
        if (!openOffline && pref.enabled !== false && !this.isMaintenanceSuppressed(ownerChatId, 'DEVICE_OFFLINE', nowMs)) {
          const res = await this.raiseAlert(
            {
              ownerChatId,
              deviceId: device.deviceId,
              alertType: 'DEVICE_OFFLINE',
              severity: 'WARNING',
              dedupKey,
              title: `Device Offline: ${device.deviceModel}`,
              message: `${device.deviceModel} has not reported telemetry or heartbeat for ${Math.round((nowMs - lastSeen) / 1000)}s (grace ${Math.round(graceMs / 1000)}s).`,
            },
            nowMs,
          );
          if (!res.deduplicated) summary.offlineAlertsRaised += 1;
        }
      } else if (openOffline) {
        openOffline.state = 'RESOLVED';
        openOffline.resolvedAtEpochMs = nowMs;
        this.store.persist();
        const recoveredPref = this.getNotificationPref(ownerChatId, device.deviceId, 'DEVICE_RECOVERED');
        if (recoveredPref.enabled !== false && !this.isMaintenanceSuppressed(ownerChatId, 'DEVICE_RECOVERED', nowMs)) {
          await this.raiseAlert(
            {
              ownerChatId,
              deviceId: device.deviceId,
              alertType: 'DEVICE_RECOVERED',
              severity: 'INFO',
              dedupKey: `recovered:${device.deviceId}:${nowMs}`,
              title: `Device Recovered: ${device.deviceModel}`,
              message: `${device.deviceModel} heartbeat resumed cleanly.`,
            },
            nowMs,
            true,
          );
          summary.recoveryAlertsRaised += 1;
        }
      }
    }

    // 5. Scheduled reports (E1 + G3)
    for (const sched of Object.values(this.store.state.scheduledReports || {})) {
      if (!sched.enabled || nowMs < sched.nextRunEpochMs) continue;
      this.generateSignedReport({
        ownerChatId: sched.ownerChatId,
        deviceId: sched.deviceId === '*' ? '' : sched.deviceId,
        cadence: sched.cadence,
        reportId: sched.reportId,
        nowMs,
      });
      const intervalMs = sched.cadence === 'WEEKLY' ? 7 * 86_400_000 : 86_400_000;
      sched.lastRunEpochMs = nowMs;
      sched.nextRunEpochMs = nowMs + intervalMs;
      this.store.persist();
      summary.reportsGenerated += 1;
    }

    return summary;
  }

  generateSignedReport({ ownerChatId = '', deviceId = '', cadence = 'ON_DEMAND', reportId = '', nowMs = this.now() }) {
    const allDevices = Object.values(this.store.state.devices || {}).filter((d) => {
      if (deviceId && d.deviceId !== deviceId) return false;
      if (ownerChatId && d.pairedOperatorChatId && d.pairedOperatorChatId !== ownerChatId) return false;
      return true;
    });
    const samples = (this.store.state.telemetrySamples || []).filter((s) =>
      allDevices.some((d) => d.deviceId === s.deviceId),
    );
    const openAlerts = Object.values(this.store.state.alertEvents || {}).filter(
      (a) => a.state === 'OPEN' && (!ownerChatId || a.ownerChatId === ownerChatId),
    );
    const activeSessions = Object.values(this.store.state.sessions || {}).filter(
      (s) => !s.revoked && nowMs < s.expiresAtEpochMs && allDevices.some((d) => d.deviceId === s.deviceId),
    );

    const payload = {
      reportSchemaVersion: 1,
      generatedAtEpochMs: nowMs,
      cadence,
      scopeDeviceId: deviceId || 'ALL_OWNED_DEVICES',
      deviceCount: allDevices.length,
      activeSessionCount: activeSessions.length,
      openAlertCount: openAlerts.length,
      devices: allDevices.map((d) => {
        const latest = samples.find((s) => s.deviceId === d.deviceId) || null;
        return {
          deviceId: d.deviceId,
          deviceModel: d.deviceModel,
          androidRelease: d.androidRelease,
          status: d.status,
          batteryPercent: latest?.batteryPercent ?? null,
          ramUsedMb: latest?.ramUsedMb ?? null,
          ramTotalMb: latest?.ramTotalMb ?? null,
          networkTransport: latest?.networkTransport ?? null,
          lastCapturedAtEpochMs: latest?.capturedAtEpochMs ?? null,
        };
      }),
    };

    const canonical = canonicalJsonStringify(payload);
    const signedDigestHex = sha256Hex(canonical);
    const signatureBase64 = this.signReportPayload ? this.signReportPayload(canonical) : '';
    const runId = `rep_${nowMs}_${crypto.randomBytes(4).toString('hex')}`;
    const run = {
      runId,
      reportId,
      ownerChatId,
      deviceId: deviceId || '*',
      cadence,
      status: 'SIGNED',
      summary: payload,
      signedDigestHex,
      signatureBase64,
      createdAtEpochMs: nowMs,
    };
    this.store.state.reportRuns[runId] = run;
    this.store.recordAudit(
      {
        category: 'SYSTEM',
        severity: 'INFO',
        deviceId: deviceId || '',
        title: `Signed Diagnostic Report Generated (${cadence})`,
        detail: `Report ${runId} signed with digest ${signedDigestHex.slice(0, 12)}…`,
      },
      nowMs,
    );
    return run;
  }

  evaluateSuspiciousActivity({ deviceId = '', ownerChatId = '', ruleId, title, explanation, evidence = {}, severity = 'SECURITY_ALERT' }, nowMs = this.now()) {
    const event = this.store.recordSecurityEvent(
      {
        deviceId,
        ownerChatId,
        ruleId,
        severity,
        title,
        explanation,
        evidence,
      },
      nowMs,
    );
    this.store.recordAudit(
      {
        category: 'SECURITY',
        severity: 'SECURITY_ALERT',
        deviceId,
        title: `Security Rule Triggered: ${title}`,
        detail: explanation,
      },
      nowMs,
    );
    return event;
  }
}
