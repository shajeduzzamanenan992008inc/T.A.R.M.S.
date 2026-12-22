import crypto from 'node:crypto';
import {
  decryptSecretString,
  encryptSecretString,
  generateEcdsaSigningKeyPair,
  generateOpaqueToken,
  maskChatId,
  redactSecrets,
  sha256Hex,
  signPayloadEcdsaSha256,
  SlidingWindowRateLimiter,
  timingSafeEqualStr,
} from './security.js';

const BOT_TOKEN_REGEX = /^\d{6,15}:[A-Za-z0-9_-]{25,64}$/;
const CHAT_ID_REGEX = /^(-?\d{5,20}|@[A-Za-z][A-Za-z0-9_]{4,31})$/;
const TARMS_PACKAGE_NAME = 'com.tarms.app';
const TELEGRAM_CONFIRM_TTL_MS = 90_000;
const DEVICE_UNINSTALL_REQUEST_TTL_MS = 120_000;

export const ALLOWED_TELEGRAM_COMMANDS = new Set([
  '/start',
  '/help',
  '/menu',
  '/status',
  '/devices',
  '/device_info',
  '/diagnostics',
  '/session',
  '/revoke',
  '/uninstall',
  '/commands',
  '/alerts',
  '/security',
  '/reports',
  '/groups',
]);

export function createDefaultTelegramFetch() {
  return async (url, options = {}) => {
    const res = await fetch(url, options);
    const text = await res.text();
    let json = null;
    try {
      json = JSON.parse(text);
    } catch {
      json = null;
    }
    return { ok: res.ok, status: res.status, json };
  };
}

export class TelegramGatewayService {
  constructor({
    config,
    store,
    now = () => Date.now(),
    telegramFetch = createDefaultTelegramFetch(),
    signUninstallPayload = null,
    commandCenter = null,
    automationEngine = null,
  }) {
    this.config = config;
    this.store = store;
    this.now = now;
    this.telegramFetch = telegramFetch;
    this.commandCenter = commandCenter;
    this.automationEngine = automationEngine;
    if (typeof signUninstallPayload === 'function') {
      this.signUninstallPayload = signUninstallPayload;
    } else {
      const fallbackKeys = generateEcdsaSigningKeyPair();
      this.signUninstallPayload = (payload) => signPayloadEcdsaSha256(payload, fallbackKeys.privateKey);
    }
    this.chatLimiter = new SlidingWindowRateLimiter(config.rateLimitWindowMs, Math.min(config.rateLimitMaxRequests, 30));
  }

  isBridgeConfigured() {
    if (this.config.telegramBotToken) return true;
    return Object.values(this.store.state.telegramConnections).some((c) => !c.revoked);
  }

  async callTelegramApi(botToken, method, payload = null) {
    const url = `https://api.telegram.org/bot${botToken}/${method}`;
    const opts = payload
      ? {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload),
        }
      : { method: 'GET' };
    return this.telegramFetch(url, opts);
  }

  async connectTelegram(body) {
    const nowMs = this.now();
    const botToken = String(body.botToken || '').trim();
    const chatId = String(body.chatId || '').trim();
    if (!BOT_TOKEN_REGEX.test(botToken)) {
      return { status: 400, body: { code: 'TOKEN_FORMAT_INVALID', message: 'Invalid Telegram Bot Token format.' } };
    }
    if (!CHAT_ID_REGEX.test(chatId)) {
      return { status: 400, body: { code: 'CHAT_ID_FORMAT_INVALID', message: 'Invalid Telegram Chat ID format.' } };
    }

    let me;
    let chat;
    let action;
    try {
      me = await this.callTelegramApi(botToken, 'getMe');
      if (!me.ok || !me.json?.ok || !me.json?.result?.is_bot) {
        return {
          status: me.status === 401 || me.status === 403 ? 401 : 502,
          body: { code: 'TELEGRAM_AUTH_FAILED', message: redactSecrets(me.json?.description || 'Telegram getMe rejected bot token.') },
        };
      }

      chat = await this.callTelegramApi(botToken, `getChat?chat_id=${encodeURIComponent(chatId)}`);
      if (!chat.ok || !chat.json?.ok || !chat.json?.result) {
        return {
          status: 400,
          body: { code: 'TELEGRAM_CHAT_UNREACHABLE', message: redactSecrets(chat.json?.description || 'Telegram chat could not be resolved.') },
        };
      }

      action = await this.callTelegramApi(botToken, 'sendChatAction', { chat_id: chatId, action: 'typing' });
      if (!action.ok || !action.json?.ok) {
        return {
          status: 403,
          body: { code: 'TELEGRAM_DELIVERY_REJECTED', message: redactSecrets(action.json?.description || 'Bot cannot send actions to chat.') },
        };
      }
    } catch (err) {
      return {
        status: 502,
        body: { code: 'TELEGRAM_NETWORK_ERROR', message: redactSecrets(err?.message || 'Unable to reach Telegram Bot API.') },
      };
    }

    const connectionToken = generateOpaqueToken('tgconn');
    const connHash = sha256Hex(connectionToken);
    const bot = me.json.result;
    const chatRes = chat.json.result;
    const chatTitle = chatRes.title || chatRes.username || chatRes.first_name || 'Verified Chat';

    this.store.state.telegramConnections[connHash] = {
      connHash,
      encryptedBotToken: encryptSecretString(botToken, this.config.tokenSecret),
      chatId,
      chatIdMasked: maskChatId(chatId),
      botId: Number(bot.id || 0),
      botUsername: String(bot.username || ''),
      botDisplayName: String(bot.first_name || 'T.A.R.M.S. Bot'),
      chatTitle: String(chatTitle),
      chatType: String(chatRes.type || 'private'),
      createdAtEpochMs: nowMs,
      verifiedAtEpochMs: nowMs,
      revoked: false,
    };
    this.store.recordAudit(
      {
        category: 'CONNECTION',
        severity: 'INFO',
        title: 'Backend Proxy Telegram Connected',
        detail: `Verified @${bot.username || 'bot'} for ${maskChatId(chatId)}; token sealed server-side.`,
      },
      nowMs,
    );

    return {
      status: 200,
      body: {
        verified: true,
        botId: Number(bot.id || 0),
        botUsername: String(bot.username || ''),
        botDisplayName: String(bot.first_name || 'T.A.R.M.S. Bot'),
        chatTitle: String(chatTitle),
        chatType: String(chatRes.type || 'private'),
        connectionToken,
        message: 'Telegram Bot verified and sealed server-side.',
      },
    };
  }

  async verifyTelegramConnection(body) {
    const nowMs = this.now();
    const token = String(body.connectionToken || '').trim();
    const chatId = String(body.chatId || '').trim();
    const conn = this.store.state.telegramConnections[sha256Hex(token)];
    if (!conn || conn.revoked || (chatId && conn.chatId !== chatId)) {
      return {
        status: 401,
        body: { code: 'TOKEN_REVOKED_OR_UNAUTHORIZED', message: 'Telegram connection token is revoked or unknown.' },
      };
    }
    const botToken = decryptSecretString(conn.encryptedBotToken, this.config.tokenSecret);
    if (!botToken) {
      return { status: 401, body: { code: 'TOKEN_SEAL_ERROR', message: 'Stored Telegram token could not be decrypted.' } };
    }
    let me;
    let chat;
    try {
      me = await this.callTelegramApi(botToken, 'getMe');
      if (!me.ok || !me.json?.ok) {
        return {
          status: 401,
          body: { code: 'TOKEN_REVOKED_OR_UNAUTHORIZED', message: redactSecrets(me.json?.description || 'Telegram token rejected by Telegram API.') },
        };
      }
      chat = await this.callTelegramApi(botToken, `getChat?chat_id=${encodeURIComponent(conn.chatId)}`);
      if (!chat.ok || !chat.json?.ok) {
        return {
          status: 401,
          body: { code: 'CHAT_ACCESS_REVOKED', message: redactSecrets(chat.json?.description || 'Bot no longer has access to target chat.') },
        };
      }
    } catch (err) {
      return {
        status: 502,
        body: { code: 'TELEGRAM_NETWORK_ERROR', message: redactSecrets(err?.message || 'Unable to verify Telegram connection.') },
      };
    }
    conn.verifiedAtEpochMs = nowMs;
    this.store.persist();
    return {
      status: 200,
      body: {
        verified: true,
        botId: Number(me.json.result?.id || conn.botId),
        botUsername: String(me.json.result?.username || conn.botUsername),
        botDisplayName: String(me.json.result?.first_name || conn.botDisplayName),
        chatTitle: String(chat.json.result?.title || chat.json.result?.first_name || conn.chatTitle),
        chatType: String(chat.json.result?.type || conn.chatType),
        connectionToken: token,
        message: 'Live Telegram Bot proxy connection verified.',
      },
    };
  }

  async disconnectTelegram(body) {
    const nowMs = this.now();
    const token = String(body.connectionToken || '').trim();
    const conn = this.store.state.telegramConnections[sha256Hex(token)];
    if (conn) {
      conn.revoked = true;
      conn.encryptedBotToken = '';
      this.store.recordAudit(
        {
          category: 'CONNECTION',
          severity: 'SECURITY_ALERT',
          title: 'Backend Proxy Telegram Disconnected',
          detail: redactSecrets(String(body.reason || 'Disconnected by device owner')),
        },
        nowMs,
      );
    }
    return { status: 200, body: { disconnected: true } };
  }

  async publishGatewayEvent({ deviceId, sessionId, eventType, summary }) {
    const nowMs = this.now();
    const safeSummary = redactSecrets(String(summary || ''));
    const dev = this.store.state.devices[deviceId];
    const activeConn = this.findActiveConnectionForDevice(deviceId);
    let dispatchedToTelegram = false;
    const botToken = activeConn
      ? this.resolveBotToken(activeConn)
      : (this.config.telegramBotToken || null);
    const targetChatId = dev?.pairedOperatorChatId
      ? (activeConn?.chatId || (this.config.allowedChatIds.includes(dev.pairedOperatorChatId) ? dev.pairedOperatorChatId : ''))
      : (activeConn?.chatId || this.config.allowedChatIds[0] || '');

    if (botToken && targetChatId) {
      const text = `[T.A.R.M.S.] ${eventType} (${deviceId.slice(0, 12)}… / ${sessionId.slice(0, 8)}…): ${safeSummary}`;
      try {
        const res = await this.callTelegramApi(botToken, 'sendMessage', { chat_id: targetChatId, text });
        dispatchedToTelegram = Boolean(res.ok && res.json?.ok);
      } catch {
        dispatchedToTelegram = false;
      }
    }

    this.store.recordAudit(
      {
        category: 'CONNECTION',
        severity: 'INFO',
        deviceId,
        sessionId,
        title: `Gateway Event: ${eventType}`,
        detail: `${safeSummary} (telegramForwarded=${dispatchedToTelegram})`,
      },
      nowMs,
    );

    return {
      delivered: true,
      dispatchedToTelegram,
      serverTimeEpochMs: nowMs,
      message: dispatchedToTelegram ? 'Event forwarded via server-side Telegram Bot.' : 'Event recorded by backend gateway.',
    };
  }

  async handleWebhook(headers, body) {
    if (!this.config.telegramWebhookSecret) {
      this.store.recordAudit(
        {
          category: 'CONNECTION',
          severity: 'SECURITY_ALERT',
          title: 'Rejected Telegram Webhook (Secret Unconfigured)',
          detail: 'Webhook endpoint failed closed because TELEGRAM_WEBHOOK_SECRET is not configured.',
        },
        this.now(),
      );
      return { status: 503, body: { code: 'WEBHOOK_SECRET_NOT_CONFIGURED', message: 'Telegram webhook secret is not configured.' } };
    }
    const incomingSecret = String(headers['x-telegram-bot-api-secret-token'] || '');
    if (!timingSafeEqualStr(incomingSecret, this.config.telegramWebhookSecret)) {
      this.store.recordAudit(
        {
          category: 'CONNECTION',
          severity: 'SECURITY_ALERT',
          title: 'Rejected Telegram Webhook (Bad Secret)',
          detail: 'Webhook secret header failed timing-safe verification.',
        },
        this.now(),
      );
      return { status: 401, body: { code: 'INVALID_WEBHOOK_SECRET', message: 'Invalid Telegram webhook secret.' } };
    }
    const result = await this.handleTelegramUpdate(body);
    return { status: result.httpStatus || 200, body: result };
  }

  async handleTelegramUpdate(update) {
    const nowMs = this.now();
    const updateId = update?.update_id;
    if (updateId === undefined) {
      return { ok: true, ignored: true, reason: 'MISSING_UPDATE_ID' };
    }

    const msg = update?.message;
    const cq = update?.callback_query;

    if (cq && cq.id) {
      const updateKey = `upd_${updateId}`;
      if (this.store.state.processedTelegramUpdates[updateKey]) {
        return { ok: false, httpStatus: 409, code: 'REPLAYED_UPDATE', message: 'Duplicate Telegram update_id rejected.' };
      }
      this.store.state.processedTelegramUpdates[updateKey] = nowMs;
      this.store.persist();

      const fromId = cq.from?.id !== undefined && cq.from?.id !== null ? String(cq.from.id) : '';
      const msgChatId = cq.message?.chat?.id !== undefined && cq.message?.chat?.id !== null ? String(cq.message.chat.id) : '';
      const chatId = fromId || msgChatId;

      if (!chatId || (msgChatId && fromId && fromId !== msgChatId)) {
        this.store.recordAudit(
          {
            category: 'CONNECTION',
            severity: 'SECURITY_ALERT',
            title: 'Callback Query Operator Mismatch Blocked',
            detail: `Rejected callback query with mismatched/missing operator identity (${maskChatId(chatId)}).`,
          },
          nowMs,
        );
        await this.answerCallbackQuery(cq.id, 'Unauthorized operator identity.', true, chatId);
        return { ok: false, httpStatus: 403, code: 'UNAUTHORIZED_OPERATOR', message: 'Callback operator identity mismatch.' };
      }

      if (!this.chatLimiter.allow(`tg:${chatId}`, nowMs)) {
        await this.answerCallbackQuery(cq.id, 'Rate limited. Please slow down.', false, chatId);
        return { ok: false, httpStatus: 429, code: 'RATE_LIMITED', message: 'Too many requests. Slow down.' };
      }

      if (!this.isChatAuthorized(chatId)) {
        this.store.recordAudit(
          {
            category: 'CONNECTION',
            severity: 'SECURITY_ALERT',
            title: 'Unauthorized Telegram Callback Blocked',
            detail: `Rejected Telegram callback from unauthorized ${maskChatId(chatId)}.`,
          },
          nowMs,
        );
        await this.answerCallbackQuery(cq.id, 'Unauthorized operator.', true, chatId);
        return { ok: false, httpStatus: 403, code: 'UNAUTHORIZED_OPERATOR', message: 'Operator chat is not authorized.' };
      }

      const response = await this.handleCallbackQuery(cq, chatId, nowMs);
      await this.answerCallbackQuery(cq.id, response.toastText || '', false, chatId);
      if (response.replyText) {
        await this.tryReply(chatId, response.replyText, response.replyMarkup || null);
      }
      return { ok: response.ok, httpStatus: response.httpStatus || 200, ...response };
    }

    if (!msg || !msg.chat || !msg.text) {
      return { ok: true, ignored: true, reason: 'NON_TEXT_UPDATE' };
    }

    const updateKey = `upd_${updateId}`;
    if (this.store.state.processedTelegramUpdates[updateKey]) {
      return { ok: false, httpStatus: 409, code: 'REPLAYED_UPDATE', message: 'Duplicate Telegram update_id rejected.' };
    }
    this.store.state.processedTelegramUpdates[updateKey] = nowMs;
    this.store.persist();

    const chatId = String(msg.chat.id);
    if (!this.chatLimiter.allow(`tg:${chatId}`, nowMs)) {
      this.store.recordAudit(
        {
          category: 'CONNECTION',
          severity: 'WARNING',
          title: 'Telegram Command Rate Limited',
          detail: `Rate limit exceeded for ${maskChatId(chatId)}.`,
        },
        nowMs,
      );
      return { ok: false, httpStatus: 429, code: 'RATE_LIMITED', message: 'Too many commands. Slow down.' };
    }

    if (!this.isChatAuthorized(chatId)) {
      this.store.recordAudit(
        {
          category: 'CONNECTION',
          severity: 'SECURITY_ALERT',
          title: 'Unauthorized Telegram Operator Blocked',
          detail: `Rejected Telegram command from unauthorized ${maskChatId(chatId)}.`,
        },
        nowMs,
      );
      await this.tryReply(chatId, 'Unauthorized operator. Your Telegram Chat ID is not authorized for T.A.R.M.S.');
      return { ok: false, httpStatus: 403, code: 'UNAUTHORIZED_OPERATOR', message: 'Operator chat is not authorized.' };
    }

    const trimmedText = String(msg.text).trim();
    if (!trimmedText.startsWith('/')) {
      const nlResponse = await this.enqueueNaturalLanguageCommand(trimmedText, chatId, nowMs);
      await this.tryReply(chatId, nlResponse.replyText, nlResponse.replyMarkup || null);
      return { ok: nlResponse.ok, httpStatus: nlResponse.httpStatus || 200, ...nlResponse };
    }

    const parts = trimmedText.split(/\s+/);
    const rawCmd = parts[0].split('@')[0].toLowerCase();
    const arg1 = parts[1] ? parts[1].trim() : '';

    if (rawCmd === '/cmd' || rawCmd === '/nl') {
      const nlBody = trimmedText.slice(parts[0].length).trim();
      const nlResponse = await this.enqueueNaturalLanguageCommand(nlBody, chatId, nowMs);
      await this.tryReply(chatId, nlResponse.replyText, nlResponse.replyMarkup || null);
      return { ok: nlResponse.ok, httpStatus: nlResponse.httpStatus || 200, ...nlResponse };
    }

    if (!ALLOWED_TELEGRAM_COMMANDS.has(rawCmd)) {
      this.store.recordAudit(
        {
          category: 'CONNECTION',
          severity: 'SECURITY_ALERT',
          title: 'Unknown Telegram Command Rejected',
          detail: `Blocked disallowed command '${redactSecrets(rawCmd)}' from ${maskChatId(chatId)}.`,
        },
        nowMs,
      );
      await this.tryReply(chatId, 'Command not permitted. Use /help to list safe allowlisted commands.');
      return { ok: false, httpStatus: 400, code: 'COMMAND_NOT_ALLOWED', message: 'Unknown or disallowed command.' };
    }

    const response = await this.executeAllowlistedCommand(rawCmd, arg1, chatId, nowMs);
    await this.tryReply(chatId, response.replyText, response.replyMarkup || null);
    return { ok: response.ok, httpStatus: response.httpStatus || 200, ...response };
  }

  async enqueueNaturalLanguageCommand(rawText, chatId, nowMs) {
    const cleanText = String(rawText || '').trim();
    if (!cleanText || cleanText.length > 500) {
      return {
        ok: false,
        httpStatus: 400,
        code: 'INVALID_COMMAND_TEXT',
        replyText: 'Provide a concise natural-language command (1-500 characters).',
      };
    }
    if (!this.commandCenter) {
      return {
        ok: false,
        httpStatus: 503,
        code: 'COMMAND_CENTER_UNAVAILABLE',
        replyText: 'Command center service unavailable.',
      };
    }

    const ownedDevices = this.getDevicesForOperator(chatId);
    const resolution = this.resolveTargetDevice('', chatId, ownedDevices, false);
    if (resolution.error) {
      return {
        ok: false,
        httpStatus: resolution.httpStatus,
        code: resolution.code,
        replyText: resolution.error,
      };
    }

    const targetDevice = resolution.device;
    const activeSession = this.findActiveSessionForDevice(targetDevice.deviceId, nowMs);
    if (!activeSession) {
      return {
        ok: false,
        httpStatus: 403,
        code: 'NO_ACTIVE_SESSION',
        replyText: `Device ${targetDevice.deviceId} has no active authorized support session. Start a session on the device first.`,
      };
    }

    const enq = this.commandCenter.enqueueCommand(
      {
        deviceId: targetDevice.deviceId,
        sessionId: activeSession.sessionId,
        ownerChatId: chatId,
        commandType: 'NL_DEVICE_COMMAND',
        source: 'TELEGRAM',
        payload: {
          rawText: cleanText,
          chatId: String(chatId),
        },
        autoAuthorize: true,
      },
      nowMs,
    );
    if (!enq.ok) {
      return {
        ok: false,
        httpStatus: enq.status,
        code: enq.code,
        replyText: enq.message,
      };
    }

    this.store.persist();
    return {
      ok: true,
      httpStatus: 200,
      command: 'NL_DEVICE_COMMAND',
      commandId: enq.command.commandId,
      deviceId: targetDevice.deviceId,
      sessionId: activeSession.sessionId,
      replyText: `Natural-language command queued for ${targetDevice.deviceModel} (${enq.command.commandId}). On-device AI will translate and validate it before execution.`,
    };
  }

  async executeAllowlistedCommand(cmd, arg, chatId, nowMs) {
    if (cmd === '/start' || cmd === '/help') {
      return {
        ok: true,
        command: cmd,
        replyMarkup: this.buildMainMenuMarkup(chatId, arg, nowMs),
        replyText: [
          'T.A.R.M.S. Authorized Gateway Commands:',
          '/menu [deviceId] — Open interactive Command Center keyboard',
          '/devices — List your authorized paired devices & management controls',
          '/status [deviceId] — Check device pairing & session health',
          '/device_info [deviceId] — View latest owner-approved hardware snapshot',
          '/diagnostics [deviceId] — Request an owner-approved diagnostic snapshot',
          '/session [deviceId] — Inspect active support session & expiry',
          '/commands [deviceId] — Inspect queued commands & pending approvals',
          '/alerts — View open battery/offline/security alerts',
          '/security — View 2FA, grants & suspicious activity events',
          '/reports — View latest signed canonical diagnostic reports',
          '/groups — List fleet groups & device assignments',
          '/revoke <deviceId|sessionId> — Immediately revoke active session',
          '/uninstall [deviceId] — Start two-step owner-confirmed uninstall prompt',
        ].join('\n'),
      };
    }

    if (cmd === '/menu') {
      const ownedDevices = this.getDevicesForOperator(chatId);
      const selectedId = arg || ownedDevices[0]?.deviceId || '';
      return {
        ok: true,
        command: cmd,
        replyMarkup: this.buildMainMenuMarkup(chatId, selectedId, nowMs),
        replyText: [
          'T.A.R.M.S. Control Center',
          `Authorized devices: ${ownedDevices.length}`,
          selectedId ? `Target: ${selectedId}` : 'Tap a control below to inspect fleet health, alerts, sessions, or reports.',
        ].join('\n'),
      };
    }

    if (cmd === '/alerts') {
      const openAlerts = Object.values(this.store.state.alertEvents || {})
        .filter((a) => (!a.ownerChatId || a.ownerChatId === chatId) && a.state === 'OPEN')
        .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs)
        .slice(0, 8);
      if (openAlerts.length === 0) {
        return {
          ok: true,
          command: cmd,
          alerts: [],
          replyMarkup: this.buildMainMenuMarkup(chatId, arg, nowMs),
          replyText: 'No open alerts for your devices.',
        };
      }
      const inlineRows = openAlerts.slice(0, 4).map((a) => [
        {
          text: `Ack: ${a.title.slice(0, 28)}`,
          callback_data: this.issueCallbackNonce(chatId, `ALERT_ACK:${a.alertId}`, nowMs),
        },
      ]);
      inlineRows.push([{ text: 'Main Menu', callback_data: this.issueCallbackNonce(chatId, 'MENU_HOME', nowMs) }]);
      return {
        ok: true,
        command: cmd,
        alerts: openAlerts.map((a) => a.alertId),
        replyMarkup: { inline_keyboard: inlineRows },
        replyText: `Open Alerts (${openAlerts.length}):\n${openAlerts.map((a) => `• [${a.severity}] ${a.title}: ${a.message}`).join('\n')}`,
      };
    }

    if (cmd === '/security') {
      const factor = (this.store.state.ownerSecurityFactors || {})[chatId];
      const grants = Object.values(this.store.state.timeLimitedGrants || {})
        .filter((g) => (!g.ownerChatId || g.ownerChatId === chatId) && !g.revoked && g.expiresAtEpochMs > nowMs);
      const secEvents = Object.values(this.store.state.securityEvents || {})
        .filter((e) => !e.ownerChatId || e.ownerChatId === chatId)
        .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs)
        .slice(0, 5);
      return {
        ok: true,
        command: cmd,
        totpEnabled: Boolean(factor?.totpEnabled && factor?.totpVerified),
        activeGrantCount: grants.length,
        securityEventCount: secEvents.length,
        replyMarkup: this.buildMainMenuMarkup(chatId, arg, nowMs),
        replyText: [
          'T.A.R.M.S. Security Center:',
          `Owner 2FA (TOTP): ${factor?.totpEnabled && factor?.totpVerified ? 'ENABLED' : 'NOT CONFIGURED'}`,
          `Active Time-Limited Grants: ${grants.length}`,
          `Recent Security Rule Events: ${secEvents.length}`,
          ...secEvents.map((e) => `• [${e.severity}] ${e.title}: ${e.explanation}`),
        ].join('\n'),
      };
    }

    if (cmd === '/reports') {
      const runs = Object.values(this.store.state.reportRuns || {})
        .filter((r) => !r.ownerChatId || r.ownerChatId === chatId)
        .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs)
        .slice(0, 5);
      if (runs.length === 0) {
        return {
          ok: true,
          command: cmd,
          reports: [],
          replyMarkup: this.buildMainMenuMarkup(chatId, arg, nowMs),
          replyText: 'No signed diagnostic reports generated yet.',
        };
      }
      return {
        ok: true,
        command: cmd,
        reports: runs.map((r) => r.runId),
        replyMarkup: this.buildMainMenuMarkup(chatId, arg, nowMs),
        replyText: [
          'Latest Signed Diagnostic Reports:',
          ...runs.map((r) => `• ${r.runId} (${r.cadence}) · devices=${r.summary?.deviceCount ?? 0} · sha256=${r.signedDigestHex.slice(0, 12)}…`),
        ].join('\n'),
      };
    }

    if (cmd === '/groups') {
      const groups = Object.values(this.store.state.deviceGroups || {})
        .filter((g) => !g.ownerChatId || g.ownerChatId === chatId);
      const members = Object.values(this.store.state.deviceGroupMembers || {});
      return {
        ok: true,
        command: cmd,
        groups: groups.map((g) => g.groupId),
        replyMarkup: this.buildMainMenuMarkup(chatId, arg, nowMs),
        replyText: groups.length === 0
          ? 'No device groups defined yet.'
          : `Device Groups (${groups.length}):\n${groups.map((g) => `• ${g.name} (${members.filter((m) => m.groupId === g.groupId).length} devices)`).join('\n')}`,
      };
    }

    if (cmd === '/commands') {
      const ownedIds = new Set(this.getDevicesForOperator(chatId).map((d) => d.deviceId));
      const cmds = Object.values(this.store.state.commands || {})
        .filter((c) => ownedIds.has(c.deviceId) && (!arg || c.deviceId === arg))
        .sort((a, b) => b.createdAtEpochMs - a.createdAtEpochMs)
        .slice(0, 8);
      const inlineRows = cmds
        .filter((c) => c.status === 'PENDING')
        .slice(0, 4)
        .map((c) => [
          { text: `Authorize ${c.commandType.slice(0, 14)}`, callback_data: this.issueCallbackNonce(chatId, `CMD_APPROVE:${c.commandId}`, nowMs) },
          { text: 'Reject', callback_data: this.issueCallbackNonce(chatId, `CMD_REJECT:${c.commandId}`, nowMs) },
        ]);
      inlineRows.push([{ text: 'Main Menu', callback_data: this.issueCallbackNonce(chatId, 'MENU_HOME', nowMs) }]);
      return {
        ok: true,
        command: cmd,
        commands: cmds.map((c) => c.commandId),
        replyMarkup: { inline_keyboard: inlineRows },
        replyText: cmds.length === 0
          ? 'No queued commands for your devices.'
          : `Command Center Queue (${cmds.length}):\n${cmds.map((c) => `• ${c.commandId.slice(0, 14)} · ${c.commandType} [${c.status}]`).join('\n')}`,
      };
    }

    const ownedDevices = this.getDevicesForOperator(chatId);

    if (cmd === '/devices') {
      if (ownedDevices.length === 0) {
        return { ok: true, command: cmd, devices: [], replyText: 'No paired devices authorized for your operator account.' };
      }
      const inlineRows = [];
      const lines = ownedDevices.map((d) => {
        const activeSess = this.findActiveSessionForDevice(d.deviceId, nowMs);
        if (activeSess) {
          inlineRows.push([
            {
              text: ownedDevices.length > 1 ? `Uninstall App (${d.deviceModel.slice(0, 18)})` : 'Uninstall App',
              callback_data: `uninst:req:${d.deviceId}`,
            },
          ]);
        }
        return `• ${d.deviceId} (${d.deviceModel}) — ${activeSess ? `SESSION ACTIVE (${activeSess.sessionId})` : d.status}`;
      });
      return {
        ok: true,
        command: cmd,
        devices: ownedDevices.map((d) => d.deviceId),
        replyMarkup: inlineRows.length > 0 ? { inline_keyboard: inlineRows.slice(0, 5) } : null,
        replyText: `Authorized Devices:\n${lines.join('\n')}`,
      };
    }

    const resolution = this.resolveTargetDevice(arg, chatId, ownedDevices, cmd === '/revoke');
    if (resolution.error) {
      return { ok: false, httpStatus: resolution.httpStatus, code: resolution.code, command: cmd, replyText: resolution.error };
    }

    const targetDevice = resolution.device;
    const activeSession = this.findActiveSessionForDevice(targetDevice.deviceId, nowMs);

    if (cmd === '/revoke') {
      const targetSession = arg
        ? this.store.state.sessions[arg] || activeSession
        : activeSession;
      if (!targetSession || targetSession.deviceId !== targetDevice.deviceId) {
        return { ok: false, httpStatus: 404, code: 'SESSION_NOT_FOUND', command: cmd, replyText: 'No matching active session found for revocation.' };
      }
      if (targetSession.revoked) {
        targetSession.screenShareActive = false;
        this.store.persist();
        return {
          ok: true,
          command: cmd,
          sessionId: targetSession.sessionId,
          replyText: `Session ${targetSession.sessionId} is already revoked.`,
        };
      }
      targetSession.revoked = true;
      targetSession.revocationReason = `Revoked via Telegram gateway by ${maskChatId(chatId)}`;
      targetSession.status = 'REVOKED';
      targetSession.screenShareActive = false;
      this.store.recordAudit(
        {
          category: 'SESSION',
          severity: 'SECURITY_ALERT',
          deviceId: targetDevice.deviceId,
          sessionId: targetSession.sessionId,
          title: 'Session Revoked via Telegram Command',
          detail: `Operator ${maskChatId(chatId)} revoked session ${targetSession.sessionId.slice(0, 8)}….`,
        },
        nowMs,
      );
      return {
        ok: true,
        command: cmd,
        sessionId: targetSession.sessionId,
        replyText: `Session ${targetSession.sessionId} revoked immediately.`,
      };
    }

    if (!activeSession) {
      return {
        ok: false,
        httpStatus: 403,
        code: 'NO_ACTIVE_SESSION',
        command: cmd,
        replyText: `Device ${targetDevice.deviceId} has no active authorized support session. Start a session on the device first.`,
      };
    }

    if (cmd === '/status' || cmd === '/session') {
      const remSec = Math.max(0, Math.floor((activeSession.expiresAtEpochMs - nowMs) / 1000));
      return {
        ok: true,
        command: cmd,
        deviceId: targetDevice.deviceId,
        sessionId: activeSession.sessionId,
        replyMarkup: {
          inline_keyboard: [[{ text: 'Uninstall App', callback_data: `uninst:req:${targetDevice.deviceId}` }]],
        },
        replyText: `Device ${targetDevice.deviceId} (${targetDevice.deviceModel})\nSession: ${activeSession.sessionId}\nStatus: ACTIVE (${remSec}s remaining)\nScopes: ${activeSession.activeScopes.join(', ')}`,
      };
    }

    if (cmd === '/uninstall') {
      return this.initiateUninstallConfirmation(targetDevice, activeSession, chatId, nowMs, '/uninstall');
    }

    if (cmd === '/device_info') {
      const latestDiag = Object.values(this.store.state.diagnosticRequests)
        .filter((r) => r.deviceId === targetDevice.deviceId && r.status === 'APPROVED' && r.snapshot)
        .sort((a, b) => (b.completedAtEpochMs || 0) - (a.completedAtEpochMs || 0))[0];
      if (!latestDiag) {
        return {
          ok: true,
          command: cmd,
          deviceId: targetDevice.deviceId,
          replyText: `Device ${targetDevice.deviceModel} (Android ${targetDevice.androidRelease}, SDK ${targetDevice.sdkInt}). No owner-approved snapshot uploaded yet; run /diagnostics to request one.`,
        };
      }
      const s = latestDiag.snapshot;
      return {
        ok: true,
        command: cmd,
        deviceId: targetDevice.deviceId,
        snapshot: s,
        replyText: `${s.manufacturer} ${s.model} · Android ${s.androidRelease} (SDK ${s.sdkInt})\nBattery: ${s.batteryPercent}%${s.isCharging ? ' (Charging)' : ''}\nRAM: ${s.usedRamMb}/${s.totalRamMb} MB · Storage: ${s.usedStorageGb}/${s.totalStorageGb} GB · Net: ${s.networkTransport}`,
      };
    }

    if (cmd === '/diagnostics') {
      if (!activeSession.activeScopes.includes('DIAGNOSTICS_READ_ONLY')) {
        return {
          ok: false,
          httpStatus: 403,
          code: 'SCOPE_NOT_AUTHORIZED',
          command: cmd,
          replyText: 'DIAGNOSTICS_READ_ONLY scope is not active for this session.',
        };
      }
      const requestId = `diag_${generateOpaqueToken('req')}`;
      const diagReq = {
        requestId,
        deviceId: targetDevice.deviceId,
        sessionId: activeSession.sessionId,
        requestedScope: 'DIAGNOSTICS_READ_ONLY',
        reason: 'Operator requested read-only health snapshot via Telegram /diagnostics',
        requestedByOperator: `Telegram Operator (${maskChatId(chatId)})`,
        issuedAtEpochMs: nowMs,
        expiresAtEpochMs: nowMs + 120_000,
        serverAuthorized: true,
        status: 'PENDING_OWNER_APPROVAL',
        snapshot: null,
      };
      this.store.state.diagnosticRequests[requestId] = diagReq;
      this.store.recordAudit(
        {
          category: 'SESSION',
          severity: 'INFO',
          deviceId: targetDevice.deviceId,
          sessionId: activeSession.sessionId,
          title: 'Diagnostic Request Queued from Telegram',
          detail: `Request ${requestId.slice(0, 12)}… awaits explicit owner approval on device.`,
        },
        nowMs,
      );
      return {
        ok: true,
        command: cmd,
        requestId,
        deviceId: targetDevice.deviceId,
        sessionId: activeSession.sessionId,
        replyText: `Diagnostic request ${requestId} queued. Waiting for explicit owner approval on ${targetDevice.deviceModel}.`,
      };
    }

    return { ok: false, httpStatus: 400, code: 'UNHANDLED_COMMAND', replyText: 'Unsupported command.' };
  }

  initiateUninstallConfirmation(targetDevice, activeSession, chatId, nowMs, triggerSource) {
    if (!targetDevice || targetDevice.status !== 'ACTIVE') {
      return {
        ok: false,
        httpStatus: 404,
        code: 'DEVICE_NOT_FOUND',
        toastText: 'Device is not active.',
        replyText: 'Target device is not active or registered.',
      };
    }
    if (!activeSession || activeSession.revoked || nowMs >= activeSession.expiresAtEpochMs) {
      return {
        ok: false,
        httpStatus: 403,
        code: 'NO_ACTIVE_SESSION',
        toastText: 'No active session.',
        replyText: `Device ${targetDevice.deviceId} has no active non-expired session. Remote uninstall cannot be requested.`,
      };
    }

    // Expire any stale AWAITING_TELEGRAM_CONFIRM or PENDING_DEVICE_CONFIRMATION first.
    for (const r of Object.values(this.store.state.uninstallRequests)) {
      if (r.deviceId !== targetDevice.deviceId) continue;
      if (r.status === 'AWAITING_TELEGRAM_CONFIRM' && nowMs >= r.confirmExpiresAtEpochMs) {
        r.status = 'EXPIRED';
        r.outcomeDetail = 'Telegram confirmation prompt expired.';
        r.completedAtEpochMs = nowMs;
      } else if (r.status === 'PENDING_DEVICE_CONFIRMATION' && nowMs >= r.expiresAtEpochMs) {
        r.status = 'EXPIRED';
        r.outcomeDetail = 'Signed device uninstall request expired before completion.';
        r.completedAtEpochMs = nowMs;
      }
    }

    const alreadyPending = Object.values(this.store.state.uninstallRequests).find(
      (r) => r.deviceId === targetDevice.deviceId && r.status === 'PENDING_DEVICE_CONFIRMATION' && r.expiresAtEpochMs > nowMs,
    );
    if (alreadyPending) {
      this.store.persist();
      return {
        ok: false,
        httpStatus: 409,
        code: 'UNINSTALL_ALREADY_PENDING',
        requestId: alreadyPending.requestId,
        toastText: 'Uninstall confirmation already pending on device.',
        replyText: `An uninstall request (${alreadyPending.requestId}) is already pending on ${targetDevice.deviceModel} (session ${alreadyPending.sessionId}).`,
      };
    }

    // Supersede any unconfirmed older Telegram prompt for this device so only the latest confirmation button works.
    for (const r of Object.values(this.store.state.uninstallRequests)) {
      if (r.deviceId === targetDevice.deviceId && r.status === 'AWAITING_TELEGRAM_CONFIRM') {
        r.status = 'CANCELLED_BY_OPERATOR';
        r.outcomeDetail = 'Superseded by a newer uninstall confirmation prompt.';
        r.completedAtEpochMs = nowMs;
      }
    }

    const requestId = `uninst_${crypto.randomBytes(8).toString('hex')}`;
    const confirmId = crypto.randomBytes(10).toString('hex');
    const confirmExpiresAtEpochMs = nowMs + TELEGRAM_CONFIRM_TTL_MS;
    this.store.state.uninstallRequests[requestId] = {
      requestId,
      confirmId,
      deviceId: targetDevice.deviceId,
      sessionId: activeSession.sessionId,
      requestedByChatId: chatId,
      requestedByOperator: `Telegram Operator (${maskChatId(chatId)})`,
      targetPackageName: TARMS_PACKAGE_NAME,
      reason: `Owner-initiated remote uninstall via ${triggerSource}`,
      nonce: '',
      issuedAtEpochMs: nowMs,
      confirmExpiresAtEpochMs,
      expiresAtEpochMs: confirmExpiresAtEpochMs,
      serverSignatureBase64: '',
      status: 'AWAITING_TELEGRAM_CONFIRM',
      outcomeDetail: '',
    };
    this.store.recordAudit(
      {
        category: 'SECURITY',
        severity: 'WARNING',
        deviceId: targetDevice.deviceId,
        sessionId: activeSession.sessionId,
        title: 'Remote Uninstall Confirmation Requested',
        detail: `Operator ${maskChatId(chatId)} opened step-1 uninstall prompt for ${targetDevice.deviceModel} (${requestId}).`,
      },
      nowMs,
    );

    return {
      ok: true,
      command: triggerSource,
      stage: 'AWAITING_TELEGRAM_CONFIRM',
      requestId,
      confirmId,
      deviceId: targetDevice.deviceId,
      sessionId: activeSession.sessionId,
      confirmExpiresAtEpochMs,
      toastText: 'Confirm destructive action in message.',
      replyMarkup: {
        inline_keyboard: [
          [
            { text: 'Confirm Uninstall', callback_data: `uninst:yes:${confirmId}` },
            { text: 'Cancel', callback_data: `uninst:no:${confirmId}` },
          ],
        ],
      },
      replyText: [
        'Confirm Destructive Action: Remote App Uninstall Request',
        `Device Name: ${targetDevice.deviceModel}`,
        `Device ID: ${targetDevice.deviceId}`,
        `Session ID: ${activeSession.sessionId}`,
        `Target Package: ${TARMS_PACKAGE_NAME}`,
        '',
        'Nothing will be uninstalled without your second confirmation below AND physical user approval on the phone via Android\'s system uninstall dialog.',
        `Confirmation expires in ${Math.floor(TELEGRAM_CONFIRM_TTL_MS / 1000)}s.`,
      ].join('\n'),
    };
  }

  async handleCallbackQuery(cq, chatId, nowMs) {
    const data = String(cq.data || '').trim();
    const ownedDevices = this.getDevicesForOperator(chatId);

    if (data.startsWith('cb_')) {
      return this.handleSignedNonceCallback(data, chatId, nowMs);
    }

    if (data.startsWith('uninst:req:')) {
      const targetDeviceId = data.slice('uninst:req:'.length).trim();
      const resolution = this.resolveTargetDevice(targetDeviceId, chatId, ownedDevices, false);
      if (resolution.error) {
        return {
          ok: false,
          httpStatus: resolution.httpStatus,
          code: resolution.code,
          toastText: resolution.error.slice(0, 120),
          replyText: resolution.error,
        };
      }
      const targetDevice = resolution.device;
      const activeSession = this.findActiveSessionForDevice(targetDevice.deviceId, nowMs);
      return this.initiateUninstallConfirmation(targetDevice, activeSession, chatId, nowMs, 'Telegram inline button');
    }

    const isYes = data.startsWith('uninst:yes:');
    const isNo = data.startsWith('uninst:no:');
    if (isYes || isNo) {
      const confirmId = data.split(':')[2] || '';
      const rec = Object.values(this.store.state.uninstallRequests).find((r) => r.confirmId === confirmId);
      if (!rec) {
        return {
          ok: false,
          httpStatus: 404,
          code: 'UNINSTALL_CONFIRM_NOT_FOUND',
          toastText: 'Confirmation request not found.',
          replyText: 'Uninstall confirmation request was not found or is no longer valid.',
        };
      }

      const dev = this.store.state.devices[rec.deviceId];
      if (rec.requestedByChatId !== chatId || (dev?.pairedOperatorChatId && dev.pairedOperatorChatId !== chatId) || !ownedDevices.some((d) => d.deviceId === rec.deviceId)) {
        this.store.recordAudit(
          {
            category: 'SECURITY',
            severity: 'SECURITY_ALERT',
            deviceId: rec.deviceId,
            sessionId: rec.sessionId,
            title: 'Cross-Operator Uninstall Callback Blocked',
            detail: `Blocked ${maskChatId(chatId)} from acting on confirmation owned by another operator.`,
          },
          nowMs,
        );
        return {
          ok: false,
          httpStatus: 403,
          code: 'CROSS_DEVICE_FORBIDDEN',
          toastText: 'Access denied for this device.',
          replyText: 'Access denied: you are not authorized to confirm uninstall for this device.',
        };
      }

      if (rec.status !== 'AWAITING_TELEGRAM_CONFIRM') {
        return {
          ok: false,
          httpStatus: 409,
          code: 'UNINSTALL_CONFIRM_REPLAY',
          toastText: 'Confirmation already resolved.',
          replyText: `Confirmation already processed (current status: ${rec.status}). Duplicate taps are ignored.`,
        };
      }

      if (nowMs >= rec.confirmExpiresAtEpochMs) {
        rec.status = 'EXPIRED';
        rec.outcomeDetail = 'Telegram confirmation prompt expired before confirmation.';
        rec.completedAtEpochMs = nowMs;
        this.store.recordAudit(
          {
            category: 'SECURITY',
            severity: 'WARNING',
            deviceId: rec.deviceId,
            sessionId: rec.sessionId,
            title: 'Uninstall Confirmation Expired',
            detail: `Confirmation prompt for ${rec.requestId} expired before operator decision.`,
          },
          nowMs,
        );
        return {
          ok: false,
          httpStatus: 410,
          code: 'UNINSTALL_CONFIRM_EXPIRED',
          toastText: 'Confirmation expired.',
          replyText: `Uninstall confirmation for ${dev?.deviceModel || rec.deviceId} expired. Start a fresh request if still needed.`,
        };
      }

      if (isNo) {
        rec.status = 'CANCELLED_BY_OPERATOR';
        rec.outcomeDetail = 'Cancelled by operator during Telegram confirmation.';
        rec.completedAtEpochMs = nowMs;
        this.store.recordAudit(
          {
            category: 'SECURITY',
            severity: 'INFO',
            deviceId: rec.deviceId,
            sessionId: rec.sessionId,
            title: 'Remote Uninstall Cancelled in Telegram',
            detail: `Operator cancelled uninstall request ${rec.requestId} prior to dispatch.`,
          },
          nowMs,
        );
        return {
          ok: true,
          stage: 'CANCELLED_BY_OPERATOR',
          requestId: rec.requestId,
          deviceId: rec.deviceId,
          sessionId: rec.sessionId,
          toastText: 'Uninstall cancelled.',
          replyText: `Cancelled remote uninstall request for ${dev?.deviceModel || rec.deviceId} (${rec.deviceId}). T.A.R.M.S. remains installed.`,
        };
      }

      // Re-verify active session freshness before issuing cryptographic signature.
      const session = this.store.state.sessions[rec.sessionId];
      if (!dev || dev.status !== 'ACTIVE' || !session || session.deviceId !== rec.deviceId || session.revoked || nowMs >= session.expiresAtEpochMs) {
        rec.status = 'REJECTED_SESSION_INVALID';
        rec.outcomeDetail = 'Session was revoked, stale, or expired before confirmation.';
        rec.completedAtEpochMs = nowMs;
        this.store.recordAudit(
          {
            category: 'SECURITY',
            severity: 'SECURITY_ALERT',
            deviceId: rec.deviceId,
            sessionId: rec.sessionId,
            title: 'Uninstall Rejected — Stale or Revoked Session',
            detail: `Blocked signed uninstall issuance for ${rec.deviceId} because session ${rec.sessionId} is inactive.`,
          },
          nowMs,
        );
        return {
          ok: false,
          httpStatus: 403,
          code: 'SESSION_STALE_OR_REVOKED',
          toastText: 'Session is stale or revoked.',
          replyText: `Cannot issue uninstall request: session ${rec.sessionId} on ${rec.deviceId} is revoked or expired.`,
        };
      }

      const issuedAtEpochMs = nowMs;
      const expiresAtEpochMs = Math.min(nowMs + DEVICE_UNINSTALL_REQUEST_TTL_MS, session.expiresAtEpochMs);
      const nonce = generateOpaqueToken('unonce');
      const canonicalPayload = `UNINSTALL_REQ|${rec.requestId}|${rec.deviceId}|${rec.sessionId}|${rec.targetPackageName}|${nonce}|${issuedAtEpochMs}|${expiresAtEpochMs}`;
      const signature = this.signUninstallPayload(canonicalPayload);

      rec.nonce = nonce;
      rec.issuedAtEpochMs = issuedAtEpochMs;
      rec.confirmedAtEpochMs = nowMs;
      rec.expiresAtEpochMs = expiresAtEpochMs;
      rec.serverSignatureBase64 = signature;
      rec.status = 'PENDING_DEVICE_CONFIRMATION';
      rec.outcomeDetail = 'Signed uninstall request queued for target device heartbeat.';

      this.store.recordAudit(
        {
          category: 'SECURITY',
          severity: 'SECURITY_ALERT',
          deviceId: rec.deviceId,
          sessionId: rec.sessionId,
          title: 'Signed Remote Uninstall Request Issued',
          detail: `Dispatched signed short-lived uninstall request ${rec.requestId} for ${dev.deviceModel} (exp ${Math.max(1, Math.floor((expiresAtEpochMs - nowMs) / 1000))}s).`,
        },
        nowMs,
      );

      return {
        ok: true,
        stage: 'PENDING_DEVICE_CONFIRMATION',
        requestId: rec.requestId,
        deviceId: rec.deviceId,
        sessionId: rec.sessionId,
        expiresAtEpochMs,
        toastText: 'Signed request sent to device.',
        replyText: [
          `Signed remote uninstall request queued for ${dev.deviceModel}.`,
          `Device ID: ${rec.deviceId}`,
          `Session ID: ${rec.sessionId}`,
          `Request ID: ${rec.requestId}`,
          `Target Package: ${rec.targetPackageName}`,
          `Expires in ${Math.max(1, Math.floor((expiresAtEpochMs - nowMs) / 1000))}s.`,
          'Waiting for the target app heartbeat and physical user confirmation on Android\'s system uninstall dialog.',
        ].join('\n'),
      };
    }

    return {
      ok: false,
      httpStatus: 400,
      code: 'CALLBACK_NOT_ALLOWED',
      toastText: 'Unsupported action.',
      replyText: 'Unsupported callback action.',
    };
  }

  issueCallbackNonce(chatId, action, nowMs = this.now(), targetDeviceId = '') {
    const nonce = `cb_${crypto.randomBytes(8).toString('hex')}`;
    this.store.state.telegramCallbackNonces = this.store.state.telegramCallbackNonces || {};
    this.store.state.telegramCallbackNonces[nonce] = {
      nonce,
      ownerChatId: String(chatId),
      action: String(action),
      targetDeviceId: String(targetDeviceId || ''),
      expiresAtEpochMs: nowMs + TELEGRAM_CONFIRM_TTL_MS,
      consumed: false,
    };
    return nonce;
  }

  buildMainMenuMarkup(chatId, deviceId = '', nowMs = this.now()) {
    const targetSuffix = deviceId ? `:${deviceId}` : '';
    return {
      inline_keyboard: [
        [
          { text: 'Dashboard', callback_data: this.issueCallbackNonce(chatId, `MENU_STATUS${targetSuffix}`, nowMs, deviceId) },
          { text: 'Devices', callback_data: this.issueCallbackNonce(chatId, 'MENU_DEVICES', nowMs) },
        ],
        [
          { text: 'Device Info', callback_data: this.issueCallbackNonce(chatId, `MENU_DEVICE_INFO${targetSuffix}`, nowMs, deviceId) },
          { text: 'Diagnostics', callback_data: this.issueCallbackNonce(chatId, `MENU_DIAGNOSTICS${targetSuffix}`, nowMs, deviceId) },
        ],
        [
          { text: 'Sessions', callback_data: this.issueCallbackNonce(chatId, `MENU_SESSIONS${targetSuffix}`, nowMs, deviceId) },
          { text: 'Security', callback_data: this.issueCallbackNonce(chatId, 'MENU_SECURITY', nowMs) },
        ],
        [
          { text: 'Reports', callback_data: this.issueCallbackNonce(chatId, 'MENU_REPORTS', nowMs) },
          { text: 'Help', callback_data: this.issueCallbackNonce(chatId, 'MENU_HELP', nowMs) },
        ],
      ],
    };
  }

  async handleSignedNonceCallback(nonce, chatId, nowMs) {
    const record = (this.store.state.telegramCallbackNonces || {})[nonce];
    if (!record) {
      return {
        ok: false,
        httpStatus: 404,
        code: 'CALLBACK_NONCE_NOT_FOUND',
        toastText: 'Menu action expired or unknown.',
        replyText: 'Action token not found. Use /menu to refresh buttons.',
      };
    }
    if (record.ownerChatId !== chatId) {
      this.store.recordAudit(
        {
          category: 'SECURITY',
          severity: 'SECURITY_ALERT',
          deviceId: record.targetDeviceId || '',
          title: 'Cross-Operator Menu Callback Blocked',
          detail: `Blocked ${maskChatId(chatId)} from using callback nonce owned by another operator.`,
        },
        nowMs,
      );
      return {
        ok: false,
        httpStatus: 403,
        code: 'CROSS_DEVICE_FORBIDDEN',
        toastText: 'Unauthorized action token.',
        replyText: 'Access denied: callback token belongs to a different operator.',
      };
    }
    if (record.consumed) {
      return {
        ok: false,
        httpStatus: 409,
        code: 'CALLBACK_NONCE_REPLAY',
        toastText: 'Button already used.',
        replyText: 'Single-use callback token already consumed. Open /menu for fresh actions.',
      };
    }
    if (nowMs >= record.expiresAtEpochMs) {
      record.consumed = true;
      this.store.persist();
      return {
        ok: false,
        httpStatus: 410,
        code: 'CALLBACK_NONCE_EXPIRED',
        toastText: 'Button expired.',
        replyText: 'Menu action token expired. Run /menu for fresh buttons.',
      };
    }

    record.consumed = true;
    this.store.persist();

    const [verb, arg1 = '', arg2 = ''] = String(record.action).split(':');
    const targetDeviceId = arg1 || record.targetDeviceId || '';
    switch (verb) {
      case 'MENU_HOME':
        return { ...(await this.executeAllowlistedCommand('/menu', targetDeviceId, chatId, nowMs)), toastText: 'Menu refreshed' };
      case 'MENU_DEVICES':
        return { ...(await this.executeAllowlistedCommand('/devices', '', chatId, nowMs)), toastText: 'Devices loaded' };
      case 'MENU_STATUS':
        return { ...(await this.executeAllowlistedCommand('/status', targetDeviceId, chatId, nowMs)), toastText: 'Status loaded' };
      case 'MENU_DEVICE_INFO':
        return { ...(await this.executeAllowlistedCommand('/device_info', targetDeviceId, chatId, nowMs)), toastText: 'Device info loaded' };
      case 'MENU_DIAGNOSTICS':
        return { ...(await this.executeAllowlistedCommand('/diagnostics', targetDeviceId, chatId, nowMs)), toastText: 'Diagnostics queued' };
      case 'MENU_SESSIONS':
        return { ...(await this.executeAllowlistedCommand('/session', targetDeviceId, chatId, nowMs)), toastText: 'Session status' };
      case 'MENU_SECURITY':
        return { ...(await this.executeAllowlistedCommand('/security', '', chatId, nowMs)), toastText: 'Security overview' };
      case 'MENU_REPORTS':
        return { ...(await this.executeAllowlistedCommand('/reports', '', chatId, nowMs)), toastText: 'Signed reports' };
      case 'MENU_HELP':
        return { ...(await this.executeAllowlistedCommand('/help', '', chatId, nowMs)), toastText: 'Help guide' };
      case 'ALERT_ACK': {
        const alert = (this.store.state.alertEvents || {})[arg1];
        if (!alert || (alert.ownerChatId && alert.ownerChatId !== chatId)) {
          return { ok: false, httpStatus: 404, code: 'ALERT_NOT_FOUND', toastText: 'Alert not found.', replyText: 'Alert not found.' };
        }
        alert.state = 'ACKNOWLEDGED';
        alert.acknowledgedAtEpochMs = nowMs;
        this.store.persist();
        return {
          ok: true,
          toastText: 'Alert acknowledged',
          replyMarkup: this.buildMainMenuMarkup(chatId, alert.deviceId || '', nowMs),
          replyText: `Acknowledged alert ${alert.alertId}: ${alert.title}`,
        };
      }
      case 'CMD_APPROVE':
      case 'CMD_REJECT': {
        if (!this.commandCenter) {
          return { ok: false, httpStatus: 503, code: 'COMMAND_CENTER_UNAVAILABLE', toastText: 'Command center unavailable.', replyText: 'Command center service unavailable.' };
        }
        const nextStatus = verb === 'CMD_APPROVE' ? 'AUTHORIZED' : 'REJECTED';
        const res = this.commandCenter.transitionCommand(arg1, nextStatus, {
          ownerChatId: chatId,
          summary: verb === 'CMD_APPROVE' ? 'Authorized via Telegram inline menu' : 'Rejected via Telegram inline menu',
        }, nowMs);
        if (!res.ok) {
          return { ok: false, httpStatus: res.status, code: res.code, toastText: res.message.slice(0, 80), replyText: res.message };
        }
        return {
          ok: true,
          commandId: res.command.commandId,
          status: res.command.status,
          toastText: `Command ${res.command.status}`,
          replyMarkup: this.buildMainMenuMarkup(chatId, res.command.deviceId, nowMs),
          replyText: `Command ${res.command.commandType} (${res.command.commandId}) -> ${res.command.status}.`,
        };
      }
      case 'CMD_EXEC': {
        if (!this.commandCenter) {
          return { ok: false, httpStatus: 503, code: 'COMMAND_CENTER_UNAVAILABLE', toastText: 'Command center unavailable.', replyText: 'Command center service unavailable.' };
        }
        const enq = this.commandCenter.enqueueCommand({
          deviceId: arg2 || record.targetDeviceId,
          ownerChatId: chatId,
          commandType: arg1,
          source: 'TELEGRAM',
          autoAuthorize: false,
        }, nowMs);
        if (!enq.ok) {
          return { ok: false, httpStatus: enq.status, code: enq.code, toastText: enq.message.slice(0, 80), replyText: enq.message };
        }
        return {
          ok: true,
          commandId: enq.command.commandId,
          status: enq.command.status,
          toastText: `Queued ${enq.command.commandType}`,
          replyMarkup: {
            inline_keyboard: [[
              { text: 'Authorize', callback_data: this.issueCallbackNonce(chatId, `CMD_APPROVE:${enq.command.commandId}`, nowMs) },
              { text: 'Reject', callback_data: this.issueCallbackNonce(chatId, `CMD_REJECT:${enq.command.commandId}`, nowMs) },
            ]],
          },
          replyText: `Command ${enq.command.commandType} queued (${enq.command.commandId}). Status: ${enq.command.status}.`,
        };
      }
      default:
        return {
          ok: false,
          httpStatus: 400,
          code: 'CALLBACK_NOT_ALLOWED',
          toastText: 'Unsupported menu action.',
          replyText: 'Unsupported callback action.',
        };
    }
  }

  async sendAlertMessage(chatId, alert) {
    const conn = Object.values(this.store.state.telegramConnections).find((c) => !c.revoked && c.chatId === String(chatId));
    const token = this.resolveBotToken(conn);
    if (!token || !chatId || !alert) return false;
    const ackNonce = this.issueCallbackNonce(String(chatId), `ALERT_ACK:${alert.alertId}`, this.now(), alert.deviceId || '');
    const text = `[T.A.R.M.S. ${alert.severity}] ${alert.title}\n${alert.message}`;
    try {
      const res = await this.callTelegramApi(token, 'sendMessage', {
        chat_id: String(chatId),
        text,
        reply_markup: {
          inline_keyboard: [[{ text: 'Acknowledge Alert', callback_data: ackNonce }]],
        },
      });
      return Boolean(res.ok && res.json?.ok);
    } catch {
      return false;
    }
  }

  isChatAuthorized(chatId) {
    if (this.config.allowedChatIds.includes(chatId)) return true;
    return Object.values(this.store.state.telegramConnections).some((c) => !c.revoked && c.chatId === chatId);
  }

  getDevicesForOperator(chatId) {
    return Object.values(this.store.state.devices).filter((d) => {
      if (d.status !== 'ACTIVE') return false;
      if (d.pairedOperatorChatId && d.pairedOperatorChatId !== chatId) return false;
      if (!d.pairedOperatorChatId && !this.config.allowedChatIds.includes(chatId)) {
        const activeConn = this.findActiveConnectionForDevice(d.deviceId);
        return activeConn?.chatId === chatId;
      }
      return true;
    });
  }

  resolveTargetDevice(arg, chatId, ownedDevices, allowSessionIdLookup = false) {
    if (arg) {
      let dev = this.store.state.devices[arg];
      if (!dev && allowSessionIdLookup && this.store.state.sessions[arg]) {
        dev = this.store.state.devices[this.store.state.sessions[arg].deviceId];
      }
      if (!dev || dev.status !== 'ACTIVE') {
        return { httpStatus: 404, code: 'DEVICE_NOT_FOUND', error: 'Requested device is not registered or active.' };
      }
      if (dev.pairedOperatorChatId && dev.pairedOperatorChatId !== chatId) {
        return { httpStatus: 403, code: 'CROSS_DEVICE_FORBIDDEN', error: 'Access denied: device belongs to another operator.' };
      }
      if (!ownedDevices.some((d) => d.deviceId === dev.deviceId)) {
        return { httpStatus: 403, code: 'CROSS_DEVICE_FORBIDDEN', error: 'Access denied for this device.' };
      }
      return { device: dev };
    }
    if (ownedDevices.length === 0) {
      return { httpStatus: 404, code: 'DEVICE_NOT_FOUND', error: 'No active paired device found for your account.' };
    }
    if (ownedDevices.length > 1) {
      return {
        httpStatus: 400,
        code: 'AMBIGUOUS_DEVICE',
        error: `Multiple devices found. Specify deviceId: ${ownedDevices.map((d) => d.deviceId).join(', ')}`,
      };
    }
    return { device: ownedDevices[0] };
  }

  findActiveSessionForDevice(deviceId, nowMs) {
    return Object.values(this.store.state.sessions)
      .filter((s) => s.deviceId === deviceId && !s.revoked && s.expiresAtEpochMs > nowMs)
      .sort((a, b) => b.startedAtEpochMs - a.startedAtEpochMs)[0] || null;
  }

  findActiveConnectionForDevice(deviceId) {
    const dev = this.store.state.devices[deviceId];
    const conns = Object.values(this.store.state.telegramConnections).filter((c) => !c.revoked);
    if (dev?.pairedOperatorChatId) {
      return conns.find((c) => c.chatId === dev.pairedOperatorChatId) || null;
    }
    return conns[0] || null;
  }

  resolveBotToken(conn) {
    if (conn?.encryptedBotToken) {
      const decrypted = decryptSecretString(conn.encryptedBotToken, this.config.tokenSecret);
      if (decrypted) return decrypted;
    }
    return this.config.telegramBotToken || null;
  }

  async answerCallbackQuery(callbackQueryId, text = '', showAlert = false, chatId = null) {
    if (!callbackQueryId) return;
    const conns = Object.values(this.store.state.telegramConnections).filter((c) => !c.revoked);
    const conn = chatId ? (conns.find((c) => c.chatId === String(chatId)) || null) : (conns[0] || null);
    const token = this.resolveBotToken(conn);
    if (!token) return;
    try {
      await this.callTelegramApi(token, 'answerCallbackQuery', {
        callback_query_id: callbackQueryId,
        text: text ? String(text).slice(0, 180) : undefined,
        show_alert: Boolean(showAlert),
      });
    } catch {
    }
  }

  async tryReply(chatId, text, replyMarkup = null) {
    const conn = Object.values(this.store.state.telegramConnections).find((c) => !c.revoked && c.chatId === chatId);
    const token = this.resolveBotToken(conn);
    if (!token || !text) return;
    const payload = { chat_id: chatId, text };
    if (replyMarkup) {
      payload.reply_markup = replyMarkup;
    }
    try {
      await this.callTelegramApi(token, 'sendMessage', payload);
    } catch {
    }
  }
}

export class TelegramPoller {
  constructor({ gatewayService, botToken, intervalMs = 2_000, maxBackoffMs = 60_000 }) {
    this.gatewayService = gatewayService;
    this.botToken = botToken;
    this.intervalMs = intervalMs;
    this.offset = 0;
    this.running = false;
    this.timer = null;
    this.inFlight = false;
    this.consecutiveFailures = 0;
    this.totalRetries = 0;
    this.maxBackoffMs = Number(maxBackoffMs || 60_000);
    this.startedAtEpochMs = null;
    this.health = {
      state: 'OFFLINE',
      startedAtEpochMs: null,
      continuousRuntimeMs: 0,
      lastSuccessfulPollEpochMs: null,
      lastSuccessfulDeliveryEpochMs: null,
      consecutiveFailures: 0,
      totalRetries: 0,
      lastError: null,
    };
  }

  getHealth() {
    const runtimeMs = this.startedAtEpochMs != null
      ? Math.max(0, Date.now() - this.startedAtEpochMs)
      : 0;
    return {
      ...this.health,
      continuousRuntimeMs: runtimeMs,
    };
  }

  computeBackoffMs(attempt, jitterFn = Math.random) {
    const base = Math.max(250, Number(this.intervalMs || 2000));
    const max = Math.max(base, Number(this.maxBackoffMs || 60_000));
    const shift = Math.min(Math.max(0, attempt - 1), 10);
    const raw = Math.min(base * (2 ** shift), max);
    const jitter = ((Math.min(1, Math.max(0, jitterFn())) * 2) - 1) * 0.25;
    return Math.min(max, Math.max(base, Math.round(raw * (1 + jitter))));
  }

  start() {
    if (this.running || !this.botToken) return;
    this.running = true;
    this.startedAtEpochMs = Date.now();
    this.health.state = 'CONNECTING';
    this.health.startedAtEpochMs = this.startedAtEpochMs;
    this.scheduleNext(0);
  }

  stop() {
    this.running = false;
    this.startedAtEpochMs = null;
    this.health.state = 'OFFLINE';
    this.health.startedAtEpochMs = null;
    if (this.timer) {
      clearTimeout(this.timer);
      this.timer = null;
    }
  }

  async pollOnce() {
    if (this.inFlight) {
      return { ok: true, skippedOverlap: true };
    }
    this.inFlight = true;
    try {
      const res = await this.gatewayService.callTelegramApi(
        this.botToken,
        `getUpdates?offset=${this.offset}&timeout=15&allowed_updates=${encodeURIComponent(JSON.stringify(['message', 'callback_query']))}`,
      );
      if (!res.ok || !res.json?.ok || !Array.isArray(res.json.result)) {
        const status = Number(res.json?.error_code || res.status || 0);
        if (status === 401 || status === 403) {
          this.health = {
            ...this.health,
            state: 'OFFLINE',
            lastError: `Telegram auth rejected (HTTP ${status})`,
          };
          this.stop();
          return { ok: false, shouldStop: true, status };
        }
        const retryAfterSec = Number(res.json?.parameters?.retry_after || 0);
        const retryAfterMs = status === 429 && retryAfterSec > 0
          ? Math.min(retryAfterSec * 1000, 120_000)
          : null;
        this.consecutiveFailures += 1;
        this.totalRetries += 1;
        this.health = {
          ...this.health,
          state: 'RECONNECTING',
          consecutiveFailures: this.consecutiveFailures,
          totalRetries: this.totalRetries,
          lastError: status ? `Telegram polling error (HTTP ${status})` : 'Telegram polling transient error',
        };
        return { ok: false, status, retryAfterMs };
      }
      for (const update of res.json.result) {
        if (typeof update.update_id === 'number' && update.update_id >= this.offset) {
          this.offset = update.update_id + 1;
        }
        await this.gatewayService.handleTelegramUpdate(update);
      }
      const wasRecovering = this.consecutiveFailures > 0;
      this.consecutiveFailures = 0;
      this.health = {
        ...this.health,
        state: wasRecovering ? 'RECOVERING' : 'ONLINE',
        lastSuccessfulPollEpochMs: Date.now(),
        consecutiveFailures: 0,
        lastError: null,
      };
      if (wasRecovering) {
        this.health.state = 'ONLINE';
      }
      return { ok: true, count: res.json.result.length };
    } catch (err) {
      this.consecutiveFailures += 1;
      this.totalRetries += 1;
      this.health = {
        ...this.health,
        state: 'RECONNECTING',
        consecutiveFailures: this.consecutiveFailures,
        totalRetries: this.totalRetries,
        lastError: String(err?.message || 'Network interruption during polling').slice(0, 180),
      };
      return { ok: false, error: this.health.lastError };
    } finally {
      this.inFlight = false;
    }
  }

  scheduleNext(delayOverrideMs = null) {
    if (!this.running) return;
    const waitMs = delayOverrideMs !== null ? delayOverrideMs : this.intervalMs;
    this.timer = setTimeout(async () => {
      let nextDelay = this.intervalMs;
      try {
        const outcome = await this.pollOnce();
        if (outcome?.shouldStop) return;
        if (outcome && outcome.ok === false) {
          nextDelay = outcome.retryAfterMs || this.computeBackoffMs(this.consecutiveFailures);
        }
      } catch {
        nextDelay = this.computeBackoffMs(Math.max(1, this.consecutiveFailures));
      } finally {
        if (this.running) this.scheduleNext(nextDelay);
      }
    }, waitMs);
    this.timer.unref?.();
  }
}
