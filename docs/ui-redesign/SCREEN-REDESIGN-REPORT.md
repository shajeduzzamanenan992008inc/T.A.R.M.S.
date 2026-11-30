# T.A.R.M.S. Screen-by-Screen Redesign Report (Phase 2 Synced)

All 12 Jetpack Compose destinations run on the T.A.R.M.S. cybersecurity control-center design system (`Midnight Navy #0B1220`, `Graphite Surface #111B2E`, `Electric Cyan #00E5FF`, `Signal Blue #2563EB`) and integrate custom VectorDrawables (`ic_tarms_emblem`, `ic_tarms_terminal`, `ic_tarms_radar_node`, `ic_tarms_shield_check`, `ic_tarms_pulse_wave`), WebP drawables, and animated flow diagrams (`TarmsArchitectureFlowVisual`, `TarmsRadarSweep`, `TarmsTelegramBridgeVisual`).

See the full Phase 2 matrix in `docs/ui-redesign/SCREEN-BY-SCREEN-REDESIGN.md`.

| # | Screen | Phase 2 Visual & UX Enhancements | Preserved Functional & Security Contracts |
| :-: | :--- | :--- | :--- |
| 1 | `SplashScreen` | `SPLASH_HOLD_MS = 900L`, `SPLASH_REVEAL_MS = 520`, `SplashProgressAnimationSpec`, `TarmsAnimatedEmblem`, `tarms_logo_wordmark.webp`, `TarmsRadarSweep`, `TarmsPulseDivider` | Immediate routing to `TelegramSetup` or `Dashboard`; reduced-motion aware |
| 2 | `OnboardingScreen` | `onboarding_brand_header`, `tarms_hero_banner.webp`, `ic_tarms_shield_check` / `radar_node` / `terminal` icon mapping, stateless `OnboardingContent` | Consent switches, checkbox row, and submit gate (`onboarding_*` testTags) |
| 3 | `TelegramSetupScreen` | `ic_tarms_terminal` header badge, `TarmsTelegramBridgeVisual`, `TARMSGlassPanel`, `isError` borders on validation failure | `getMe`/`getChat` verification, Keystore persistence, show/hide toggle, proxy shortcut |
| 4 | `DashboardScreen` | `ic_tarms_emblem` in `TARMSAppTopBar` `leadingContent`, live `dashboard_backend_status_card` (proxy/pairing/session), `ic_tarms_terminal` & `radar_node`, `DashboardContent` | Real RAM/Storage/Battery snapshot, emergency revoke, quick routing to all subsystems |
| 5 | `DeviceInfoScreen` | `device_info_hero_card` (`TarmsRadarSweep`, `TarmsPulseDivider`, `ic_tarms_pulse_wave`), telemetry cards, `DeviceInfoContent` | Real `ActivityManager`, `StatFs`, `BatteryManager`, and `ConnectivityManager` data |
| 6 | `PairingScreen` | One-tap `pairing_copy_code_button` (`ClipboardManager`), collapsible `TARMSExpandableCard` (`pairing_protocol_expandable_card`), countdown `TelemetryMeter` | Keystore ECDSA identity registration, 5-min code expiry, 3-attempt limit, backend verify/unpair |
| 7 | `RemoteSessionScreen` | `TarmsRadarSweep` hero visual, collapsible `TARMSExpandableCard` (`session_guarantees_expandable_card`), interactive scope checkboxes | `MediaProjection` + `ScreenShareForegroundService`, server clock skew timer, heartbeat verify |
| 8 | `PermissionsPrivacyScreen` | Flattened bordered `Surface` permission rows (`permission_item_*`), `TARMSGlassPanel` privacy switches, `PermissionsPrivacyContent` | Least-privilege manifest inspection, `POST_NOTIFICATIONS` request, instant consent revocation |
| 9 | `ConnectionStatusScreen` | `TarmsArchitectureFlowVisual` (4-hop diagram), `ic_tarms_radar_node`/`pulse_wave`, `"HTTPS Backend Base URL"` label, `isErrorFeedback` highlight, `ConnectionStatusContent` | Strict `https://` validation, embedded credential rejection, real health check |
| 10 | `AuditLogsScreen` | `logs_summary_banner` with alert count badge, category `ic_tarms_*` icons, filterable category chips, `AuditLogsContent` | Non-security log clear button & immutable security alert retention |
| 11 | `SettingsScreen` | `FlowRow` theme & timeout `FilterChip` layout (`320dp`-safe), `TARMSConnectionBadge`, `TARMSAnimatedDialog` disconnect prompt | Verified reconnect/disconnect cleanup, `@BotFather` revocation notice, consent reset |
| 12 | `AboutScreen` | `TarmsArchitectureFlowVisual`, 4-item capability highlight rows (`ic_tarms_*`), `tarms_hero_banner.webp`, `tarms_logo_wordmark.webp` | Exact attribution (`Founder & Builder: Shajeduzzaman Enan`), package & stack info |
