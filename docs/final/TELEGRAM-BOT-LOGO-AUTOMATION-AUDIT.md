# T.A.R.M.S. — Zero-Manual Bot Logo Automation Audit (Bot API 9.4)

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Scope:** Official Telegram Bot API investigation, automatic profile photo upload integration, fallback handling, tests, and GitHub Actions workflow upgrades.

## 1. Official Telegram Bot API Investigation Result

**Finding:** **`setMyProfilePhoto` OFFICIALLY EXISTS.**

- **Introduced in:** **Telegram Bot API 9.4** (February 9, 2026), documented on `core.telegram.org/bots/api` (companion method: `removeMyProfilePhoto`).
- **Endpoint:** `POST https://api.telegram.org/bot<TOKEN>/setMyProfilePhoto` (`multipart/form-data`).
- **Required Parameter:** `photo` — `InputProfilePhoto` object.
  - Static logo uses **`InputProfilePhotoStatic`**: `{"type":"static","photo":"attach://avatar"}` paired with multipart part `avatar`.
  - **Format requirement:** Static uploads must be **JPG / JPEG** (`image/jpeg`) and uploaded as a fresh file (profile photos cannot reuse old `file_id` values).
- **Presence Read-Back:** `GET /getUserProfilePhotos?user_id=<botId>&limit=1` confirms `total_count >= 1` after upload (exact byte equality is not expected because Telegram recompresses avatars server-side).
- **Zero prohibited workarounds used:** No BotFather private endpoints, no browser automation, no MTProto user accounts, and no credential sharing.

## 2. Asset Pipeline & Integrity

| File | Format / Dimensions | Size | SHA-256 | Role |
|---|---|---|---|---|
| `assets/logo.png` | PNG `1024 × 1024` sRGB | `598,848 bytes` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Official master source (preserved byte-for-byte) |
| `app/src/main/res/drawable-nodpi/tarms_original_logo.png` | PNG `1024 × 1024` sRGB | `598,848 bytes` | `f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a` | Android UI original logo copy (byte-for-byte identical) |
| `app/src/main/res/raw/tarms_bot_avatar.jpg` | JPEG `640 × 640` sRGB | `112,642 bytes` | `fe73c5946b3e4ccda55ab293cd112a600761fbc78731f83a93120c4b5087df33` | Separate JPEG derivative required by Bot API 9.4 `InputProfilePhotoStatic` (`#050711` backdrop, quality 92) |

## 3. Architecture, Non-Destructive Retry & Honest Capability Handling

Reuses the single existing branding pipeline (`TelegramBotApi` → `TelegramBotIdentityService` → `TelegramSetupViewModel` → `TelegramSetupScreen`):

- **`TelegramBotApi.kt`:** Added `@Multipart @POST setMyProfilePhoto(...)` and `@GET getUserProfilePhotos(...)`.
- **`TelegramDtos.kt`:** Added `UserProfilePhotosDto` (`total_count`).
- **`TARMSBrandSystem.kt`:** Registered `originalLogoRes`, `telegramBotAvatarRes`, `BOT_AVATAR_FILENAME = "tarms-logo.jpg"`, `BOT_AVATAR_MIME = "image/jpeg"`, `ORIGINAL_LOGO_SHA256`, and `BOT_AVATAR_DERIVATIVE_SHA256`.
- **`TelegramBotIdentityService.kt`:**
  - Injected `@ApplicationContext` while keeping the backwards-compatible 3-arg constructor for unit tests.
  - `applyAndVerifyOfficialIdentity()` defaults to `updateProfilePhoto = true`.
  - Legacy `applyOfficialIdentity()` defaults to `updateProfilePhoto = false` for backwards compatibility with `TelegramUltraExperienceTest`.
  - **Non-destructive single-item retry:** When selective flags skip fields (`updateName = false`, etc.), existing `BrandingItemResult` entries in `reportFlow.value` are preserved instead of reset to `NOT_RUN`.
  - **`TelegramSetupViewModel.retryBrandingItem(itemKey)` & `TelegramSetupScreen`:** Exposed accessible `48.dp` `Retry <item>` `TextButton` (`testTag("branding_retry_${item.key}")`) on `FAILED` items (excluding `welcome` and `mini_app`).
  - **Honest status classification:**
    - `BrandingSyncStatus.SUCCESS`: HTTP 200 `ok=true` (and `getUserProfilePhotos` confirmed `total_count >= 1`, or honestly notes if read-back was unavailable).
    - `BrandingSyncStatus.NOT_SUPPORTED_BY_BOT_API`: HTTP 404 or error message indicating method unavailable/unsupported on an older/self-hosted Bot API server (< 9.4), directing owner to `@BotFather -> /setuserpic` with `assets/logo.png`.
    - `BrandingSyncStatus.FAILED`: Empty/oversized (> 10 MB) payload, HTTP 401/403/429/5xx, timeout, or network failure — always redacted through `SecurityValidator.redactSecrets()`, never disconnecting a valid bot session.
    - `BrandingSyncStatus.OWNER_ACTION_REQUIRED`: Only when runtime has no bundled avatar derivative available (e.g., headless 3-arg unit test constructor without `customBotAvatarLoaderForTest`).

## 4. GitHub Actions Workflow Upgrades (`.github/workflows/`)

| Workflow | Changes Applied |
|---|---|
| `android-ci.yml` | Added `persist-credentials: false`, `node mini-app/verify.mjs`, `bash scripts/check-build-versions.sh`, expanded secret scan to `mini-app/`, SHA-256 APK summary, and 14-day artifact retention while preserving JDK 21 / Gradle 9.3.1 alignment. |
| `android-emulator-e2e.yml` | Rewritten for T.A.R.M.S. (`com.tarms.app/.presentation.MainActivity`); removed all stale `com.omega.nexora`, Firebase emulator, and synthetic SMS references; uses standard `@v4` / `reactivecircus/android-emulator-runner@v2` actions and token-redacted logcat crash checks. |
| `android-release.yml` | Rewritten for T.A.R.M.S. (`com.tarms.app`) on `ubuntu-latest`; uses exact `TARMS_RELEASE_*` signing env vars and `:app:verifyReleaseSigningConfig -PrequireSignedRelease=true`, runs backend + Mini App + unit tests, supports `signed_release` and `test_apk` modes, SHA-256 checks, shred cleanup, and draft GitHub Releases. |
| `codeql.yml` | Added `workflow_dispatch`, `concurrency`, `timeout-minutes: 30`, and `persist-credentials: false` across all 4 repo languages (`actions`, `java-kotlin`, `javascript-typescript`, `python`). |
| `dependency-graph.yml` | Added `persist-credentials: false`. |

## 5. Verification Summary

- **`compile_applet`:** Build succeeded.
- **11 Telegram & Original Asset Integrity Android test suites:** **78/78 passed** (0 failed, 0 skipped), including:
  - `TelegramBrandingIntegrationTest`: **12/12**
  - `OriginalAssetAndBrandingIntegrityTest`: **5/5** (SHA-256 preservation, valid JPEG derivative header, API length limits, EN/BN/Banglish welcome & callback integrity, non-destructive single-item profile photo retry)
- **Backend (`npm run check && npm test`):** **20/20 passed**.
- **Mini App (`node mini-app/verify.mjs`):** **`MINI_APP_VERIFY_PASS (assets=2, originals_sha256=VERIFIED)`**.
- **Secret scan:** **`SECRET_SCAN_CLEAN`**.

## 6. Remaining Owner / Live Boundaries

- Live Telegram Bot API verification of `setMyProfilePhoto` requires connecting a real Bot Token on a Bot API 9.4+ server (`OWNER_ACTION_REQUIRED` — no live API calls were executed here).
- Mini App HTTPS hosting and `@BotFather -> /setmenubutton` remain `OWNER_ACTION_REQUIRED`.
- Git commits/pushes and BotFather changes remain `SKIPPED_BY_OWNER`.
