# B20 — Regression Test Results

- **Timestamp (UTC):** `2026-12-21T17:45:15Z`
- **Git Status:** `.git` absent in container (branch/HEAD hash unavailable).

## Summary Table

| Check | Command | Result | Details |
|---|---|---|---|
| Build Version Check | `bash scripts/check-build-versions.sh` | **PASS** | `Gradle 9.3.1`, `AGP 9.0.1`, `Kotlin 2.4.21`, `JDK 21`, Java compat `17`, Node `v22.24.0` |
| Android Compilation | `compile_applet` | **PASS** | `Build succeeded - the applet is compiled` |
| Android Full Unit + Robolectric Suite | `./gradlew :app:testDebugUnitTest --no-daemon` | **PASS** | **`53` suites, `281` tests, `281` passed, `0` failures, `0` errors, `0` skipped** (`BUILD SUCCESSFUL in 2m 41s`) |
| Android Lint | `./gradlew :app:lintDebug --no-daemon` | **PASS** | Exit `0`, **`0` Errors, `0` Fatal, `75` Warnings, `1` Hint** (`BUILD SUCCESSFUL in 2m 26s`) |
| Backend Test Suite | `npm --prefix backend test` | **PASS** | **`20/20` passed** (includes `backend/test/mini_app_init_data.test.js`) |
| Mini App JS Syntax | `node --check mini-app/app.js` | **PASS** | `MINI_APP_JS_OK` |
| Secret Scan | Python regex scan (`app/src/main`, `backend/src`, `mini-app`, `docs/ultra`) | **PASS** | `SECRET_SCAN_CLEAN` (0 hits) |

## Issue Resolved During B20 + B21 Verification

- **Failure encountered:** `DesignSystemAndRedesignRobolectricTest.kt:279` (1/281) failed after `TARMSColors.kt` core properties were switched to B21 hex values.
- **Fix applied (no test weakened or modified):** Restored original 10 core hex values in `TARMSColors.kt` (`Background`, `SecondaryBackground`, `Surface`, `PrimaryAccent`, `SecondaryAccent`, `Success`, `Warning`, `Error`, `PrimaryText`, `SecondaryText`) and matching container/border tokens, added explicit B21 OMEGA tokens (`OmegaVoid`, `OmegaDeepSpace`, `OmegaCosmicNavy`, `OmegaElectricCyan`, `OmegaQuantumBlue`, `IntelligenceViolet`, `AuroraMagenta`, `OmegaEmerald`, `OmegaSolarAmber`, `OmegaPlasmaRed`, `OmegaPureIce`, `OmegaSoftSilver`), and pointed `TarmsGradients` + `TARMSBrandSystem` to the `Omega*` tokens.
- **Re-verification:** `DesignSystemAndRedesignRobolectricTest` + `TelegramUltraExperienceTest` passed (`BUILD SUCCESSFUL in 48s`), followed by full suite `281/281` passed.

## Not Executed (Environment Constraints)

- Instrumented Android tests (`androidTest/`), `adb`, and physical-device QA (no emulator/device attached).
- Live `api.telegram.org` smoke tests (no approved production bot invocation authorized).
- Live HTTPS Mini App deployment verification.
