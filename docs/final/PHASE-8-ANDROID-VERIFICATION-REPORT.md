# PHASE 8 — ANDROID VERIFICATION, AUTH EVENT BUS & SECURITY HARDENING

Status: **implementation complete, runtime verification externally blocked** (no Android SDK on the build machine).

## 1. Baseline

| Item | Value |
|---|---|
| Branch | `main` |
| Starting HEAD | `dfda2948279ed5b3597c46bd8d21d0b427aa23e8` |
| Worktree before Phase 8 | Phase 6/7 work present and uncommitted (32 entries) |
| Worktree after Phase 8 | 43 entries, all prior work preserved; nothing reset, cleaned or deleted |

## 2. Environment audit

| Requirement | Result |
|---|---|
| JDK | OpenJDK 17 available (`JAVA_HOME` unset, `java` on `PATH`) |
| Android SDK | **Absent** — `ANDROID_HOME`/`ANDROID_SDK_ROOT` empty, no `local.properties`, no `~/AppData/Local/Android/Sdk` |
| `sdkmanager` / `adb` | Not installed |
| Gradle wrapper | 9.3.1, distribution cached locally |
| AGP / Kotlin | 9.0.1 / 2.2.21 (compileSdk 36) |
| CI expectation | `EXPECTED_JAVA_MAJOR=21` (local JDK is 17) |

### Actual Gradle result

Command (real, executed):

```
./gradlew :app:testDebugUnitTest --console=plain --no-daemon
```

Result: **exit 1, BUILD FAILED in 4m 12s**

```
* What went wrong:
Could not determine the dependencies of task ':app:testDebugUnitTest'.
> SDK location not found. Define a valid SDK location with an ANDROID_HOME
  environment variable or by setting the sdk.dir path in your project's local
  properties file at 'D:\FTP\T.A.R.M.S\local.properties'.
```

Classification: **environment**, not source, dependency, test or lint. Therefore
`:app:lintDebug` and `:app:assembleDebug` were **not** run (they fail at the same
configuration step) and no Android test result is claimed.

Reproduction on a configured machine (SDK platform 36 + build-tools installed):

```bash
export ANDROID_HOME=/path/to/Android/Sdk        # or set sdk.dir in local.properties
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:testDebugUnitTest --console=plain
./gradlew :app:lintDebug --console=plain
./gradlew :app:assembleDebug --console=plain
```

## 3. Files created / modified

Created:

- `app/src/main/java/com/tarms/app/security/session/AuthSessionEventBus.kt` (bus + `AuthFailureClassifier`)
- `app/src/main/java/com/tarms/app/presentation/screens/auth/SessionInvalidatedScreen.kt`
- `app/src/test/java/com/tarms/app/security/AuthSessionEventBusTest.kt`
- `app/src/test/java/com/tarms/app/ui/SessionInvalidatedRobolectricTest.kt`
- `docs/security/AUTH-EVENT-BUS-SECURITY-DESIGN.md`
- `docs/features/SESSION-INVALIDATION-BEHAVIOR.md`
- `docs/final/PHASE-8-ANDROID-VERIFICATION-REPORT.md`

Modified (Phase 8 only):

- `DefaultPairingRepository.kt` — injected bus; invalidate on revocation/expiry; `markAuthenticated` on verify/session start
- `DefaultAdvancedManagementRepository.kt` — injected bus; classified invalidation in `executeAuthCall`
- `MainActivity.kt` — invalidation gate + graph restart at Pairing after re-auth
- `TarmsNavHost.kt` — optional `startDestination` parameter (default `Splash`, existing behaviour unchanged)
- `CommandHistoryViewModel.kt` — bus observer, job cancellation, `sessionInvalidated`, deferred filter reload
- `AlertPreferencesViewModel.kt` — bus observer, job cancellation, `sessionInvalidated`
- `AdvancedViewModelsTest.kt`, `AdvancedFeaturesRepositoryAndDiagnosticsTest.kt`, `Phase3PairingAndSessionRepositoryTest.kt`, `OwnerUninstallSecurityTest.kt` — constructor wiring + new invalidation assertions
- `docs/roadmap/FEATURE-IMPLEMENTATION-MATRIX.md` — row S1, J updated

## 4. Auth Event Bus architecture and flow

See `docs/security/AUTH-EVENT-BUS-SECURITY-DESIGN.md`. Summary:

```
repository detects proven failure
   → authSessionEventBus.invalidate(reason, source)   (first wins, duplicates ignored)
      → ViewModels: cancel in-flight job, empty state
      → MainActivity: SessionInvalidatedScreen replaces the NavHost
         → Re-authenticate: unpairDevice → markAuthenticated → graph restarts at Pairing
```

## 5. Security behaviour and test coverage

| Behaviour | Implementation | Test (written, not executed) |
|---|---|---|
| Explicit revocation | `applyRevocationLocked` → `invalidate("pairing_revocation")` | `AuthSessionEventBusTest.invalidation is published once…` |
| Unauthorized 401/403 | `AuthFailureClassifier` in `executeAuthCall` | `…classified as invalidation` |
| Expired session | `applyExpirationLocked` → `invalidate("session_expiry")` | classifier test (`SESSION_EXPIRED`, `TOKEN_EXPIRED_OR_REVOKED`) |
| Duplicate invalidation | lock + state short-circuit | dedupe test, VM `assertFalse(authBus.invalidate(...))` |
| State clearing | job cancel + empty state in both ViewModels | `AdvancedViewModelsTest` assertions |
| Network failure ≠ logout | status must be 401/403 **and** a session code | `network failures and device-scoped rejections…` |
| Navigation after invalidation | gate replaces graph; re-auth restarts at Pairing | `SessionInvalidatedRobolectricTest` (screen + callback only) |
| No stale data after re-auth | `markAuthenticated` + fresh load | `assertTrue(historyVm.uiState.value.commands.isNotEmpty())` |
| No sensitive logging | bus holds reason/source/timestamp only; reasons pass `redactSecrets` | code review |
| Backend auth unchanged | no backend edits this phase | backend suite 17/17 |

## 6. Phase 8.3 hardening review (source-level)

- Pagination uses `offset = commands.size` with server `hasMore`; merge uses `distinctBy { commandId }` → no duplicate rows.
- Filter changes during an in-flight load set `reloadPending` instead of polling; reload runs after the page settles → a page is never appended under stale filters.
- `fetchCommandHistory` never requests raw result bodies; only type/status/summary/timestamp are mapped.
- Alert preference toggle is optimistic and reverts the single row on failure; backend remains the source of truth.
- `DEVICE_RECOVERED` remains backend-gated on the owner-wide preference (Phase 7 test still passes).
- Both screens clear immediately on invalidation.
- No new alert types; `SESSION_EXPIRED` is still timeline-only and is **not** surfaced as an alert.

## 7. Phase 8.4 UI / accessibility review (source-level only)

- Layouts are scrollable (`verticalScroll`), cards are `fillMaxWidth` inside a max-width host; FlowRow chips wrap → 1.3× font scaling and landscape reflow are handled by construction, **not visually verified**.
- Loading / empty / error / retry / success states all exist on both screens.
- Primary actions use `TARMSButton`, which applies Material minimum touch targets; switches are Material 3 defaults.
- Security text is short and redacted; the gate shows no device identifiers, command summaries or tokens.
- Dark/light contrast comes from the theme tokens (no hardcoded colours in the new screen).
- Back-stack: screens pop normally; the gate removes the whole graph, so back cannot reveal an authenticated screen.
- IME: no text input on the new screens, so no overlap path; not device-verified.

## 8. Evidence classification

**Implemented and locally verified**

- Backend suite: `cd backend && npm test` → `tests 17, pass 17, fail 0` (exit 0).
- Backend static check: `cd backend && npm run check` → exit 0.
- Gradle invocation itself (real failure captured, classified as environment).

**Implemented but not runtime verified**

- Entire Android side of Phase 8: bus, repository wiring, gate navigation, ViewModel clearing, Robolectric and JVM tests. Written and constructor-consistent; **never compiled or executed here**.

**Partially implemented**

- Invalidation discovery while backgrounded (next request only); no persisted invalidation marker; no push-driven logout.

**Externally blocked**

- `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, emulator/device QA, 1.3× font and landscape visual checks.

**Not implemented (intentionally)**

- `SESSION_EXPIRED` alert type; any backend auth weakening; refresh-token retry on 401/403.

## 9. Remaining blockers

1. Android SDK (platform 36, build-tools, platform-tools) missing → no Android compile/test/lint.
2. JDK 21 required by CI vs JDK 17 locally.
3. No emulator or device for UI/accessibility verification.

## 10. Assessment

Phase 8's design and code are complete and internally consistent, and the backend is green (17/17). Android verification is **not** complete: the only real Gradle run failed at `SDK location not found`. Nothing here should be reported as compiled, tested, linted or device-verified until the commands in §2 run on a machine with an Android SDK.
