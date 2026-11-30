# T.A.R.M.S. — Phase 2 Baseline Implementation Audit

**Repository:** `shajeduzzamanenan992008inc/T.A.R.M.S.`  
**Branch:** `main` (continuing from commit `32f722651d09c45034707e93486bdeb178382b55`)  
**Package:** `com.tarms.app` | **Founder & Builder:** Shajeduzzaman Enan  
**Audit Scope:** `presentation/theme/`, `presentation/components/`, `presentation/animation/`, `presentation/navigation/`, `presentation/screens/`, `app/src/main/res/`, `assets/`, `resources/res/`, tests, Gradle configuration, and `.github/workflows/android-ci.yml`.

---

## 1. Executive Baseline Findings

Phase 1 established the core Midnight Navy (`#0B1220`), Graphite Surface (`#111B2E`), Electric Cyan (`#00E5FF`), and Deep Signal Blue (`#2563EB`) design system, bundled fonts (`space_grotesk.ttf`, `plus_jakarta_sans.ttf`, `jetbrains_mono.ttf`), WebP brand assets (`tarms_hero_banner.webp`, `tarms_logo_emblem.webp`, `tarms_logo_wordmark.webp`), adaptive launcher icons, and `TARMSAnimationEngine`.

However, inspecting the actual codebase at the start of Phase 2 surfaced concrete gaps across screens, motion timing, asset utilization, testability, and CI reliability:

1. **Splash & Shutdown Timing Mismatch:** `SplashViewModel` waited too long for routine app launches (`TARMSAnimationEngine.SPLASH_HOLD_MS` / `SplashScreen` animation pacing), and `TarmsShutdownAnimation` defaulted to `5000ms` instead of a snappy interactive feedback cycle (`850ms`) while still retaining `5000ms` `StartupTweenSpec` / `ShutdownTweenSpec` compatibility constants.
2. **60fps Recomposition & Missing Lifecycle Pause:** `TarmsAnimations.kt` and `TARMSStatusIndicator` read `animateFloat` values directly inside composable composition rather than exclusively inside `Canvas` / `Modifier.graphicsLayer { ... }`, and did not suspend infinite tickers when the lifecycle dropped below `Lifecycle.State.STARTED`.
3. **Underutilized SVG/Icon Visual Vocabulary:** Only 1 generic emblem (`ic_tarms_emblem.xml`) existed in `app/src/main/res/drawable/`; `assets/features.svg`, `assets/radar.svg`, and `assets/architecture.svg` concepts were not yet extracted into native VectorDrawables or interactive Compose flow visuals (`TarmsArchitectureFlowVisual`).
4. **Screen-Level Gaps & Form Polish:**
   - `DashboardScreen` had no live HTTPS proxy / Pairing / Session status summary card and placed `ic_tarms_emblem` statically instead of in `TARMSAppTopBar` `leadingContent`.
   - `ConnectionStatusScreen` lacked the 4-hop architecture flow visual, labeled the input `"Backend Base URL"` without `"HTTPS"`, and did not highlight `isError = state.isErrorFeedback`.
   - `TelegramSetupScreen` lacked `isError` field validation styling and terminal emblem affordance.
   - `PairingScreen` lacked a one-tap clipboard copy button (`pairing_copy_code_button`) and collapsible pairing protocol details (`TARMSExpandableCard`).
   - `DeviceInfoScreen` and `RemoteSessionScreen` underutilized `TarmsRadarSweep` / `TarmsPulseDivider` / `ic_tarms_pulse_wave`, and `RemoteSessionScreen` needed collapsible security guarantees.
   - `AuditLogsScreen` had no alert summary banner or category icon mapping.
   - `PermissionsPrivacyScreen` nested `TARMSCard` containers, risking heavy visual borders and redundant elevation.
   - `SettingsScreen` used horizontal `Row` for `FilterChip` selectors that risk clipping on compact `320dp` viewports.
   - `OnboardingScreen` and `AboutScreen` lacked distinct VectorDrawable icon mapping and system architecture highlights.
5. **Stateless Preview/Test Surface Gaps:** 6 screens (`Dashboard`, `Onboarding`, `ConnectionStatus`, `DeviceInfo`, `AuditLogs`, `PermissionsPrivacy`) did not yet expose stateless `*Content` composables for isolated Robolectric UI state testing.
6. **CI Signing Keystore Gap (Run `46347568441` Audit):**
   - Local analysis of `.github/workflows/android-ci.yml` and `app/build.gradle.kts` identified that `app/build.gradle.kts` configures `debug.keystore` via `signingConfigs.getByName("debugConfig")` / `file("../debug.keystore")`, while the repository tracks `debug.keystore.base64` rather than committing raw `debug.keystore` binary blobs. Without decoding `debug.keystore.base64` into `debug.keystore` during CI, Gradle debug/unit-test packaging steps fail on clean runners. *(Note: Live GitHub Actions remote logs for run `46347568441` are inaccessible in this offline build environment, so findings are anchored directly to repository workflow and Gradle files.)*

---

## 2. Screen-by-Screen Baseline Classification (Pre-Phase 2)

| # | Screen | Baseline Classification | Key Pre-Phase 2 Findings |
| :--- | :--- | :--- | :--- |
| 1 | `SplashScreen` (`SplashViewModel`) | **5. Animation / timing defect** | Coupled to slow startup hold duration; lacked crisp two-stage initialization copy and `SplashProgressAnimationSpec`. |
| 2 | `OnboardingScreen` | **2. Partially redesigned** | Used generic `Icons` instead of custom `ic_tarms_*` icons; lacked `onboarding_brand_header` and stateless `OnboardingContent`. |
| 3 | `TelegramSetupScreen` | **2. Partially redesigned** | Functional validation and vault security, but missing `isError` border state on inputs and terminal badge. |
| 4 | `ConnectionStatusScreen` | **4. Missing visual states & flow visual** | Missing `TarmsArchitectureFlowVisual`, `"HTTPS Backend Base URL"` label clarity, `isErrorFeedback` input highlight, and stateless `ConnectionStatusContent`. |
| 5 | `DashboardScreen` | **4. Missing backend/session status card** | Missing unified `dashboard_backend_status_card` reflecting live proxy/pairing/session states; lacked stateless `DashboardContent`. |
| 6 | `PairingScreen` | **2. Partially redesigned** | Missing one-tap clipboard copy action (`pairing_copy_code_button`) and collapsible `TARMSExpandableCard` protocol guide. |
| 7 | `DeviceInfoScreen` | **2. Partially redesigned** | Basic telemetry cards without `device_info_hero_card` (`TarmsRadarSweep`, `TarmsPulseDivider`, `ic_tarms_pulse_wave`) or `DeviceInfoContent`. |
| 8 | `RemoteSessionScreen` | **2. Partially redesigned** | Missing `TarmsRadarSweep` visual in hero and collapsible `TARMSExpandableCard` for `Session Security Guarantees`. |
| 9 | `AuditLogsScreen` | **4. Missing summary & icon taxonomy** | Missing `logs_summary_banner` with live alert count badge, category `ic_tarms_*` icons, and stateless `AuditLogsContent`. |
| 10 | `PermissionsPrivacyScreen` | **3. Nested card hierarchy** | Nested `TARMSCard` inside section containers; needed flattened bordered `Surface` rows (`permission_item_*`) and `PermissionsPrivacyContent`. |
| 11 | `SettingsScreen` | **5. Accessibility / narrow-width layout risk** | `FilterChip` selectors placed in horizontal `Row` rather than `FlowRow`, risking overflow at `320dp` width + large font scales. |
| 12 | `AboutScreen` | **2. Partially redesigned** | Static text-heavy breakdown without `TarmsArchitectureFlowVisual` or 4-item capability highlight grid using `ic_tarms_*`. |

---

## 3. Legacy Reference Isolation Check

- `/resources/res/` (decompiled APK reference archive) remains **read-only and unreferenced** by Gradle source sets (`app/src/main/res` only).
- Zero legacy branding, legacy package IDs, or non-official names appear in `app/src/main/`, `backend/`, or `docs/`.
- Official identity verified across `strings.xml`, `metadata.json`, `Theme.kt`, and UI copy: **T.A.R.M.S.** (*Telegram-based Android Remote Management System*), *Control. Connect. Manage.*, Founder & Builder **Shajeduzzaman Enan**, Package `com.tarms.app`.
