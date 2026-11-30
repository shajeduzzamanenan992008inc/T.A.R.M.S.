# System Architecture — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Package:** `com.tarms.app`  
**Architecture Style:** Clean Architecture + MVVM + Unidirectional Data Flow (UDF)

---

## 1. Architectural Principles

1. **Strict Layer Separation:** UI (Jetpack Compose) never directly touches Retrofit, DataStore, Keystore crypto, `MediaProjectionManager`, or Android `ConnectivityManager` / `ActivityManager` APIs.
2. **Dual-Mode Verified Telegram Integration:** User-supplied Telegram Bot credentials are never hardcoded in the APK. `DefaultTelegramVerificationService` supports either an authenticated HTTPS backend proxy (`/v1/telegram/connect`, `/v1/telegram/verify`, `/v1/telegram/disconnect`) or verified direct HTTPS (`getMe` -> `getChat` -> `sendChatAction("typing")`), persisting encrypted secrets exclusively via Android Keystore AES-256-GCM (`KeystoreTelegramCredentialVault`).
3. **Zero-Trust Device Identity & Backend Session Authority:** `AndroidKeyStoreDeviceIdentityManager` provisions an on-device ECDSA P-256 keypair; `KeystoreDeviceAuthVault` seals `deviceToken`, `sessionId`, `sessionToken`, and `refreshToken`; `DefaultPairingRepository` honors authoritative server clock time (`serverTimeEpochMs`), server revocation, and token rotation.
4. **Consent-Gated Telemetry & Guided Screen Share:** `DeviceDiagnosticsProvider` reads real hardware/OS metrics from public Android APIs, and `AndroidScreenShareController` + `ScreenShareForegroundService` expose user-prompted `MediaProjection` sharing with persistent notification visibility and emergency revocation.
5. **Relational SQLite Backend (`backend/`):** Zero-dependency Node.js 22+ HTTP service backed by `node:sqlite` (`WAL` mode + `migrations/001_initial_schema.sql`), `GET /v1/health`, `GET /v1/ready`, structured secret-redacting JSON logs (`logger.js`), and the Telegram Bot Gateway (`webhook` + `getUpdates` poller).
6. **Adaptive Material 3 UI:** Supports edge-to-edge rendering, Compact (`NavigationBar`), Medium/Expanded (`NavigationRail`) layouts, and both Light and Dark themes.

---

## 2. Android Package & Layer Structure (`app/src/main/java/com/tarms/app/`)

```text
com.tarms.app
├── TarmsApplication.kt                 # @HiltAndroidApp entry point
├── core/
│   ├── common/                         # AppResult, TimeProvider
│   ├── config/                         # Secure policy defaults (zero secrets)
│   └── diagnostics/                    # Real Android telemetry collector
├── domain/
│   ├── model/                          # Pairing, Consent, Audit, TelegramConnection, Connection, Device, Settings
│   ├── repository/                     # Repository interfaces (Pairing, Consent, AuditLog, Settings, TelegramConnection)
│   └── usecase/                        # ConnectTelegramBot, DisconnectTelegramBot, Pairing, Revoke, UpdateConsent use cases
├── security/
│   ├── audit/SecurityAuditLogger.kt    # Structured redacted security event logging interface
│   ├── consent/ConsentPolicy.kt        # Explicit consent gate & excluded-capabilities charter
│   ├── identity/DeviceIdentityManager.kt # AndroidKeyStore ECDSA P-256 device identity & signing
│   ├── pairing/PairingCodeGenerator.kt # SecureRandom single-use expiring pairing code generator
│   ├── validation/SecurityValidator.kt # HTTPS, token/Chat ID format, secret redaction & fail-closed checks
│   └── vault/
│       ├── DeviceAuthVault.kt          # Android Keystore AES-256-GCM device/session/refresh token vault
│       └── TelegramVault.kt            # Android Keystore AES-256-GCM bot credential vault
├── networking/
│   ├── api/                            # TarmsBackendApi (/v1/...) & TelegramBotApi (HTTPS-only)
│   ├── dto/                            # @Serializable network payloads
│   ├── interceptor/                    # HttpsEnforcementInterceptor & RedactingHttpLogger
│   ├── BackendCallHelper.kt            # Idempotent retry & structured HTTP error mapping
│   ├── TelegramVerificationService.kt  # Real getMe -> getChat -> sendChatAction / proxy verifier
│   └── TelegramGatewayContract.kt      # Backend session/diagnostics event forwarding contract
├── data/
│   ├── preferences/TarmsPreferencesDataSource.kt # Jetpack DataStore (non-secret metadata & prefs)
│   └── repository/                     # DefaultPairingRepository, DefaultTelegramConnectionRepository, DefaultTarmsRepositories
├── service/
│   ├── ScreenShareCoordinator.kt       # ScreenShareController + AndroidScreenShareController (MediaProjection)
│   └── ScreenShareForegroundService.kt # Visible FOREGROUND_SERVICE_MEDIA_PROJECTION service + notification Stop action
├── di/
│   └── AppModule.kt                    # Hilt dependency bindings
└── presentation/
    ├── MainActivity.kt                 # Edge-to-edge Compose host
    ├── navigation/                     # Type-safe @Serializable routes + adaptive scaffold
    ├── theme/                          # Midnight/Navy/Cyan M3 palette + Space Grotesk / Plus Jakarta Sans / JetBrains Mono
    ├── components/                     # Reusable HUD cards, status badges, state views
    └── screens/                        # 12 screens + dedicated ViewModels
```

---

## 3. Data Flow, Setup & Lifecycle

```text
[Compose Screen] ──(Intent/Event)──▶ [ViewModel (StateFlow)]
       ▲                                    │
       │                        [UseCases / SecurityValidator]
       │                                    │
  (Immutable UiState)              [Repository Interfaces]
       │                                    │
       └────────── [Keystore Vaults / DataStore / Diagnostics / Foreground Service / Retrofit HTTPS]
```

- **First-Launch & Returning Routing:** `SplashViewModel` calls `TelegramConnectionRepository.initializeFromStorage()`. When no valid Keystore-encrypted credentials exist (first launch, after disconnect, or after reinstall), the app opens `TarmsRoute.TelegramSetup` (**Connect Your Telegram Bot**). Once verified, subsequent launches skip setup and open `TarmsRoute.Dashboard` directly.
- **Consent -> Identity -> Pairing -> Scoped Session -> Diagnostics / Screen Share:**
  1. Device owner explicitly accepts the charter on `OnboardingScreen` or `PermissionsPrivacyScreen`.
  2. `PairingScreen` registers the device's Keystore ECDSA P-256 public key (`POST /v1/devices/register`), requests or generates a single-use pairing code (`POST /v1/pairing/initiate`), verifies via backend (`POST /v1/pairing/verify`), and exposes an explicit **Unpair Device** dialog (`POST /v1/devices/unpair`).
  3. `RemoteSessionScreen` opens a time-bounded session (`POST /v1/sessions`), executes heartbeat verification (`POST /v1/sessions/:id/heartbeat`), supports explicit short-lived token rotation (`POST /v1/sessions/refresh`), gates remote `/diagnostics` requests behind on-device **Approve / Deny**, and exposes user-prompted `MediaProjection` Guided Screen Share synchronized via `POST /v1/sessions/:id/screenshare`.
