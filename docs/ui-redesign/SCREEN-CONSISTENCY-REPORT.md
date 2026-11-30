# T.A.R.M.S. — Phase 3 Screen Consistency Report

**Package:** `com.tarms.app` | **Branch:** `main` | **Founder & Builder:** Shajeduzzaman Enan

---

## 1. Unified Design System Standards Enforced

Every screen in `com.tarms.app` shares a single cohesive control-center visual language built atop `TARMSColors.kt`, `Theme.kt`, `Typography.kt`, and `Shapes.kt`:

- **Scaffold & Insets:** Consistent `TARMSAppTopBar` (title + uppercase tech subtitle + 28dp emblem or back navigation icon) and `WindowInsets.safeDrawing.exclude(WindowInsets.ime)` (with single `.imePadding()` on editable forms).
- **Card Hierarchy:** `TARMSCard` (`16.dp` padding, `surfaceContainer`, `1.dp` border), `TARMSGlassPanel` (cyan/blue or error-tinted translucent border and navy gradient for high-priority status/inputs), `HeroBannerCard` (status pill + artwork backdrop in dark mode + operational summary), and `TARMSExpandableCard` (`animateContentSize` + smooth chevron rotation).
- **Interactive Controls:** Unified `TARMSButton` (`PRIMARY`, `SECONDARY`, `DANGER`, `DANGER_FILLED`, `SUBTLE` with built-in `isLoading` spinner and `48.dp` minimum target), `TARMSActionRow` (adaptive dual-button layout), `TARMSInputField` (`BringIntoViewRequester` + `surfaceContainerLow`), and `TARMSStatusIndicator` (`SUCCESS`, `WARNING`, `ERROR`, `INFO`, `NEUTRAL`).
- **Section Headers:** Standardized `TARMSSectionHeader` supporting both Material icons and `iconPainter` VectorDrawables across every card and section.

---

## 2. Screen-by-Screen Consistency Matrix (All 12 Screens)

| Screen | Top Bar / Chrome | Card & Header Consistency | Action, State & Feedback Consistency |
| :--- | :--- | :--- | :--- |
| `SplashScreen` | Fullscreen radial navy backdrop (`TARMSAnimationEngine`) | Animated emblem + `tarms_logo_wordmark` + progress indicator | `derivedStateOf` stage label (`Initializing Encrypted Vault…` / `Ready`); reduced-motion skip |
| `OnboardingScreen` | Scrollable edge-to-edge layout + `onboarding_brand_header` | `HeroBannerCard`, charter `TARMSCard`s, excluded capabilities red-bordered card, consent `TARMSGlassPanel` | `TARMSButton`, `48.dp` `minimumInteractiveComponentSize()` consent checkbox row |
| `TelegramSetupScreen` | `TARMSAppTopBar` + 28dp shield emblem | `HeroBannerCard` (`TarmsTelegramBridgeVisual`), `TARMSGlassPanel` credentials (`TARMSSectionHeader`), `TARMSCard` security note | `TARMSInputField` (`ImeAction.Next`/`Done`), `TARMSButton(isLoading = state.isConnecting)`, `TARMSErrorState` / `EmptyOrErrorStateCard` |
| `DashboardScreen` | `TARMSAppTopBar` + shield + Refresh/Shutdown icon buttons | `HeroBannerCard` (`TarmsRadarSweep`), `dashboard_pending_uninstall_card` (when active), Telegram/Backend cards, `TARMSDeviceCard`, 6 `DashboardTile`s, `TARMSSectionHeader` on all health/log cards | `TARMSActionRow`, `TARMSButton(isLoading = state.isRevoking)`, `TARMSEmptyState` when logs empty |
| `PairingScreen` | `TARMSAppTopBar` + back button | `HeroBannerCard`, identity `TARMSCard`, active pairing/code `TARMSGlassPanel`, step 1/2 `TARMSCard`, `TARMSExpandableCard` | `TARMSInputField`, `TARMSActionRow`, `TARMSButton(isLoading = state.isBusy)`, `TARMSAnimatedDialog` unpair guard |
| `RemoteSessionScreen` | `TARMSAppTopBar` + back button | `HeroBannerCard` (`TarmsRadarSweep`), credentials `TARMSGlassPanel`, `session_pending_uninstall_card`, `session_pending_diagnostic_card`, scopes `TARMSCard`, `session_screenshare_card`, `TARMSExpandableCard` | `TARMSErrorState` fail-closed gate, `TARMSActionRow`, `TARMSButton` (`DANGER_FILLED` for system uninstall / stop screen share), polite feedback card |
| `ConnectionStatusScreen` | `TARMSAppTopBar` + back button | `HeroBannerCard`, telemetry `TARMSCard` (`TarmsArchitectureFlowVisual`), proxy `TARMSGlassPanel` | `TARMSInputField` (`ImeAction.Done`), `TARMSActionRow`, `TARMSButton(isLoading = state.isBusy)`, polite feedback card |
| `DeviceInfoScreen` | `TARMSAppTopBar` + back + Refresh icon | `HeroBannerCard`, `TARMSDeviceCard`, 3 telemetry `TARMSCard`s (`TARMSSectionHeader` + `TelemetryMeter` + `KeyValueRow`) | `TARMSLoadingIndicator` & `TARMSErrorState` retry flow |
| `AuditLogsScreen` | `TARMSAppTopBar` + back + Clear icon | `FlowRow` summary banner (`logs_summary_banner`) + `FilterChip` bar + `LazyColumn` of severity-accented `AuditLogCard`s | `TARMSEmptyState` when filtered list is empty |
| `PermissionsPrivacyScreen` | `TARMSAppTopBar` + back button | `HeroBannerCard`, `TARMSGlassPanel` switches, permission rows (`Surface` + `TARMSStatusIndicator`), excluded red-accent card | Runtime `POST_NOTIFICATIONS` `TARMSButton`, `EmptyOrErrorStateCard` |
| `SettingsScreen` | `TARMSAppTopBar` + back button | `HeroBannerCard`, `TelegramConnectionSettingsCard`, theme & timeout `FlowRow` `FilterChip` cards, governance nav card, consent reset `TARMSGlassPanel` | `TARMSActionRow`, `TARMSButton(isLoading = isVerifying)`, `TARMSAnimatedDialog` bot disconnect confirmation |
| `AboutScreen` | `TARMSAppTopBar` + back button | Banner artwork + `HeroBannerCard` + identity `TARMSGlassPanel` + architecture `TARMSCard` + credits `TARMSCard` | Monospace package/version keys, consistent `KeyValueRow` alignment |

---

## 3. Consistency Gaps Closed in Phase 3

1. Replaced raw `Button` controls in `TelegramSetupScreen` and `RemoteSessionScreen` with unified `TARMSButton` (`isLoading` & `DANGER_FILLED`).
2. Replaced remaining raw `Text` / `Row` section headers in `DashboardScreen` (`Genuine Device Health`, `Recent Security & Activity`), `TelegramSetupScreen`, `ConnectionStatusScreen`, `DeviceInfoScreen`, and `AboutScreen` with `TARMSSectionHeader`.
3. Eliminated `TarmsNavHost` double-offset `fillMaxSize().widthIn(max = 860.dp)` ordering defect (`widthIn(max = 860.dp).fillMaxSize()`) and fixed `navigateTopLevel` backstack anchoring cleanly to `TarmsRoute.Dashboard`.
4. Added `TARMSGlassPanel` for `session_pending_uninstall_card` and `dashboard_pending_uninstall_card` using identical error-accent glass styling, `KeyValueRow`s, and `TARMSActionRow`.
