import { createTarmsBackendApp } from './app.js';
import { assertValidConfig, loadConfig } from './config.js';
import { createLogger } from './logger.js';
import { TelegramPoller } from './telegramGateway.js';

const config = loadConfig();
const bootLogger = createLogger({ level: config.logLevel });

let validation;
try {
  validation = assertValidConfig(config);
} catch (err) {
  bootLogger.error('startup_config_invalid', {
    code: err.code || 'INVALID_CONFIGURATION',
    errors: err.validationErrors || [err.message],
  });
  process.exit(1);
}

for (const warning of validation.warnings) {
  bootLogger.warn('startup_config_warning', { message: warning });
}

const { server, gateway, automationEngine, logger, close } = createTarmsBackendApp({ config, logger: bootLogger });

let poller = null;
if (config.telegramPollingEnabled && config.telegramBotToken) {
  poller = new TelegramPoller({
    gatewayService: gateway,
    botToken: config.telegramBotToken,
  });
  poller.start();
}

const automationTimer = setInterval(() => {
  automationEngine.runTick().catch((err) => {
    logger.warn('automation_tick_error', { error: err?.message || 'unknown' });
  });
}, 30_000);
automationTimer.unref?.();

server.listen(config.port, config.host, () => {
  logger.info('server_started', {
    nodeEnv: config.nodeEnv,
    host: config.host,
    port: config.port,
    dbFile: config.dbFile === ':memory:' ? ':memory:' : 'configured',
    telegramPollingEnabled: Boolean(poller),
    hasExplicitTokenSecret: config.hasExplicitTokenSecret,
    adminSecretConfigured: Boolean(config.adminApiSecret),
    webhookSecretConfigured: Boolean(config.telegramWebhookSecret),
    turnConfigured: Boolean(config.turnUrls.length > 0 && config.turnSharedSecret),
  });
});

function shutdown(signal) {
  logger.info('server_shutdown', { signal });
  poller?.stop();
  clearInterval(automationTimer);
  const forceTimer = setTimeout(() => {
    server.closeAllConnections?.();
    close();
    process.exit(0);
  }, 5_000);
  forceTimer.unref?.();
  server.close(() => {
    clearTimeout(forceTimer);
    close();
    process.exit(0);
  });
}

process.on('SIGINT', () => shutdown('SIGINT'));
process.on('SIGTERM', () => shutdown('SIGTERM'));
