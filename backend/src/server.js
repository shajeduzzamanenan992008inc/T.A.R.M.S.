import { createTarmsBackendApp } from './app.js';
import { loadConfig } from './config.js';
import { TelegramPoller } from './telegramGateway.js';

const config = loadConfig();
const { server, gateway, logger, close } = createTarmsBackendApp({ config });

let poller = null;
if (config.telegramPollingEnabled && config.telegramBotToken) {
  poller = new TelegramPoller({
    gatewayService: gateway,
    botToken: config.telegramBotToken,
  });
  poller.start();
}

server.listen(config.port, config.host, () => {
  logger.info('server_started', {
    host: config.host,
    port: config.port,
    dbFile: config.dbFile === ':memory:' ? ':memory:' : 'configured',
    telegramPollingEnabled: Boolean(poller),
    hasExplicitTokenSecret: config.hasExplicitTokenSecret,
    webhookSecretConfigured: Boolean(config.telegramWebhookSecret),
  });
});

function shutdown(signal) {
  logger.info('server_shutdown', { signal });
  poller?.stop();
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
