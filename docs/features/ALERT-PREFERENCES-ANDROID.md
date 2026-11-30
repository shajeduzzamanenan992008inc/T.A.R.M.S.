# ALERT PREFERENCES — ANDROID (Phase 7)

**Status: implemented, not runtime verified** (no Android SDK / device on the build machine).

## Screen

- Route: `TarmsRoute.AlertPreferences`
- `AlertPreferencesScreen` (stateful) + `AlertPreferencesContent` (stateless)
- `AlertPreferencesViewModel` (Hilt)
- Entry point: Settings → Governance & Identity → **Alert Preferences**

## Alert types offered (and why)

Only types with a real backend event **and** backend preference gating are listed (`TarmsAlertTypes.entries`):

| Alert type | Emitted by | Preference honoured by backend |
|---|---|---|
| `DEVICE_OFFLINE` | automation tick, after grace window | yes |
| `DEVICE_RECOVERED` | telemetry/heartbeat recovery | yes — **fixed in this phase** for both recovery paths |
| `LOW_BATTERY` | telemetry evaluation, hysteresis | yes |
| `DEVICE_PAIRED` | successful pairing verification | yes (`emitLifecycleAlert`) |
| `SESSION_STARTED` | scoped session activation | yes |
| `SESSION_REVOKED` | owner revocation (security alert, never suppressed) | yes |
| `DIAGNOSTIC_COMPLETED` | owner-approved diagnostic upload | yes |
| `COMMAND_FAILED` | device acknowledgement with `FAILED` | yes |

Deliberately **not** listed:

- **`PAIRING_REQUESTED`** — no such event or alert exists anywhere in the backend. Pairing emits `DEVICE_PAIRED` only. This resolves the contradiction in the previous report: it was listed as "remaining"; it is not implemented and is not offered.
- **`SESSION_EXPIRED`** — expiry writes a timeline event (`SESSION_EXPIRED`) and audit entry, but raises no alert, so no preference row is shown.
- **`SECURITY_ALERT` / `SUSPICIOUS_ACTIVITY`** — always delivered; maintenance windows must not suppress them, so they are not user-disableable.

## API integration

| Call | Endpoint |
|---|---|
| Load | `GET /v1/notification-preferences` → `NotificationPreferencesResponseDto` |
| Save | `PUT /v1/notification-preferences` with `NotificationPrefUpdateRequestDto` |

The owner-wide row (`deviceId = "*"`, `alertType = <type>`) is used. Saving re-sends the fetched battery threshold and offline grace so an enable/disable toggle does not silently reset thresholds. Backend clamps `batteryThresholdPct` to 5–90 and `offlineGraceMs` to 30 s–24 h, and the pref key is deterministic, so repeated saves are idempotent.

## UI behaviour

- One `Switch` per alert type with a plain-language description, plus threshold/grace context on the relevant rows.
- Optimistic toggle; on failure the row reverts and shows the server error.
- Loading, saving (`SAVING` badge + per-row indicator), success and error/retry states.
- A footer states explicitly that pairing-requested and session-expired alerts are not offered.
- `DisposableEffect` clears preference data when leaving the screen.

## Backend fix delivered with this phase

`AutomationEngine` previously raised `DEVICE_RECOVERED` unconditionally in both recovery paths, so the UI would have offered a toggle the backend ignored. Both paths now check `getNotificationPref(..., 'DEVICE_RECOVERED')` and maintenance suppression.

Regression test: `DEVICE_RECOVERED alerts honour disabled notification preferences` in `backend/test/command_history_and_alerts.test.js` (muted owner → 0 alerts; second owner → exactly 1).

## Tests

`CommandHistoryAndAlertPreferencesRobolectricTest.kt`: enabled/disabled switch state, toggle callback values, absence of `PAIRING_REQUESTED`, loading and error/retry states.
`AdvancedViewModelsTest.kt`: preference list loads all implemented types, `setEnabled` persists through the repository and reflects in state, `clearSensitiveState()` empties the screen.

Written but **not executed** — Android SDK unavailable.
