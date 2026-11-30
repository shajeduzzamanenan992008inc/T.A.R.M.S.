# T.A.R.M.S. — Keyboard & IME Input Layout Fix Report

**Package:** `com.tarms.app` | **Branch:** `main` | **Founder & Builder:** Shajeduzzaman Enan

---

## 1. Root Cause Analysis

Before this fix, input screens experienced viewport compression and obscured controls when the software keyboard opened:

1. **Nested Double `WindowInsets.ime` Padding:** `TarmsNavHost` used `Scaffold` with default edge-to-edge system bar insets without consuming `innerPadding` (`consumeWindowInsets(innerPadding)`), while child screens combined `Scaffold(contentWindowInsets = WindowInsets.safeDrawing)` (which already includes `WindowInsets.ime`) together with an extra `.imePadding()` modifier on the scrollable `Column`. When the IME opened on portrait or landscape devices, Compose subtracted the keyboard height twice—crushing visible viewport height and leaving excess blank space.
2. **Bottom Navigation Chrome Overlapping Keyboard Space:** `TARMSBottomNavigation` remained anchored above the IME on compact viewports (`Dashboard`, `Session`, `Device`, `Logs`, `Settings`), stealing ~80dp of vertical viewport above the keyboard.
3. **Missing Focus Auto-Scroll & Keyboard IME Actions:** `TARMSInputField` lacked `BringIntoViewRequester` tracking for focus + `WindowInsets.ime` height changes, and multi-field forms (`TelegramSetupScreen`, `PairingScreen`, `ConnectionStatusScreen`) needed cohesive `ImeAction.Next` / `ImeAction.Done` focus traversal.

---

## 2. Implemented Fixes Across All Screens

| File | Fix Implemented |
| :--- | :--- |
| `app/src/main/AndroidManifest.xml` | Confirmed `MainActivity` retains `android:windowSoftInputMode="adjustResize"` alongside `enableEdgeToEdge()`. |
| `app/src/main/java/com/tarms/app/presentation/navigation/TarmsNavHost.kt` | Added `.consumeWindowInsets(innerPadding)` on the outer `Scaffold` content container so nested screen `Scaffold`s never double-apply bar/IME insets; suppressed `TARMSBottomNavigation` while `WindowInsets.isImeVisible` is true so compact keyboards get full vertical room. |
| `app/src/main/java/com/tarms/app/presentation/components/TarmsControls.kt` | Enhanced `TARMSInputField` with `BringIntoViewRequester`, `onFocusChanged`, and `LaunchedEffect(isFocused, imeBottomPx)` so focused fields automatically scroll cleanly above the keyboard on focus gain and keyboard resize without hiding the header or killing IME focus. |
| `app/src/main/java/com/tarms/app/presentation/screens/telegramsetup/TelegramSetupScreen.kt` | Set `Scaffold(contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime))` with single `.imePadding()` on the scrollable `Column`, `ImeAction.Next` on Bot Token (`FocusDirection.Down`), and `ImeAction.Done` on Chat ID (`clearFocus()` + submit if idle); preserved `PasswordVisualTransformation` & visibility toggle and zero credential logging. |
| `app/src/main/java/com/tarms/app/presentation/screens/pairing/PairingScreen.kt` | Set `Scaffold(contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime))` with single `.imePadding()` on the scrollable `Column`, plus `ImeAction.Next` (`pairing_code_input`) and `ImeAction.Done` (`pairing_operator_input`). |
| `app/src/main/java/com/tarms/app/presentation/screens/connection/ConnectionStatusScreen.kt` | Set `Scaffold(contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime))` with single `.imePadding()` on the scrollable `Column` and `ImeAction.Done` (`connection_endpoint_input`). |
| `DashboardScreen`, `RemoteSessionScreen`, `SettingsScreen`, `AboutScreen`, `DeviceInfoScreen`, `AuditLogsScreen`, `PermissionsPrivacyScreen` | Standardized `Scaffold(contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime))` so non-input screens hosted under `TarmsNavHost` also behave consistently during transient IME animations. |

---

## 3. Verification Coverage & Environment Constraints

- **Automated Compose + Robolectric Regression Suite (`app/src/test/java/com/tarms/app/ui/KeyboardImeLayoutRobolectricTest.kt`):**
  - Verifies `MainActivity` `SOFT_INPUT_ADJUST_RESIZE` manifest configuration.
  - Simulates open/closed `WindowInsetsCompat.Type.ime()` heights in portrait (`w412dp-h915dp`), small compact portrait (`w320dp-h568dp`), and compact landscape (`w640dp-h360dp`).
  - Tests Bot Token focus, long 60+ character Bot Token paste, switching focus to Chat ID, repeated keyboard open/close cycles without losing state, accessibility of `Connect Bot`, `Verify Pairing`, `Save Endpoint`, and `Check Health` buttons, and bottom bar hiding while `WindowInsets.isImeVisible` is true.
- **Physical Device / Hardware Keyboard Limitation:** Live rendering with physical Gboard / Samsung / AOSP soft keyboards and gesture-bar transitions cannot be executed inside this headless container (no ADB or Android emulator available). All layout math, inset consumption, scrolling, focus transitions, and bounds checks are verified via Robolectric Compose UI tests.
