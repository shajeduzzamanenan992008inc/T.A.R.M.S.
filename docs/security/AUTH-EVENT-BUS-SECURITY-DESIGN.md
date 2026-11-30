# AUTH EVENT BUS — SECURITY DESIGN (Phase 8)

## 1. Purpose

One process-wide authority that answers two questions:

1. *Has the current pairing/session been proven invalid?* (state)
2. *Who needs to know right now?* (events)

It exists so sensitive, server-derived UI state (command history, alert preferences, session panels) cannot outlive the authorization that produced it.

## 2. Component

`com.tarms.app.security.session.AuthSessionEventBus` — Hilt `@Singleton`, injected into repositories, ViewModels and `MainActivity`.

```kotlin
sealed interface State {
    data object Active : State
    data class Invalidated(reason: String, source: String, epochMs: Long) : State
}
```

- `state: StateFlow<State>` — consumed by the activity (gate) and ViewModels.
- `events: SharedFlow<InvalidationEvent>` — buffered (capacity 1, `DROP_OLDEST`); no replay, so a new observer reacts to *state*, not to history.
- `invalidate(reason, source, epochMs): Boolean` — returns `true` only for the winning transition.
- `markAuthenticated(source)` — clears an invalidation after a backend-authorised pairing/session. It never restores credentials itself.
- `isInvalidated()` — cheap guard for callers.

### What the bus never holds

No device token, session token, refresh token, bot token, command payload, command result or diagnostic snapshot. Only a short human-readable reason, a source tag and a timestamp.

## 3. Event flow

```
Backend response  ──►  Repository                 ──►  AuthSessionEventBus  ──►  consumers
                              │                            │
 401/403 + session/token code │  invalidate(reason, src)    ├─ ViewModels: cancel job, wipe state
 explicit revoke/expiry       │                            ├─ MainActivity: show SessionInvalidatedScreen
 pairing/session success      │  markAuthenticated(src)    └─ NavHost: recreated after re-auth
```

Sources currently wired:

| Source tag | Origin |
|---|---|
| `advanced_api` | `DefaultAdvancedManagementRepository.executeAuthCall` on a classified failure |
| `pairing_revocation` | `DefaultPairingRepository.applyRevocationLocked` |
| `session_expiry` | `DefaultPairingRepository.applyExpirationLocked` |
| `pairing_verify` / `session_start` | successful `markAuthenticated` transitions |

## 4. Classification (the security-critical part)

`AuthFailureClassifier.isSessionInvalidating(httpCode, errorCode)` returns `true` **only** when:

- the HTTP status is **401 or 403**, *and*
- the error code is a session/token code: `AUTH_MISSING`, `INVALID_TOKEN`, `UNAUTHORIZED`, `TOKEN_EXPIRED_OR_REVOKED`, `TOKEN_REVOKED_OR_UNAUTHORIZED`, `SESSION_INVALID`, `SESSION_EXPIRED`, `SESSION_REVOKED_OR_EXPIRED`, `SESSION_STALE_OR_REVOKED`.

Explicitly excluded so ordinary failures never sign the owner out:

| Input | Result | Reason |
|---|---|---|
| HTTP 0 / IOException | not invalidating | transport failure is not proof of revocation |
| 5xx (`502/503/504`) | not invalidating | server outage |
| 401 + `DEVICE_IDENTITY_MISMATCH` | not invalidating | rejected request, not a revoked session |
| 403 + `CROSS_DEVICE_FORBIDDEN` | not invalidating | authorization policy denial for one target |
| 403 + `POLICY_DENIED`, `OWNER_APPROVAL_REQUIRED`, `COMMAND_NOT_ALLOWLISTED` | not invalidating | command-level refusals |
| 2xx | not invalidating | success |

## 5. Deduplication

Concurrent requests commonly fail together (e.g. history + alerts on the same revoked token). `invalidate()` holds a lock and short-circuits when the state is already `Invalidated`:

- one logout, one gate, one set of cleared screens;
- the first proven reason is preserved (a later, less specific message cannot overwrite it);
- `events.tryEmit` fires only for the winning transition.

## 6. Data handling on invalidation

- ViewModels cancel their in-flight job (`inFlightJob?.cancel()`), reset pagination and replace their state with an empty, `sessionInvalidated = true` state.
- `MainActivity` renders `SessionInvalidatedScreen` **instead of** the navigation graph, so no previous screen remains composed.
- The gate shows only the sanitized reason plus static explanation text.
- Re-authentication calls `RevokeSessionUseCase.unpairDevice(...)` (drops the rejected authorization), marks the bus active and restarts the graph at the Pairing destination. Theme, endpoints and unrelated device information are untouched.

## 7. Non-goals / residual risk

- The bus is in-memory only; it is not persisted, so a process restart cannot resurrect an invalidation. The next authenticated request re-detects the failure.
- There is no refresh-token retry loop: the repositories never retry 401/403 (`BackendCallHelper` retries only I/O, 502/503/504), so a revoked session cannot spin.
- Detecting revocation while the app is backgrounded relies on the next request; no push channel exists.
