# T.A.R.M.S. Accessibility & Adaptive Layout Report (Phase 3 Updated)

**Compliance Targets:** Material Design 3 Accessibility, WCAG 2.1 AA Contrast, Android Reduced Motion, Narrow (`320dp`) to Tablet (`Expanded`) Responsiveness, `fontScale = 1.5f`, & Edge-to-Edge Window Insets

---

## 1. Visual & Color Contrast
- **Dark Theme (`TarmsTheme` Default):** `#F2F6FF` primary text on `#070B14` (`17.6:1`) and `#121D30` (`14.8:1`); `#9AAAC3` secondary text on `#121D30` (`6.7:1`); `#00D9FF` cyan on `#121D30` (`9.9:1`); `#070B14` text on `#00D9FF` primary button (`12.2:1`).
- **Light Theme (`ThemePreference.LIGHT` / System Light):** `#0C1526` text on `#FFFFFF` (`18.1:1`) and `#F3F7FC` (`16.9:1`); `#475975` secondary text on `#FFFFFF` (`7.0:1`); `#FFFFFF` text on `#006B8F` primary button (`5.9:1`).
- **Error Highlighting & Live Announcements (`Phase 3`):** `TelegramSetupScreen`, `PairingScreen`, and `ConnectionStatusScreen` bind `isError` on `TARMSInputField` alongside explicit textual cards. `EmptyOrErrorStateCard` and `TARMSErrorState` apply `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` so TalkBack automatically announces validation/session errors and polite feedback banners (`session_feedback_card`, `connection_feedback_card`, `pairing_feedback_card`).

---

## 2. Touch Targets, Expandable Controls & Screen Reader Semantics
- Every clickable button (`TARMSButton`), icon button (`TARMSIconButton`), `TARMSExpandableCard` header, `pairing_copy_code_button`, navigation row (`SettingsNavRow`), dashboard control tile (`DashboardTile`), flattened permission row (`permission_item_*`), consent row, and session scope row enforces `Modifier.minimumInteractiveComponentSize()` (`>= 48.dp x 48.dp`).
- Meaningful graphics and interactive icons supply localized `contentDescription` strings (`cd_brand_shield`, `cd_back`, `cd_refresh`, `cd_show_token`, `cd_hide_token`, `cd_copy_code`), while decorative icon accents (`ic_tarms_terminal`, `ic_tarms_pulse_wave`, `ic_tarms_shield_check`, `ic_tarms_radar_node`) use `contentDescription = null` inside labeled rows so TalkBack avoids duplicate announcements.
- Every primary interactive element and feedback banner carries a deterministic `Modifier.testTag(...)` (`snake_case`).
- Destructive remote uninstall confirmations (`dashboard_pending_uninstall_card`, `session_pending_uninstall_card`) present clear plain-language explanations, package identity (`com.tarms.app`), and separate 48dp+ `Launch System Uninstall` / `Cancel Request` actions.

---

## 3. Reduced Motion & Lifecycle Awareness
- `rememberReducedMotionEnabled()` reads `Settings.Global.ANIMATOR_DURATION_SCALE` and disables continuous Canvas loops, press scaling, staggered entrance offsets, and horizontal screen transitions whenever `0f`.
- `rememberIsLifecycleStarted()` (`LocalLifecycleOwner.current`) ensures infinite visual loops stop scheduling frames when the window is paused or backgrounded.
- `TarmsShutdownAnimation` intercepts pointer input (`pointerInput(Unit) { awaitPointerEventScope { ... } }`) while active so underlying controls cannot be accidentally clicked behind the shutdown overlay.
- Verified in `DesignSystemAndRedesignRobolectricTest`, `Phase2RedesignCoverageRobolectricTest`, and `Phase3ConsistencyAndValidationRobolectricTest`.

---

## 4. Narrow Screen (`320dp`), Font Scale (`1.5f`), Keyboard IME & Tablet Layouts
- `MainActivity` activates `enableEdgeToEdge()`, uses `android:windowSoftInputMode="adjustResize"`, and computes `calculateWindowSizeClass(this)`.
- `TarmsNavHost` renders `TARMSBottomNavigation` with `WindowInsets.navigationBars` on `Compact` viewports (auto-hiding when `WindowInsets.isImeVisible` is true) and switches to `TARMSNavigationRail` with `ic_tarms_emblem` leading header on `Medium`/`Expanded` tablet & foldable widths, constraining content cleanly via `Modifier.widthIn(max = 860.dp).fillMaxSize()`.
- **Phase 3 `320dp` + `fontScale = 1.5f` Hardening:** `HeroBannerCard`, `TARMSDeviceCard`, `KeyValueRow`, `TARMSActionRow`, `SettingsScreen` (`FlowRow` chips), and `AuditLogsScreen` (`logs_summary_banner`) adapt cleanly at `w320dp-h568dp` with `fontScale = 1.5f` without horizontal clipping or text truncation.
- **IME Input Accessibility (`Phase 3`):** Outer `TarmsNavHost` consumes `innerPadding`, every screen uses `Scaffold(contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime))`, editable columns apply a single `.imePadding()`, and `TARMSInputField` binds `BringIntoViewRequester` on focus and IME height updates. Verified across portrait, `w320dp`, and `w640dp-h360dp` landscape in `KeyboardImeLayoutRobolectricTest`.
