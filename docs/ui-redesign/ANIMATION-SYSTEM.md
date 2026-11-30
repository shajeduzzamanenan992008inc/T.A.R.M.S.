# T.A.R.M.S. Motion & Animation Engine

**Sources:**
- `app/src/main/java/com/tarms/app/presentation/animation/TARMSAnimationEngine.kt` (unified 5-second `tween(5000)` `AnimationSpec` constants & transition builders)
- `app/src/main/java/com/tarms/app/presentation/animation/TarmsAnimations.kt` (`TarmsStartupAnimation`, `TarmsShutdownAnimation`, Canvas visuals, and modifiers)

---

## 1. Unified Motion & `AnimationSpec` Constants (`TARMSAnimationEngine`)

| Token | Specification | Usage |
| :--- | :--- | :--- |
| `TRANSITION_DURATION_5S_MS` | `5000 ms` | Unified startup & shutdown sequence baseline (`5_000L` in `SplashViewModel`) |
| `StartupTweenSpec` / `StartupAlphaAnimationSpec` / `StartupScaleAnimationSpec` | `tween(5000, FastOutSlowInEasing)` | `TarmsStartupAnimation` full 5-second reveal scale/alpha curve |
| `StartupLinearTweenSpec` / `StartupProgressAnimationSpec` | `tween(5000, LinearEasing)` | `SplashScreen` 5-second linear boot progress meter & 4-stage telemetry |
| `ShutdownTweenSpec` / `ShutdownProgressAnimationSpec` | `tween(5000, LinearEasing)` | `TarmsShutdownAnimation` 5-second countdown & collapse progress controller |
| `ShutdownEaseTweenSpec` / `ShutdownAlphaAnimationSpec` / `ShutdownScaleAnimationSpec` | `tween(5000, FastOutSlowInEasing)` | Unified 5-second shutdown ease curves |
| `FAST_MS` | `220 ms` | Exit fades, border color shifts, dialog header reveals |
| `MEDIUM_MS` | `320 ms` | Forward/back screen transitions, staggered card alpha |
| `SLOW_MS` | `450 ms` | Telemetry meter fill progress and container settling |
| `STARTUP_EXIT_MS` | `450 ms` | Splash exit crossfade into Dashboard or Telegram Setup |
| `STAGGER_STEP_MS` | `45 ms` (capped at index 8) | Sequential card reveal cascade (`tarmsStaggeredEntrance`) |
| `SnappySpring` | `damping = 0.82f`, `StiffnessMedium` | Interactive state adjustments |
| `GentleSpring` | `damping = 0.88f`, `StiffnessMediumLow` | Vertical card entrance translation |
| `PressSpring` | `damping = 0.72f`, `StiffnessHigh` | Tactile button & dashboard tile press scale (`0.972f`) |

---

## 2. Accessibility & Reduced-Motion Compliance

`rememberReducedMotionEnabled()` inspects `Settings.Global.ANIMATOR_DURATION_SCALE`:
- When `ANIMATOR_DURATION_SCALE == 0f`, all infinite orbital/radar/pulse Canvas loops pause at clean static poses, screen navigation switches to `EnterTransition.None` / `ExitTransition.None`, press-scale compression is bypassed, `TarmsShutdownAnimation` completes immediately, and staggered items render immediately at `alpha = 1f`, `translationY = 0f`.

---

## 3. Native Jetpack Compose Canvas Visuals

Instead of embedding heavy third-party animation players or bloated WebViews, SMIL motions from the repository `/assets/` SVGs were translated directly into hardware-accelerated 60fps Jetpack Compose `Canvas` composables:

1. **`TarmsStartupAnimation` & `tarms_startup_enter.xml`**: 5-second (`5000ms`) multi-stage boot ignition scale/fade container on `SplashScreen` with 4-stage boot telemetry (`Initializing Keystore Enclave…` → `Verifying Encrypted Vault…` → `Calibrating Telemetry & TLS Stack…` → `T.A.R.M.S. Control Center Ready`), paired with API 34+ `overrideActivityTransition` / `Theme.Tarms.WindowAnimations` launch transitions (`750ms`).
2. **`TarmsShutdownAnimation` & `tarms_shutdown_exit.xml`**: 5-second (`5000ms`) contracting cyber ring collapse and live `"SYSTEM SHUTDOWN (5s..0s)"` countdown overlay triggered from the Dashboard shutdown control (`dashboard_shutdown_button`) or root `BackHandler` in `TarmsNavHost`, paired with `finish()` window exit transitions (`800ms`).
3. **`TarmsAnimatedEmblem`**: Dual counter-rotating orbital HUD arcs + pulsing core scale framing `tarms_logo_emblem.webp` (`SplashScreen`, `AboutScreen`, `TARMSLoadingIndicator`, `TarmsShutdownAnimation`).
4. **`TarmsRadarSweep`**: Concentric dashed rings, crosshairs, 72° sweeping gradient beam, and expanding beacon ping (`SplashScreen`, `DashboardScreen`, `PairingScreen`).
5. **`TarmsTelegramBridgeVisual`**: Encrypted channel visualization connecting Device Node ↔ TLS Shield ↔ Telegram Bot Node with animated packet transit (`TelegramSetupScreen`, `ConnectionStatusScreen`, `AboutScreen`).
6. **`TarmsPulseDivider`**: Subtle baseline divider with traveling cyan energy trace (`OnboardingScreen`, `DashboardScreen`, `RemoteSessionScreen`, `AuditLogsScreen`, `AboutScreen`).
