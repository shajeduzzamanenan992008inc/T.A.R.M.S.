# T.A.R.M.S. — Phase 2 Performance & Build Footprint Report

**Package:** `com.tarms.app` | **Founder & Builder:** Shajeduzzaman Enan  
**Build Tooling:** Android Gradle Plugin + Kotlin + Compose BOM `2025.05.00` + R8 Minifier + Resource Shrinking

---

## 1. Frame Budget & Recomposition Optimizations

Phase 2 refactored continuous animated primitives to isolate state reads strictly to the Compose draw/layer phases:

1. **Draw-Phase State Reads (`Canvas` & `Modifier.graphicsLayer`):**
   - `TarmsAnimatedEmblem`, `TarmsRadarSweep`, `TarmsPulseDivider`, `TarmsTelegramBridgeVisual`, and `TarmsArchitectureFlowVisual` accept or hold `State<Float>` handles read exclusively inside `Canvas { ... }` or `Modifier.graphicsLayer { ... }`.
   - `TARMSStatusIndicator` reads its pulsing alpha `State<Float>` inside `Modifier.graphicsLayer { alpha = ... }` rather than mutating `Color.copy(alpha = ...)` in composition scope.
   - Result: Background telemetry visuals animate smoothly without re-invoking composable measurement/layout phases every frame.
2. **Lifecycle Ticker Suspension (`rememberIsLifecycleStarted()`):**
   - Using `LocalLifecycleOwner.current` (`androidx.lifecycle.compose.LocalLifecycleOwner`), continuous `rememberInfiniteTransition` tickers pause automatically whenever the host lifecycle falls below `Lifecycle.State.STARTED` (e.g., backgrounded, screen off, stopped backstack destination).
3. **Derived State & Stagger Bounds:**
   - `TarmsShutdownAnimation` uses `derivedStateOf` for stage descriptions so status text only updates at discrete threshold boundaries.
   - `TARMSStaggeredEntrance` caps delay multiplication at `MAX_STAGGER_INDEX = 6` (`35ms * 6 = 210ms` max offset), preventing sluggish late-item reveals on long `LazyColumn` feeds (`AuditLogsScreen`, `PermissionsPrivacyScreen`).
4. **Flattened Layout Hierarchy:**
   - `PermissionsPrivacyScreen` replaced nested `TARMSCard` wrappers with bordered `Surface` rows (`permission_item_*`), cutting redundant elevation shadow passes and overdraw.

---

## 2. Measured Resource & APK Footprint

| Metric | Measured Result | Notes |
| :--- | :--- | :--- |
| Total `app/src/main/res/` Size | `436,920 B (426.7 KiB)` | 31 active files (0 unused resources in inventory scan) |
| WebP Raster Assets (`drawable-nodpi/`) | `92.9 KiB` total | `tarms_hero_banner.webp` (`34.7 KiB`), `tarms_logo_emblem.webp` (`26.4 KiB`), `tarms_logo_wordmark.webp` (`31.8 KiB`) — down from `2.2 MiB` source PNGs |
| VectorDrawables (`drawable/`) | `8,578 B` total | 7 crisp XML vectors (`ic_launcher_*` + 5 `ic_tarms_*` UI icons) |
| Debug APK (`app-debug.apk`) | `20,556,882 bytes` (`20M`) | Unminified debug artifact with test/debug symbols (`:app:assembleDebug`) |
| Release APK (`app-release-unsigned.apk`) | `2,259,336 bytes` (`2.2M`) | R8 code shrinking + `shrinkResources = true` enabled (`:app:assembleRelease`) |

---

## 3. Startup & Launch Responsiveness

- `SplashViewModel` startup hold standardized on `TARMSAnimationEngine.SPLASH_HOLD_MS = 900L` paired with `tarms_startup_enter.xml` (`300ms`/`320ms`) and `SplashProgressAnimationSpec` (`520ms`).
- Eliminated unnecessary 5-second blocking on routine warm/cold app opens while retaining `STARTUP_DURATION_MS = 5000` and `StartupTweenSpec` for full-sequence startup transitions.
