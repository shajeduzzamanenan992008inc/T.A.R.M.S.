# T.A.R.M.S. — Final Zero-Regression Certification

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-22

## 1. Test Execution Summary (`AUTOMATED-TEST-VERIFIED`)

| Suite / Tool | Passed | Failed | Errors | Skipped | Warnings / Notes |
|---|---:|---:|---:|---:|---|
| Android Full Unit & Robolectric (`:app:testDebugUnitTest`, 64 suites) | **357** | 0 | 0 | 0 | Fixed 1 scroll-dependent assertion in `KeyboardImeLayoutRobolectricTest.kt:151`; re-ran full suite clean |
| ↳ Telegram + Asset Integrity Subset (11 suites) | **78** | 0 | 0 | 0 | Exact match to historical baseline |
| Backend Syntax & Integration (`npm run check && npm test`) | **20** | 0 | 0 | 0 | `duration_ms: 2498`; Node `ExperimentalWarning: SQLite` |
| Mini App Verifier (`node mini-app/verify.mjs`) | **PASS** | 0 | 0 | 0 | `assets=2, originals_sha256=VERIFIED` |
| Android Lint (`:app:lintDebug`) | **PASS** | 0 | 0 | 0 | **0 errors, 0 fatals, 45 warnings, 0 hints** |
| Android Build (`compile_applet`) | **PASS** | 0 | 0 | 0 | Build succeeded |
| Build Version Alignment (`scripts/check-build-versions.sh`) | **PASS** | 0 | 0 | 0 | Gradle 9.3.1, AGP 9.0.1, Kotlin 2.4.21, JDK 21 |
| Release Config Check (`:app:verifyReleaseSigningConfig`) | **PASS** | 0 | 0 | 0 | `RELEASE_SIGNING_STATUS=UNSIGNED` (expected) |
| Secret Scan (`grep`) | **PASS** | 0 | 0 | 0 | `SECRET_SCAN_CLEAN` |
| Workflow Hygiene Check (5 YAML files) | **PASS** | 0 | 0 | 0 | 0 tabs, 0 `nexora`, 0 `ubuntu-26.04` |

## 2. Telegram & Original Asset Subset (11 Suites — 78/78)

- `OriginalAssetAndBrandingIntegrityTest`: **5/5**
- `TelegramBrandingIntegrationTest`: **12/12**
- `TelegramCommandPollerTest`: **8/8**
- `TelegramSecurityHardeningTest`: **4/4**
- `TelegramUltraExperienceTest`: **7/7**
- `TelegramVoiceCommandReceiverTest`: **6/6**
- `TelegramConnectionRepositoryTest`: **11/11**
- `TelegramGatewayContractTest`: **3/3**
- `TelegramVerificationServiceTest`: **9/9**
- `TelegramValidationAndVaultTest`: **5/5**
- `TelegramConnectionRobolectricTest`: **8/8**

## 3. Lint Breakdown (`app/build/reports/lint-results-debug.xml`)

- **Errors / Fatals:** `0`
- **Warnings (`45`):** `GradleDependency` (14), `NewerVersionAvailable` (14), `ModifierParameter` (11), `AndroidGradlePluginVersion` (2), `OldTargetApi` (1), `Recycle` (1), `ObsoleteSdkInt` (1), `UnusedResources` (1)
- **Hints:** `0`

## 4. Original Asset SHA-256 (Verified Before & After Audit)

| File | SHA-256 | Match |
|---|---|---|
| `assets/logo.png` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Canonical master |
| `mini-app/assets/logo.png` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Identical |
| `app/src/main/res/drawable-nodpi/tarms_original_logo.png` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Identical |
| `assets/tarms-welcome.png` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Canonical master |
| `mini-app/assets/tarms-welcome.png` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Identical |
| `app/src/main/res/drawable-nodpi/tarms_original_welcome.png` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Identical |
| `app/src/main/res/raw/tarms_telegram_welcome_original.png` | `7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3` | Identical |
| `app/src/main/res/raw/tarms_bot_avatar.jpg` | `fe73c5946b3e4ccda55ab293cd112a600761fbc78731f83a93120c4b5087df33` | Separate JPEG derivative (Bot API 9.4) |
| `app/src/main/res/raw/tarms_telegram_welcome.jpg` | `cc62979e78d6072f0db4f67860a7825906d996a5af06d41a1d3e17376bfa5a94` | Preserved legacy asset |

## 5. Not Available / Excluded Checks

- **Instrumented emulator tests / ADB:** Not available in this build environment.
- **Six owner-skipped activities:** See `FINAL-RELEASE-READINESS.md` (`SKIPPED_BY_OWNER` / `OWNER_ACTION_REQUIRED`).
