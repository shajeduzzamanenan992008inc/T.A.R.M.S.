import crypto from 'node:crypto';
import { redactSecrets } from './security.js';

export const ALLOWED_REMOTE_COMMANDS = new Set([
  'REFRESH_TELEMETRY',
  'RUN_NETWORK_DIAGNOSTICS',
  'SYNC_APP_INVENTORY',
  'GENERATE_SIGNED_REPORT',
  'START_SUPPORT_SESSION',
  'STOP_SUPPORT_SESSION',
  'REQUEST_GUIDED_SCREEN_SHARE',
  'LOCK_TIME_LIMITED_GRANT',
  'REVOKE_SESSION',
  'NL_DEVICE_COMMAND',
]);

export const HIGH_RISK_COMMANDS = new Set([
  'SYNC_APP_INVENTORY',
  'REQUEST_GUIDED_SCREEN_SHARE',
  'REVOKE_SESSION',
  'LOCK_TIME_LIMITED_GRANT',
]);

export const COMMAND_TRANSITIONS = {
  PENDING: new Set(['AUTHORIZED', 'REJECTED', 'EXPIRED', 'CANCELLED']),
  AUTHORIZED: new Set(['DELIVERED', 'AWAITING_DEVICE_APPROVAL', 'EXECUTING', 'COMPLETED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'FAILED']),
  DELIVERED: new Set(['AWAITING_DEVICE_APPROVAL', 'EXECUTING', 'COMPLETED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'FAILED']),
  AWAITING_DEVICE_APPROVAL: new Set(['EXECUTING', 'COMPLETED', 'REJECTED', 'EXPIRED', 'CANCELLED', 'FAILED']),
  EXECUTING: new Set(['COMPLETED', 'FAILED', 'EXPIRED', 'CANCELLED']),
  COMPLETED: new Set(),
  REJECTED: new Set(),
  EXPIRED: new Set(),
  CANCELLED: new Set(),
  FAILED: new Set(),
};

export class CommandCenterService {
  constructor({ store, config, now = () => Date.now() }) {
    this.store = store;
    this.config = config;
    this.now = now;
  }

  enqueueCommand({
    deviceId,
    sessionId = '',
    ownerChatId = '',
    commandType,
    source = 'API',
    payload = {},
    autoAuthorize = false,
    ttlMs = this.config.commandTtlMs || 300_000,
  }, nowMs = this.now()) {
    const normalizedType = String(commandType || '').trim().toUpperCase();
    if (!ALLOWED_REMOTE_COMMANDS.has(normalizedType)) {
      return {
        ok: false,
        status: 400,
        code: 'COMMAND_NOT_ALLOWLISTED',
        message: `Command ${normalizedType || 'EMPTY'} is not in the safe T.A.R.M.S. allowlist.`,
      };
    }

    const device = this.store.state.devices[deviceId];
    if (!device || device.status !== 'ACTIVE') {
      return {
        ok: false,
        status: 404,
        code: 'DEVICE_NOT_FOUND',
        message: 'Target device is not active or registered.',
      };
    }

    if (device.pairedOperatorChatId && ownerChatId && device.pairedOperatorChatId !== ownerChatId) {
      return {
        ok: false,
        status: 403,
        code: 'CROSS_DEVICE_FORBIDDEN',
        message: 'Operator is not authorized for this device.',
      };
    }

    const assignment = (this.store.state.devicePolicyAssignments || {})[deviceId];
    const policy = assignment ? (this.store.state.devicePolicies || {})[assignment.policyId] : null;
    if (policy) {
      if (normalizedType === 'SYNC_APP_INVENTORY' && !policy.allowAppInventory) {
        return { ok: false, status: 403, code: 'POLICY_DENIED', message: 'Device policy prohibits remote app inventory sync.' };
      }
      if (normalizedType === 'REQUEST_GUIDED_SCREEN_SHARE' && !policy.allowScreenShare) {
        return { ok: false, status: 403, code: 'POLICY_DENIED', message: 'Device policy prohibits remote screen share requests.' };
      }
      if (normalizedType === 'REFRESH_TELEMETRY' && !policy.allowDiagnostics) {
        return { ok: false, status: 403, code: 'POLICY_DENIED', message: 'Device policy prohibits remote diagnostics.' };
      }
    }

    const secFactor = (this.store.state.ownerSecurityFactors || {})[ownerChatId];
    const requiresTotp = HIGH_RISK_COMMANDS.has(normalizedType) && Boolean(secFactor?.totpEnabled && secFactor?.totpVerified || policy?.requireTotpSensitive);
    const requiresBiometric = Boolean(policy?.requireBiometric) || HIGH_RISK_COMMANDS.has(normalizedType);
    const requiresApproval = HIGH_RISK_COMMANDS.has(normalizedType) || !autoAuthorize;

    const commandId = `cmd_${nowMs}_${crypto.randomBytes(5).toString('hex')}`;
    const initialStatus = autoAuthorize && !requiresTotp ? 'AUTHORIZED' : 'PENDING';
    const command = {
      commandId,
      deviceId,
      sessionId: sessionId || '',
      ownerChatId: ownerChatId || device.pairedOperatorChatId || '',
      commandType: normalizedType,
      source: String(source || 'API').toUpperCase(),
      status: initialStatus,
      payload,
      requiresApproval,
      requiresTotp,
      requiresBiometric,
      createdAtEpochMs: nowMs,
      authorizedAtEpochMs: initialStatus === 'AUTHORIZED' ? nowMs : undefined,
      expiresAtEpochMs: nowMs + Math.max(30_000, Number(ttlMs || 300_000)),
      resultSummary: initialStatus === 'AUTHORIZED' ? 'Authorized and queued for device.' : 'Queued in approval queue.',
      result: null,
      errorCode: '',
    };

    this.store.state.commands[commandId] = command;
    this.store.appendTimelineEvent(
      {
        sessionId: command.sessionId,
        deviceId: command.deviceId,
        eventType: 'COMMAND_ENQUEUED',
        actor: source,
        summary: `Command ${normalizedType} (${commandId.slice(0, 12)}…) created with status ${initialStatus}.`,
        metadata: { commandId, commandType: normalizedType },
      },
      nowMs,
    );
    return { ok: true, status: 201, command };
  }

  transitionCommand(commandId, nextStatus, { ownerChatId = '', summary = '', result = null, errorCode = '' } = {}, nowMs = this.now()) {
    const cmd = this.store.state.commands[commandId];
    if (!cmd) {
      return { ok: false, status: 404, code: 'COMMAND_NOT_FOUND', message: 'Command not found.' };
    }
    if (ownerChatId && cmd.ownerChatId && cmd.ownerChatId !== ownerChatId) {
      return { ok: false, status: 403, code: 'CROSS_DEVICE_FORBIDDEN', message: 'Cannot mutate command owned by another operator.' };
    }
    if (nowMs >= cmd.expiresAtEpochMs && !['COMPLETED', 'REJECTED', 'CANCELLED', 'FAILED', 'EXPIRED'].includes(cmd.status)) {
      cmd.status = 'EXPIRED';
      cmd.errorCode = 'COMMAND_EXPIRED';
      cmd.resultSummary = 'Command expired.';
      cmd.executedAtEpochMs = nowMs;
      this.store.persist();
      return { ok: false, status: 410, code: 'COMMAND_EXPIRED', message: 'Command has expired.' };
    }

    const allowedNext = COMMAND_TRANSITIONS[cmd.status];
    if (!allowedNext || !allowedNext.has(nextStatus)) {
      return {
        ok: false,
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: `Cannot transition command from ${cmd.status} to ${nextStatus}.`,
      };
    }

    cmd.status = nextStatus;
    if (nextStatus === 'AUTHORIZED') cmd.authorizedAtEpochMs = nowMs;
    if (nextStatus === 'DELIVERED') cmd.deliveredAtEpochMs = nowMs;
    if (['COMPLETED', 'REJECTED', 'CANCELLED', 'FAILED', 'EXPIRED'].includes(nextStatus)) {
      cmd.executedAtEpochMs = nowMs;
    }
    if (summary) cmd.resultSummary = redactSecrets(String(summary));
    if (result !== null) cmd.result = result;
    if (errorCode) cmd.errorCode = String(errorCode);

    this.store.appendTimelineEvent(
      {
        sessionId: cmd.sessionId,
        deviceId: cmd.deviceId,
        eventType: `COMMAND_${nextStatus}`,
        actor: ownerChatId || 'DEVICE',
        summary: `Command ${cmd.commandType} -> ${nextStatus}${cmd.resultSummary ? `: ${cmd.resultSummary}` : ''}`,
        metadata: { commandId: cmd.commandId, commandType: cmd.commandType },
      },
      nowMs,
    );
    return { ok: true, status: 200, command: cmd };
  }
}
