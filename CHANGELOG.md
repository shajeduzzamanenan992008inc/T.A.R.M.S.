# Changelog — T.A.R.M.S.

All notable changes to **T.A.R.M.S.** (`com.tarms.app`) are documented in this file.

## [1.0.0] — 2026-12-23

### Added
- **24/7 Continuous Telegram Availability:** Removed artificial daily time windows and arbitrary polling shutdown limits from `TelegramCommandPoller` while preserving legitimate HTTP timeouts, Telegram `429 retry_after` handling, exponential backoff with jitter, deduplication, and persistent pending-reply recovery.
- **Intelligent Telegram Command Center:** Four-step command lifecycle (`COMMAND_RECEIVED → COMMAND_PROCESSING → EXECUTING → FINAL_RESULT`), adaptive menus, health monitoring states (`ONLINE`, `CONNECTING`, `RECONNECTING`, `OFFLINE`, `DEGRADED`, `RECOVERING`), voice command feedback through the shared `CommandPipeline`, and English / Bangla / Banglish localization.
- **Release & Play Store Documentation:** Added root [`PRIVACY_POLICY.md`](./PRIVACY_POLICY.md), updated [`SECURITY.md`](./SECURITY.md) for `1.0.x`, added [`docs/release/PLAY-STORE-LISTING.md`](./docs/release/PLAY-STORE-LISTING.md), updated [`docs/release/RELEASE-GUIDE.md`](./docs/release/RELEASE-GUIDE.md), and added [`docs/release/GITHUB-PUBLIC-RELEASE-FINAL.md`](./docs/release/GITHUB-PUBLIC-RELEASE-FINAL.md).

### Fixed
- **Release APK/AAB R8 & Resource Shrinking:** Added `-dontoptimize` and comprehensive keep rules in `app/proguard-rules.pro` (resolving AGP `9.0.1` + Kotlin `2.4.21` metadata shrinking issues), created `app/src/main/res/raw/keep.xml` to preserve bundled Telegram welcome/avatar media and original brand drawables, and ensured release builds retain full runtime parity with debug builds.
- **Release CI Verification Gate:** Updated `.github/workflows/android-release.yml` to use `ANDROID_UPLOAD_*` repository secrets, enforce `16 KB` `zipalign` + `apksigner` checks, and verify DEX presence plus exact SHA-256 hashes of required Telegram media assets inside release APK/AAB artifacts.
- **Repository Hygiene:** Expanded `.gitignore` to exclude backend SQLite runtime databases, local `.build-outputs/`, checksum outputs, and additional private key file extensions (`*.pem`, `*.p12`, `*.key`).

### Security
- Verified `android:allowBackup="false"`, `android:fullBackupContent="false"`, `android:usesCleartextTraffic="false"`, hardware-backed Keystore/AES-256-GCM secret storage, scoped `FileProvider` paths, disabled accessibility window content reading (`canRetrieveWindowContent="false"`), `<force-lock />`-only Device Admin, and clean repository secret & Play policy code scans.
