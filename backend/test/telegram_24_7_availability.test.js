import assert from 'node:assert/strict';
import test from 'node:test';
import { TelegramPoller } from '../src/telegramGateway.js';

function createMockGateway(apiHandler, updateHandler = async () => {}) {
  const calls = [];
  const handledUpdates = [];
  return {
    calls,
    handledUpdates,
    async callTelegramApi(token, path, body) {
      calls.push({ path, body, at: Date.now() });
      return apiHandler(path, body, calls.length);
    },
    async handleTelegramUpdate(update) {
      handledUpdates.push(update);
      return updateHandler(update);
    },
  };
}

test('24/7 TelegramPoller: extended multi-cycle polling tracks continuous runtime and offset without daily cutoff', async () => {
  let nextUpdateId = 1;
  const gateway = createMockGateway(async (path) => {
    if (path.startsWith('getUpdates?')) {
      const id = nextUpdateId++;
      return {
        ok: true,
        status: 200,
        json: {
          ok: true,
          result: [{ update_id: id, message: { message_id: id, chat: { id: 1001, type: 'private' }, text: 'battery' } }],
        },
      };
    }
    return { ok: true, status: 200, json: { ok: true, result: true } };
  });

  const poller = new TelegramPoller({
    gatewayService: gateway,
    botToken: '123456:TESTTOKEN_24_7_SIMULATION_ONLY_0001',
    intervalMs: 1000,
    maxBackoffMs: 60_000,
  });

  try {
    // Simulate continuous operation over 120 poll cycles with zero artificial cutoff.
    poller.startedAtEpochMs = Date.now() - (72 * 3_600_000); // Simulated 72-hour continuous uptime
    poller.running = true;

    for (let i = 0; i < 120; i += 1) {
      const outcome = await poller.pollOnce();
      assert.equal(outcome.ok, true);
      assert.equal(outcome.count, 1);
    }

    assert.equal(poller.offset, 121);
    assert.equal(gateway.handledUpdates.length, 120);
    const health = poller.getHealth();
    assert.equal(health.state, 'ONLINE');
    assert.equal(health.consecutiveFailures, 0);
    assert.ok(health.continuousRuntimeMs >= 72 * 3_600_000 - 1000);
    assert.ok(typeof health.lastSuccessfulPollEpochMs === 'number');
  } finally {
    poller.stop();
  }
});

test('24/7 TelegramPoller: handles HTTP 200 JSON error_code 429 and retry_after clamping', async () => {
  const gateway = createMockGateway(async () => ({
    ok: true,
    status: 200,
    json: {
      ok: false,
      error_code: 429,
      description: 'Too Many Requests: retry after 999',
      parameters: { retry_after: 999 },
    },
  }));

  const poller = new TelegramPoller({
    gatewayService: gateway,
    botToken: '123456:TESTTOKEN_24_7_SIMULATION_ONLY_0002',
    intervalMs: 1000,
  });

  const outcome = await poller.pollOnce();
  assert.equal(outcome.ok, false);
  assert.equal(outcome.status, 429);
  assert.equal(outcome.retryAfterMs, 120_000);
  const health = poller.getHealth();
  assert.equal(health.state, 'RECONNECTING');
  assert.equal(health.consecutiveFailures, 1);
  assert.equal(health.totalRetries, 1);
  assert.match(health.lastError, /429/);
});

test('24/7 TelegramPoller: transient 5xx and network errors trigger bounded backoff with jitter and recover cleanly', async () => {
  let step = 0;
  const gateway = createMockGateway(async () => {
    step += 1;
    if (step === 1) return { ok: false, status: 502, json: { ok: false, error_code: 502, description: 'Bad Gateway' } };
    if (step === 2) throw new Error('ECONNRESET: simulated network drop');
    if (step === 3) return { ok: false, status: 503, json: { ok: false, error_code: 503, description: 'Service Unavailable' } };
    return { ok: true, status: 200, json: { ok: true, result: [] } };
  });

  const poller = new TelegramPoller({
    gatewayService: gateway,
    botToken: '123456:TESTTOKEN_24_7_SIMULATION_ONLY_0003',
    intervalMs: 2_000,
    maxBackoffMs: 60_000,
  });

  // Backoff bounds & overflow safety across high attempt numbers
  const b1Low = poller.computeBackoffMs(1, () => 0);
  const b1High = poller.computeBackoffMs(1, () => 1);
  const bExtreme = poller.computeBackoffMs(10_000, () => 1);
  assert.ok(b1Low >= 2_000 && b1Low <= 60_000);
  assert.ok(b1High >= 2_000 && b1High <= 60_000);
  assert.equal(bExtreme, 60_000);

  // Failure -> Reconnecting -> Recovery -> Online
  const r1 = await poller.pollOnce();
  assert.equal(r1.ok, false);
  assert.equal(poller.getHealth().state, 'RECONNECTING');

  const r2 = await poller.pollOnce();
  assert.equal(r2.ok, false);
  assert.match(poller.getHealth().lastError, /ECONNRESET/);
  assert.equal(poller.getHealth().consecutiveFailures, 2);

  const r3 = await poller.pollOnce();
  assert.equal(r3.ok, false);
  assert.equal(poller.getHealth().consecutiveFailures, 3);
  assert.equal(poller.getHealth().totalRetries, 3);

  const r4 = await poller.pollOnce();
  assert.equal(r4.ok, true);
  assert.equal(poller.getHealth().state, 'ONLINE');
  assert.equal(poller.getHealth().consecutiveFailures, 0);
  assert.equal(poller.getHealth().totalRetries, 3);
  assert.equal(poller.getHealth().lastError, null);
});

test('24/7 TelegramPoller: stops fail-closed on JSON error_code 401/403 inside HTTP 200', async () => {
  for (const code of [401, 403]) {
    const gateway = createMockGateway(async () => ({
      ok: true,
      status: 200,
      json: { ok: false, error_code: code, description: 'Unauthorized/Forbidden' },
    }));
    const poller = new TelegramPoller({
      gatewayService: gateway,
      botToken: `123456:TESTTOKEN_AUTH_${code}_0000000000000`,
      intervalMs: 1_000,
    });
    poller.running = true;
    poller.startedAtEpochMs = Date.now();

    const outcome = await poller.pollOnce();
    assert.equal(outcome.ok, false);
    assert.equal(outcome.shouldStop, true);
    assert.equal(outcome.status, code);
    assert.equal(poller.running, false);
    assert.equal(poller.getHealth().state, 'OFFLINE');
    assert.equal(poller.getHealth().continuousRuntimeMs, 0);
    assert.doesNotMatch(poller.getHealth().lastError || '', /TESTTOKEN_AUTH_/);
  }
});

test('24/7 TelegramPoller: prevents overlapping polls and shuts down gracefully', async () => {
  let releasePoll;
  const gateway = createMockGateway(() => new Promise((resolve) => {
    releasePoll = () => resolve({ ok: true, status: 200, json: { ok: true, result: [] } });
  }));

  const poller = new TelegramPoller({
    gatewayService: gateway,
    botToken: '123456:TESTTOKEN_24_7_SIMULATION_ONLY_0004',
    intervalMs: 5_000,
  });

  poller.running = true;
  poller.startedAtEpochMs = Date.now();

  const firstPromise = poller.pollOnce();
  const overlapping = await poller.pollOnce();
  assert.equal(overlapping.ok, true);
  assert.equal(overlapping.skippedOverlap, true);

  releasePoll();
  const first = await firstPromise;
  assert.equal(first.ok, true);

  poller.stop();
  assert.equal(poller.running, false);
  assert.equal(poller.timer, null);
  assert.equal(poller.getHealth().state, 'OFFLINE');
  assert.equal(poller.getHealth().continuousRuntimeMs, 0);
});
