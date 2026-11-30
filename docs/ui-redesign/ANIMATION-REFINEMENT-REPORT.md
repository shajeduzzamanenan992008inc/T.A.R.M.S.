# T.A.R.M.S. — Phase 2 Animation Refinement Report

**Engine Source:** `app/src/main/java/com/tarms/app/presentation/animation/TARMSAnimationEngine.kt`  
**Animated Visuals:** `app/src/main/java/com/tarms/app/presentation/animation/TarmsAnimations.kt`  
**Window Transitions:** `app/src/main/res/anim/tarms_startup_enter.xml`, `app/src/main/res/anim/tarms_shutdown_exit.xml`

---

## 1. Timing Corrections: Snappy Interactive Motion + Preserved 5-Second Specs

During the Phase 2 baseline audit, standard screen entry/exit transitions and interactive shutdown feedback felt sluggish when tied to multi-second delays. Phase 2 separates **routine responsive interactive timings** from the explicitly preserved **5-second `TARMSAnimationEngine` startup/shutdown specification constants**:

### Responsive Interactive & Launch Timings
| Constant / Spec | Value | Usage |
| :--- | :--- | :--- |
| `BUTTON_PRESS_MS` | `140 ms` | Press scale detent (`1f -> 0.97f`) across `TARMSButton` and `DashboardTile` |
| `STATE_TRANSITION_MS` | `220 ms` | `TARMSAnimatedDialog`, `TARMSExpandableCard` chevron rotation, state switches |
| `NAVIGATION_MS` | `280 ms` | Compose Navigation enter/exit slide-and-fade transitions |
| `CARD_ENTRANCE_MS` | `300 ms` | Staggered card reveal (`STAGGER_STEP_MS = 35 ms`, capped at `MAX_STAGGER_INDEX = 6`) |
| `SPLASH_REVEAL_MS` | `520 ms` | `SplashProgressAnimationSpec` emblem reveal & progress trace |
| `SPLASH_HOLD_MS` | `900 ms` | `SplashViewModel` routing delay before transitioning to `TelegramSetup` or `Dashboard` |
| `SHUTDOWN_INTERACTIVE_MS` | `850 ms` | Default duration of interactive `TarmsShutdownAnimation` feedback overlay |
| `tarms_startup_enter.xml` | `300 ms` / `320 ms` | OS activity window entry scale (`0.96 -> 1.0`) & alpha fade |
| `tarms_shutdown_exit.xml` | `280 ms` / `320 ms` | OS activity window exit scale (`1.0 -> 0.96`) & alpha fade |

### Preserved 5-Second Extended Specs
For full-length branded startup/shutdown showcase playback and existing automated assertions (`DesignSystemAndRedesignRobolectricTest`):
- `STARTUP_DURATION_MS = 5000`, `SHUTDOWN_DURATION_MS = 5000`
- `StartupTweenSpec` (`tween<Float>(durationMillis = 5000)`)
- `ShutdownTweenSpec` (`tween<Float>(durationMillis = 5000)`)
- `TarmsStartupAnimation` supports configurable duration with explicit `5000ms` sequence compatibility.

---

## 2. Lifecycle-Aware Suspension (`rememberIsLifecycleStarted()`)

Continuous infinite tickers (`TarmsAnimatedEmblem`, `TarmsRadarSweep`, `TarmsPulseDivider`, `TarmsTelegramBridgeVisual`, `TarmsArchitectureFlowVisual`, `TARMSStatusIndicator`) now observe `LocalLifecycleOwner.current` via `rememberIsLifecycleStarted()`:

- Loops run **only** when `lifecycleState.isAtLeast(Lifecycle.State.STARTED)` AND `reducedMotion == false`.
- When the app moves to background, locked screen, or pauses in multi-window mode, infinite Compose animations stop scheduling frame callbacks immediately, eliminating unnecessary CPU/GPU wakeups.

---

## 3. Draw-Phase Animation Architecture (Zero 60fps Recomposition)

All continuous motion reads `State<Float>` strictly inside **`Canvas { ... }` `DrawScope`** or **`Modifier.graphicsLayer { ... }`**:

- `TarmsAnimatedEmblem`: Reads pulse & halo `State<Float>` inside `graphicsLayer` + `Canvas` rings.
- `TarmsRadarSweep`: Reads sweep angle and scan pulse `State<Float>` inside `Canvas`.
- `TarmsPulseDivider`: Reads beam travel progress `State<Float>` inside `Canvas`.
- `TarmsTelegramBridgeVisual`: Reads relay packet progress `State<Float>` inside `Canvas`.
- `TarmsArchitectureFlowVisual`: Pre-resolves `MaterialTheme.colorScheme` colors (`cyan`, `blue`, `outline`) in composable scope and reads flow packet `State<Float>` strictly inside `Canvas`.
- `TARMSStatusIndicator`: Reads pulsing dot alpha `State<Float>` inside `Modifier.graphicsLayer { alpha = ... }`.
- `TarmsShutdownAnimation`: Computes 4-stage status text via `remember(progress) { derivedStateOf { ... } }` instead of rebuilding intermediate label state on every frame.

---

## 4. Accessibility Reduced-Motion Parity

`rememberReducedMotionEnabled()` checks `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`:
- Disables infinite `rememberInfiniteTransition` tickers (pins graphics at clean static rest state `1f` / `0.5f`).
- Collapses staggered `TARMSStaggeredEntrance` offsets and slide transitions to instant frames.
- Verified programmatically via `Phase2RedesignCoverageRobolectricTest` and `DesignSystemAndRedesignRobolectricTest`.
