# T.A.R.M.S. Android Setup & Build Guide

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Tagline:** Control. Connect. Manage.  
**Founder & Builder:** Shajeduzzaman Enan  
**Package:** `com.tarms.app` | **Min SDK:** 26 | **Target SDK:** 35 | **Compile SDK:** 36

---

## 1. Prerequisites

- JDK **21** (Temurin or OpenJDK 21)
- Android SDK with API 35/36 platforms and Build Tools installed (`ANDROID_SDK_ROOT` set)
- Gradle **8.13+** / `./gradlew` (Note: container build environments use `gradle` directly; standard developer/CI environments use `./gradlew`)

> **Important:** Do **not** commit `local.properties` or signing keystores to Git. Copy `.env.example` only for local/CI environment template reference.

---

## 2. Project Architecture (`app/src/main/java/com/tarms/app/`)

| Layer | Package | Responsibilities |
| :--- | :--- | :--- |
| Core & Diagnostics | `core/` | Clock abstraction (`TimeProvider`), `AppResult`, `AppConfig`, real hardware diagnostics (`AndroidDeviceDiagnosticsProvider`) |
| Data & Storage | `data/` | `TarmsPreferencesDataSource` (DataStore), `DefaultPairingRepository`, `DefaultTelegramConnectionRepository`, `DefaultTarmsRepositories` |
| DI | `di/` | `AppModule` (Hilt bindings, OkHttp HTTPS-only stack, Retrofit, `AndroidScreenShareController`) |
| Domain | `domain/` | Immutable domain models, repository contracts, use cases (`GeneratePairingCodeUseCase`, `VerifyPairingSessionUseCase`, `RevokeSessionUseCase`, `UpdateConsentUseCase`, `ConnectTelegramBotUseCase`, `DisconnectTelegramBotUseCase`) |
| Networking | `networking/` | `TarmsBackendApi`, `TelegramBotApi`, `HttpsEnforcementInterceptor`, `BackendCallHelper`, `TelegramVerificationService`, `DefaultTelegramGateway` |
| Security | `security/` | `AndroidKeystoreDeviceIdentityManager` (ECDSA P-256), `AndroidKeystoreTelegramVault`, `DeviceAuthVault`, `PairingCodeGenerator`, `SecurityValidator`, `ConsentPolicy` |
| Foreground Service | `service/` | `ScreenShareCoordinator`, `ScreenShareForegroundService` (`FOREGROUND_SERVICE_MEDIA_PROJECTION` with instant Stop action, zero disk capture) |
| Presentation | `presentation/` | Navigation Compose (`TarmsNavHost`), Material 3 theme (`TarmsTheme`), and 12 screens |

---

## 3. Build, Test & Lint Commands

```bash
# Run all JVM & Robolectric unit/UI tests
./gradlew :app:testDebugUnitTest --stacktrace

# Build Debug APK
./gradlew :app:assembleDebug --stacktrace

# Run Android Lint
./gradlew :app:lintDebug --stacktrace

# Build minified Release APK (unsigned unless release signing config supplied)
./gradlew :app:assembleRelease --stacktrace
```

*(In headless cloud build containers without `./gradlew`, substitute `gradle` for `./gradlew`.)*

---

## 4. In-App Configuration Flow

1. Launch **T.A.R.M.S.** (`SplashScreen`).
2. Complete **Connect Your Telegram Bot** (`TelegramSetupScreen`) using a verified bot token from `@BotFather` and numeric Telegram Chat ID (direct HTTPS mode or optional HTTPS backend proxy).
3. Review **Permissions & Privacy** and accept the explicit owner consent policy.
4. Open **Connection Status** (`Settings -> HTTPS Backend & Connection`), enter your `https://` backend URL, save, and tap **Check Health** (`GET /v1/health`).
5. Open **Device Pairing**, register the Keystore ECDSA identity, generate a 5-minute single-use code, verify it with the backend, and manage scoped sessions in **Support Session**.
