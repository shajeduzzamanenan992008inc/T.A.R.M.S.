# T.A.R.M.S. — Telegram Regression Test Report

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## Verified Test Runs (Exact Results)

| Suite / Command | Result | Scope |
|---|---|---|
| `compile_applet` | **BUILD SUCCEEDED** | Full Android compilation |
| `bash scripts/check-build-versions.sh` | **PASSED** | Gradle 9.3.1, AGP, JDK 21, and `android-ci.yml` alignment |
| `node --test backend/test/*.test.js` | **20/20 passed** (0 failed) | Backend gateway, webhook security, `initData` HMAC-SHA256 verifier, rate limiting, uninstall flow, WebRTC signaling |
| `node mini-app/verify.mjs` | **PASS** (`assets=2`) | Mini App JS syntax, CSP, local asset integrity, no `innerHTML`, no bot tokens, reduced-motion & 48px targets |
| Targeted Telegram Android Suites (10 suites) | **73/73 passed** (0 failed, 0 skipped) | `TelegramBrandingIntegrationTest` (**12/12**), `TelegramCommandPollerTest` (8/8), `TelegramSecurityHardeningTest` (4/4), `TelegramUltraExperienceTest` (7/7), `TelegramVoiceCommandReceiverTest` (6/6), `TelegramGatewayContractTest` (3/3), `TelegramVerificationServiceTest` (9/9), `TelegramValidationAndVaultTest` (5/5), `TelegramConnectionRepositoryTest` (11/11), `TelegramConnectionRobolectricTest` (8/8) |
| Workflow hygiene & secret scan | **PASS / CLEAN** | Zero tabs, zero stale `nexora`/`ubuntu-26.04` references in `.github/workflows/*.yml`; `SECRET_SCAN_CLEAN` |

## Scenarios Covered by `TelegramBrandingIntegrationTest` (MOCKED API)

1. Official brand constants (`T.A.R.M.S. \| AI Control System`, description, short description) and menu callback wiring (`ui:history`, etc.).
2. `officialBotCommands()` matches real handlers in `TelegramCommandPoller`.
3. `applyAndVerifyOfficialIdentity()` updates all 4 text/command Bot API fields and verifies each via read-back (`BrandingSyncStatus.SUCCESS`).
4. Missing avatar bytes in headless 3-arg test constructor and Mini App report `OWNER_ACTION_REQUIRED` (no fake success).
5. Read-back mismatch and HTTP 429 error classification without exposing Bot Token.
6. Concurrent duplicate branding sync prevention via `syncMutex`.
7. `sendWelcomeExperience()` photo-failure HTML fallback and per-session duplicate suppression.
8. Duplicate `/start` update ID deduplication.
9. `TelegramSetupViewModel` post-connect branding + welcome invocation preserving connection on HTTP 500 branding error.
10. `setMyProfilePhoto` uploads official Bot API 9.4 `InputProfilePhotoStatic` (`{"type":"static","photo":"attach://avatar"}` + `image/jpeg` `tarms-logo.jpg`) and verifies presence via `getUserProfilePhotos`.
11. `setMyProfilePhoto` HTTP 404 / method-not-found reports `NOT_SUPPORTED_BY_BOT_API` honestly with `/setuserpic` fallback.
12. `setMyProfilePhoto` HTTP 429 reports `FAILED` with redacted token.
13. `setMyProfilePhoto` recovers cleanly on retry after HTTP 500 failure.
14. `setMyProfilePhoto` rejects empty avatar payload without hitting upload endpoint.

## Clear Environment Demarcation

- **Verified via Mocked API / Local JVM / Robolectric:** All checks listed above.
- **NOT verified live inside this environment:** Live Telegram Bot API requests (including live `setMyProfilePhoto` on Bot API 9.4+), real Android device/emulator testing, and public HTTPS Mini App hosting (`OWNER_ACTION_REQUIRED`).
