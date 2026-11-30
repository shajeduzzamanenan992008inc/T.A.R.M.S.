# AUTOMATION ENGINE (E1–E4)

`AutomationEngine.runTick(nowMs)` is idempotent for a given timestamp and is exposed as `POST /v1/automation/tick` (operator-authenticated) plus a CLI/console path.

## E1 — Scheduled reports

- `scheduled_reports` rows: owner, device (`*` = all owned), cadence `DAILY|WEEKLY`, `reportHourUtc`, `nextRunEpochMs`, `lastRunEpochMs`, `enabled`.
- Each run creates a `report_runs` row with the signed canonical JSON payload and refreshes `nextRunEpochMs` by exactly 24 h / 7 d.
- Delivery uses the existing Telegram gateway; a gateway failure is recorded on the alert/run rather than silently dropped.
- Device-side supplementary schedule uses `ScheduledTelemetryReportWorker` (WorkManager, inexact by design — Android may defer background work).

## E2 — Battery alerts

Threshold from policy → per-device preference → default (20%). Raises only when not charging, suppresses duplicates by `low_battery:<device>` dedup key, and resolves the open alert when charging or when battery recovers above `threshold + hysteresisPct`. Handles the threshold-flap case that a plain threshold would amplify.

## E3 — Offline alerts

Uses last heartbeat/telemetry timestamp, not a live socket. `offlineGraceMs` (default 180 s, clamped 30 s–24 h) must elapse before `DEVICE_OFFLINE`; recovery raises `DEVICE_RECOVERED` once and resolves the offline alert. Revoked devices are excluded. The doc does not claim real-time detection while Android defers background work.

## E4 — Session expiration

- Expiry sweeper marks sessions `EXPIRED` past `expiresAtEpochMs`.
- Every protected endpoint re-validates `revoked`/expiry before acting.
- Expired sessions cannot refresh; revoked sessions cannot be resurrected.
- Tests cover refresh/expire/revoke ordering, including the "refresh after revocation" race.

## Known gaps

- `SESSION_EXPIRED` Telegram alert is not emitted (audit + timeline only).
- Alert retries re-fire immediately (max 3); exponential backoff is pending.
