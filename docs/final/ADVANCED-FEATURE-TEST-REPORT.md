# ADVANCED FEATURE TEST REPORT

**Date:** 2026-11-30
**Baseline:** `main` @ `dfda294`
**Environment:** Windows 11, Node.js v26.13.0, npm 11.20.0, JDK 17, **no Android SDK**

## Commands executed and results

| # | Command | Result |
|---|---|---|
| 1 | `npm --prefix backend run check` | **Pass** — 12 modules parse |
| 2 | `node --test backend/test/command_history_and_alerts.test.js` | **Pass** — 2/2 |
| 3 | `npm --prefix backend test` | **Pass** — 16/16, 0 failing |
| 4 | `bash scripts/check-build-versions.sh` | **Pass** — wrapper 9.3.1 = CI, AGP 9.0.1, JDK 21 expected |
| 5 | `./gradlew :app:testDebugUnitTest` | **Not run** — `ANDROID_SDK_ROOT` unset |
| 6 | `./gradlew :app:assembleDebug` / `:app:lintDebug` | **Not run** — same blocker |

## New coverage added in this task

**`backend/test/command_history_and_alerts.test.js`**

1. *Command history* — three commands of two types; asserts default projection omits `result`, type filter is case-insensitive, status filter + `limit` pagination returns `total`/`returned`, ordering is newest-first, `fromEpochMs` in the future yields zero, `includeResult=true` adds `result`, and a second operator sees **0** of the first operator's commands.
2. *Lifecycle alerts* — pairing produces exactly one `DEVICE_PAIRED`; session start produces one `SESSION_STARTED` with INFO severity; a replayed session creation returns 409 without a duplicate alert; revocation produces one `SESSION_REVOKED` with `SECURITY_ALERT` severity and the redacted reason; a device whose `SESSION_STARTED` preference is disabled produces no alert; a `FAILED` command acknowledgement produces one `COMMAND_FAILED` with the error code.

## Regression handled

`advanced_features.test.js` asserted "no alerts at all" before any telemetry. Pairing/session lifecycle alerts now legitimately exist, so the assertion was narrowed to "no `LOW_BATTERY` or `DEVICE_OFFLINE` alert" — the original intent (charging at 12% must not alert) is preserved, not weakened.

## Not verified

- Android compilation, unit tests, lint, APK builds (no SDK, no emulator).
- Live Telegram delivery, TURN relay, public HTTPS deployment.
- Physical-device consent, biometric and MediaProjection dialogs.
