import { redactSecrets } from './security.js';

const LEVELS = {
  error: 0,
  warn: 1,
  info: 2,
  debug: 3,
};

export function createLogger({ level = 'info', sink = null } = {}) {
  const normalized = String(level || 'info').toLowerCase();
  const threshold = LEVELS[normalized] ?? LEVELS.info;

  function emit(lvl, event, meta = {}) {
    if ((LEVELS[lvl] ?? LEVELS.info) > threshold) return;
    const sanitizedMeta = {};
    for (const [k, v] of Object.entries(meta || {})) {
      if (typeof v === 'string') {
        sanitizedMeta[k] = redactSecrets(v);
      } else {
        sanitizedMeta[k] = v;
      }
    }
    const record = {
      ts: new Date().toISOString(),
      level: lvl.toUpperCase(),
      service: 'tarms-backend',
      event: redactSecrets(String(event || '')),
      ...sanitizedMeta,
    };
    const line = JSON.stringify(record);
    if (sink) {
      sink(line);
    } else if (lvl === 'error') {
      console.error(line);
    } else {
      console.log(line);
    }
  }

  return {
    error: (event, meta) => emit('error', event, meta),
    warn: (event, meta) => emit('warn', event, meta),
    info: (event, meta) => emit('info', event, meta),
    debug: (event, meta) => emit('debug', event, meta),
  };
}
