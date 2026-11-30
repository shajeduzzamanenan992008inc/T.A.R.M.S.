# T.A.R.M.S. — Phase 3 Multi-Form-Factor Responsiveness Report

**Package:** `com.tarms.app` | **Branch:** `main` | **Founder & Builder:** Shajeduzzaman Enan

---

## 1. Adaptive Layout & Viewport Coverage

T.A.R.M.S. adapts dynamically across small compact phones (`320dp`), standard phones (`412dp`), compact landscape (`640dp × 360dp`), foldables (`Medium`), and tablets (`Expanded` / `1024dp`):

- **Window Size Class Chrome (`MainActivity.kt` + `TarmsNavHost.kt`):**
  - `Compact`: Renders `TARMSBottomNavigation` (automatically hidden whenever `WindowInsets.isImeVisible` is true so keyboards retain full input clearance).
  - `Medium` / `Expanded`: Switches to `TARMSNavigationRail` with `ic_tarms_emblem` leading header and constrains centered pane width with `Modifier.widthIn(max = 860.dp).fillMaxSize()`.
- **Adaptive Action Button Pairs (`TARMSActionRow`):**
  - Uses `BoxWithConstraints` + `LocalDensity.current.fontScale`: renders weighted side-by-side buttons when `maxWidth >= 310.dp && fontScale < 1.35f` and automatically stacks full-width vertical columns on narrow viewports or large accessibility fonts.
- **Responsive Key-Value & Header Layouts (`KeyValueRow`, `HeroBannerCard`, `TARMSDeviceCard`, `TelemetryMeter`):**
  - `HeroBannerCard`, `TARMSDeviceCard`, `TelemetryMeter`, `DashboardScreen` status cards, `SettingsScreen` chip groups, and `AuditLogsScreen` header/cards use `FlowRow` so status indicators wrap cleanly below titles without truncation.
  - `KeyValueRow` checks `BoxWithConstraints` (`maxWidth < 270.dp || fontScale >= 1.35f`) and switches long rows to clean stacked `Column` presentation.

---

## 2. Verified Robolectric Viewport Matrix

| Viewport / Accessibility Configuration | Screens Verified | Verified Outcome |
| :--- | :--- | :--- |
| `w320dp-h568dp-xxhdpi` + `fontScale = 1.5f` | `ConnectionStatusContent`, `TelegramSetupContent`, `SettingsContent`, `PairingContent` | `TARMSActionRow` stacks vertically (`checkBounds.top >= saveBounds.bottom`), `FilterChip`s wrap cleanly via `FlowRow`, all inputs/buttons scroll without horizontal clipping. |
| `w640dp-h360dp-xxhdpi` (Compact Landscape + IME) | `RemoteSessionContent`, `TelegramSetupContent` | Screen share card, feedback card, Bot Token/Chat ID fields, and Connect button remain scrollable and reachable with IME insets active. |
| `w1024dp-h768dp-xhdpi` (Tablet / Expanded) | `DashboardContent`, `TarmsNavHost` navigation rail | `TARMSNavigationRail` active; `TARMSActionRow` renders side-by-side (`revokeBounds.left >= pairBounds.right`); content capped cleanly at `860.dp`. |
| `w412dp-h915dp-xxhdpi` (Standard Phone Dark/Light + IME) | All 12 screens | Dark and Light Material 3 palettes, IME inset handling, uninstall approval card, and navigation flows verified. |
