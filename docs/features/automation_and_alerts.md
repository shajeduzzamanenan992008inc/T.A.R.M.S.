# Automation Engine, Alerts & Background Scheduling (`E1–E4`)

## E1: Scheduled Reports (Backend Engine + Android WorkManager)
- **Backend (`AutomationEngine`)**: Evaluates daily/weekly report cadences in `backend/src/automationEngine.js` on a 30-second interval timer (`.unref()` so tests and shutdown terminate cleanly) and generates signed canonical JSON diagnostic reports (`diagnostic_reports`).
- **Android (`WorkManager`)**: `ScheduledTelemetryReportWorker` + `TarmsWorkScheduler` enqueue a non-exact `PeriodicWorkRequest` (`15 minutes`, `NetworkType.CONNECTED`, battery not low) respecting Android background battery policies and owner opt-in flags (`consent.isAccepted`, `consent.allowDiagnosticsSharing`, and `settings.periodicTelemetryReportEnabled`).

## E2: Low-Battery Hysteresis Alerts
- `AutomationEngine.evaluateTelemetrySample(...)` checks incoming telemetry samples against per-device/owner battery thresholds (`lowBatteryThresholdPct`, default 20%).
- **Hysteresis & Charging Suppression**: Charging devices do not trigger low-battery alerts; once alerted, re-alerting is suppressed until battery recovers above `threshold + 10%` and drops back down, avoiding alert spam.

## E3: Offline Grace & Recovery Notifications
- `AutomationEngine.runTick()` checks device `last_seen_epoch_ms` against `offlineGraceMs` (default 180s). Once exceeded, an `OFFLINE` alert is created and dispatched to Telegram (unless suppressed by an active maintenance window).
- When the device reconnects (`heartbeat` / telemetry upload), `AutomationEngine` automatically transitions the alert and notifies recovery.

## E4: Server-Side Session Expiration Sweeper
- `AutomationEngine` continuously marks expired `sessions` and `remote_commands` (`status = 'EXPIRED'`) on every background tick, ensuring expired sessions cannot remain logically active even if a client disconnects silently.
