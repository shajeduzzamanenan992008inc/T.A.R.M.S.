# File Implementation Matrix — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package:** `com.tarms.app`

---

## 1. Android Application (`app/src/main/java/com/tarms/app/`)

| File | Layer | Implementation Status | Verified Purpose |
| :--- | :--- | :--- | :--- |
| `TarmsApplication.kt` | App Root | Complete | `@HiltAndroidApp` DI entry point |
| `core/common/AppResult.kt` | Core | Complete | Sealed typed result (`Success` / `Failure` with error code & detail) |
| `core/common/TimeProvider.kt` | Core | Complete | Injectable wall/monotonic clock abstraction (`SystemTimeProvider`) |
| `core/config/AppConfig.kt` | Core | Complete | Secure defaults (`https://`, 5m pairing TTL, 20s heartbeat interval, zero secrets) |
| `core/diagnostics/DeviceDiagnosticsProvider.kt` | Core | Complete | Live OS/hardware/RAM/storage/battery/connectivity telemetry via public Android APIs |
| `data/preferences/TarmsPreferencesDataSource.kt` | Data | Complete | Jetpack DataStore storage for non-secret settings, consent, audit logs, registration summary |
| `data/repository/DefaultPairingRepository.kt` | Data | Complete | Device registration, pairing initiate/verify, unpair, session open/heartbeat/refresh/revoke, clock-skew check, diagnostic approval/upload, screen-share sync |
| `data/repository/DefaultTelegramConnectionRepository.kt` | Data | Complete | Epoch-gated concurrency, Keystore atomic rollback, proxy/direct verify, idempotent disconnect |
| `data/repository/DefaultTarmsRepositories.kt` | Data | Complete | `DefaultConsentRepository`, `DefaultAuditLogRepository` (redacted), `DefaultSettingsRepository` |
| `di/AppModule.kt` | DI | Complete | Hilt singletons: OkHttp, Retrofit (`TarmsBackendApi`, `TelegramBotApi`), Vaults, DataStore, Controllers |
| `domain/model/*` (7 files) | Domain | Complete | `AppSettings`, `AuditLogEntry`, `ConnectionHealth`, `ConsentRecord`, `DeviceSnapshot`, `PairingSession`, `TelegramConnection` |
| `domain/repository/TarmsRepositories.kt` | Domain | Complete | Repository interfaces across Consent, Pairing, Audit, Settings, TelegramConnection |
| `domain/usecase/*` (6 files) | Domain | Complete | `ConnectTelegramBot`, `DisconnectTelegramBot`, `GeneratePairingCode`, `RevokeSession`, `UpdateConsent`, `VerifyPairingSession` |
| `networking/api/TarmsBackendApi.kt` | Network | Complete | Versioned `/v1/...` Retrofit contract (register, pairing, auth, session, refresh, heartbeat, revoke, unpair, diagnostics, screenshare, audit, telegram proxy) |
| `networking/api/TelegramBotApi.kt` | Network | Complete | Direct HTTPS Bot API interface (`getMe`, `getChat`, `sendChatAction`, `sendMessage`) |
| `networking/dto/*` (2 files) | Network | Complete | `@Serializable` Kotlinx request/response DTOs (`PairingDtos.kt`, `TelegramDtos.kt`) |
| `networking/interceptor/*` (2 files) | Network | Complete | `HttpsEnforcementInterceptor` & `RedactingHttpLogger` |
| `networking/BackendCallHelper.kt` | Network | Complete | Structured HTTP/network error handling & bounded idempotent retries |
| `networking/DefaultTelegramGateway.kt` | Network | Complete | Authorized gateway event & consented diagnostic summary forwarding |
| `networking/TelegramGatewayContract.kt` | Network | Complete | Gateway abstraction decoupling repository from transport |
| `networking/TelegramVerificationService.kt` | Network | Complete | Real HTTPS `getMe -> getChat -> sendChatAction` & proxy `/v1/telegram/*` verifier |
| `security/audit/SecurityAuditLogger.kt` | Security | Complete | Redacted audit trail logging contract |
| `security/consent/ConsentPolicy.kt` | Security | Complete | Charter clauses & permanent exclusion disclosures |
| `security/identity/DeviceIdentityManager.kt` | Security | Complete | `AndroidKeyStore` ECDSA P-256 identity, SPKI export, SHA-256 fingerprint, payload signing |
| `security/pairing/PairingCodeGenerator.kt` | Security | Complete | `SecureRandom` unambiguous single-use 8-char code generator |
| `security/validation/SecurityValidator.kt` | Security | Complete | HTTPS URL checks, token/Chat ID regex validation, fail-closed `evaluateSessionAccess`, secret redaction |
| `security/vault/DeviceAuthVault.kt` | Security | Complete | Android Keystore AES-256-GCM encrypted device/session/refresh token storage |
| `security/vault/TelegramVault.kt` | Security | Complete | Android Keystore AES-256-GCM encrypted Telegram bot/proxy credential storage |
| `service/ScreenShareCoordinator.kt` | Service | Complete | User-prompted `MediaProjectionManager` controller + `NoOpScreenShareController` |
| `service/ScreenShareForegroundService.kt` | Service | Complete | Non-dismissible `FOREGROUND_SERVICE_MEDIA_PROJECTION` foreground service with Stop action |
| `presentation/MainActivity.kt` | UI | Complete | Edge-to-edge host, dynamic/custom theme integration, window size class handling |
| `presentation/navigation/*` (2 files) | UI | Complete | Type-safe `TarmsRoute` + `TarmsNavHost` adaptive `NavigationBar`/`NavigationRail` |
| `presentation/theme/*` (4 files) | UI | Complete | Material 3 theme, custom color scheme, bundled Space Grotesk / Plus Jakarta Sans / JetBrains Mono typography |
| `presentation/components/TarmsComponents.kt` | UI | Complete | HUD cards, status chips, error/empty states |
| `presentation/screens/*` (23 files) | UI | Complete | All 12 screens (`Splash`, `TelegramSetup`, `Onboarding`, `Dashboard`, `DeviceInfo`, `Pairing`, `RemoteSession`, `PermissionsPrivacy`, `ConnectionStatus`, `AuditLogs`, `Settings`, `About`) + 11 ViewModels |

---

## 2. Backend Service (`backend/`)

| File | Role | Implementation Status | Verified Purpose |
| :--- | :--- | :--- | :--- |
| `migrations/001_initial_schema.sql` | Schema | Complete | 10 relational SQLite tables, foreign keys, `CHECK` constraints, indexes |
| `src/db.js` | DB Engine | Complete | `node:sqlite` initialization (`WAL`, `foreign_keys = ON`, `busy_timeout = 5000`), transactional migrations, integrity check |
| `src/store.js` | Persistence | Complete | `SqliteStore` primary persistent store + legacy JSON auto-migration + `FileBackedStore` compat export |
| `src/logger.js` | Observability | Complete | Structured JSON logger redacting bot tokens, Bearer tokens, and Chat IDs |
| `src/config.js` | Config | Complete | Environment config loader (`TARMS_DB_FILE`, `TARMS_LOG_LEVEL`, secrets, rate limits) |
| `src/security.js` | Crypto/Auth | Complete | SPKI ECDSA verification, `SHA256` challenge hashing, AES-256-GCM bot token sealing, timing-safe secret comparison |
| `src/telegramGateway.js` | Gateway | Complete | Telegram webhook secret validation, persistent `update_id` replay deduplication, rate limiter, allowlisted commands, optional poller |
| `src/app.js` | HTTP Router | Complete | Full `/v1/...` HTTP server, security headers, `GET /v1/ready`, request IDs, idempotency cache |
| `src/server.js` | Entrypoint | Complete | Server bootstrap + graceful SIGINT/SIGTERM SQLite shutdown |
| `test/backend.test.js` & `test/database.test.js` | Tests | Complete | Full HTTP API, gateway, SQLite persistence, restart replay guard, and redaction integration tests (`4/4` passing) |

---

## 3. Read-Only Legacy Reference Archive (Untouched)

- `jadx-report.json`, `resources/`, `sources/`, `smali/` — Preserved strictly read-only for repository history/audit traceability; excluded from Android/backend builds and git status verified clean.
