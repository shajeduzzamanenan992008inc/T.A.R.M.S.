# SESSION INVALIDATION BEHAVIOR

## When a session is considered invalid

| Trigger | Detection point | Invalidation source |
|---|---|---|
| Owner revokes the pairing/session | `DefaultPairingRepository.applyRevocationLocked` | `pairing_revocation` |
| Session expires on the authoritative clock | `DefaultPairingRepository.applyExpirationLocked` | `session_expiry` |
| Backend answers 401/403 with a session/token code | `DefaultAdvancedManagementRepository.executeAuthCall` | `advanced_api` |
| Backend reports `revoked: true` while refreshing authorization | existing revoke path → `applyRevocationLocked` | `pairing_revocation` |

Not a trigger: I/O failure, TLS error, HTTP 5xx, device-identity mismatch, command policy denial, approval required.

## What happens immediately

1. `AuthSessionEventBus` transitions from `Active` to `Invalidated(reason, source, epochMs)` — once.
2. Every `CommandHistoryViewModel` / `AlertPreferencesViewModel` collecting the bus:
   - cancels its in-flight job,
   - resets pagination and reload bookkeeping,
   - replaces its state with an empty state flagged `sessionInvalidated = true`.
3. `MainActivity` swaps the navigation graph for `SessionInvalidatedScreen`, so no authenticated screen is composed and no back-stack entry can reveal stale rows.
4. The gate displays only the sanitized reason (backend messages pass through `SecurityValidator.redactSecrets`; repository reasons are redacted before publication).

## What is preserved

- App theme, backend endpoint URL, Telegram connection state, consent record, unrelated device data.
- The device identity key itself (Keystore) — re-pairing reuses it.

## Re-authentication

Tapping **Re-authenticate**:

1. Calls `RevokeSessionUseCase.unpairDevice(...)` to drop the rejected device/session authorization (best effort; local state is cleared regardless),
2. `authSessionEventBus.markAuthenticated(...)`,
3. restarts the navigation graph at `TarmsRoute.Pairing`.

No screen from the invalidated session survives, so nothing stale can be shown after re-authentication; screens reload from the backend with fresh credentials.

## Duplicate and concurrent failures

Multiple failing requests on the same token are expected. The first `invalidate()` wins; later calls return `false` and change nothing. The gate appears once and the reason is not overwritten by a weaker message.

## Verification status

- **Locally verified (unit tests, not executed here):** `AuthSessionEventBusTest` (dedupe, classifier matrix incl. network/5xx exclusions, re-auth reset), `AdvancedViewModelsTest` (both ViewModels clear on invalidation, duplicate ignored, refresh repopulates after re-auth), `SessionInvalidatedRobolectricTest` (gate renders, re-auth callback, no sensitive row text).
- **Not verified:** device/emulator navigation and process-death behaviour — no Android SDK on the build machine.

## Known limitation

Invalidation is discovered by the next authenticated request. There is no push channel that ends a session while the app is idle, and no persisted invalidation marker across process restarts.
