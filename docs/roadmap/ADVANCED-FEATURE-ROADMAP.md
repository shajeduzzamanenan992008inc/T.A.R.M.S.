# T.A.R.M.S. — Advanced Feature Roadmap

**Baseline audited:** `main` @ `dfda294` (local worktree also contains the uncommitted changes from this task)
**Audit date:** 2026-11-30
**Scope rule:** only repository-controlled work. External infrastructure (public HTTPS host, live BotFather token, TURN relay, physical Android hardware) stays an owner action.

## 1. Verified baseline

| Area | Evidence |
|---|---|
| Android client | 125 Kotlin files, 17 documented screens, Hilt + Compose + DataStore + WorkManager |
| Backend | Node.js 22.13+ (`node:http`, `node:sqlite`, `node:crypto`), 6,969 LOC across 12 modules |
| Database | Migrations `001`–`003`, 30+ tables (devices, sessions, commands, alerts, reports, WebRTC signaling, timeline) |
| Backend tests | `npm --prefix backend test` → **16 passing, 0 failing** |
| Android tests | 116 reported; **not re-run locally** — no `ANDROID_SDK_ROOT` on this machine |
| CI | `.github/workflows/android-ci.yml` (unit tests → debug APK → lint → release APK) + CodeQL |

## 2. What this task added (Phase 5 slice)

| Feature | Change | Status |
|---|---|---|
| C3 Lifecycle alerts | `DEVICE_PAIRED`, `SESSION_STARTED`, `SESSION_REVOKED`, `DIAGNOSTIC_COMPLETED` emitted through `AutomationEngine` with dedup keys, notification-preference gating and maintenance-window suppression | Implemented and verified (backend tests) |
| C3 Command failure alert | `COMMAND_FAILED` raised when a device acknowledges a failed command | Implemented and verified |
| C4 Command history | `GET /v1/commands` now supports `commandType`, `fromEpochMs`, `toEpochMs`, `limit` (1–200), pagination metadata, `expired` flag, an allowlisted secret-safe projection and opt-in raw `result` (`includeResult=true`) | Implemented and verified |

No Android source change was made in this slice: the Gradle/Android toolchain is unavailable on this machine, so any Kotlin edit would ship uncompiled. See `FEATURE-IMPLEMENTATION-MATRIX.md`.

## 3. Delivery order actually followed

1. Repository audit (files, migrations, routes, tests, CI).
2. Gap analysis against Parts B–H.
3. Backend implementation (alerts + command history) with new tests.
4. Full backend regression run (16/16).
5. Documentation and honest blocker report.

Steps 3–4 of the requested order (Android device intelligence, dashboard UI) were **not** executed; they are blocked by the missing Android SDK in this environment and are listed as verification-pending work.

## 4. Next increments (highest value first)

1. **Android command-history & alert-preference UI** — backend endpoints already exist (`/v1/commands`, `/v1/alerts`, `/v1/notification-preferences`).
2. **`SESSION_EXPIRED` and `PAIRING_REQUESTED` alerts** — expiry currently writes audit/timeline only.
3. **Alert retry backoff** — retries exist but run immediately; add bounded exponential delay and per-type rate limiting.
4. **Native WebRTC media path** — signaling, ICE and TURN REST credentials exist; the `org.webrtc` peer connection does not.
