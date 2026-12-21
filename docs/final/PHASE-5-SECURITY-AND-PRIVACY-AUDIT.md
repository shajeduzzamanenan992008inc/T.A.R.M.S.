# T.A.R.M.S. — Phase 5 Security and Privacy Audit

## 1. Credential & BuildConfig Hardening

| Check | Status | Evidence |
|---|---|---|
| No production Telegram Bot Token in `BuildConfig` | **PASS** | `app/build.gradle.kts` `secrets {}` now explicitly ignores `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`, and `TELEGRAM_ALLOWED_CHAT_IDS`. Verified `BUILDCONFIG_ZERO_TELEGRAM_FIELDS` across `app/build/generated/source/buildConfig/`. |
| No `BuildConfig.TELEGRAM_*` references in app source | **PASS** | `AppConfig.kt` defaults set to `""`. Verified `NO_BUILDCONFIG_TELEGRAM_REFS` in `app/src/`. |
| User-entered credential flow preserved | **PASS** | Encrypted Android Keystore storage for owner-entered Bot Token & Chat ID remains intact and tested (`AppConfigSecretTest`). |
| Repository secret scan | **PASS** | `grep -rnIE` across `app/src/main`, `backend/src`, `scripts/`, `docs/`, `.github`, `README.md` returned `SECRET_SCAN_CLEAN`. |
| `.env.example` placeholder hygiene | **PASS** | Contains only placeholders (`YOUR_TELEGRAM_BOT_TOKEN`, `YOUR_TELEGRAM_CHAT_ID`, `YOUR_TELEGRAM_ALLOWED_CHAT_IDS`). |

## 2. Authorization & Privacy Boundary

- **Owner Auth Gate Ordering**: In `CommandPipeline.process(...)`, `validator.authorizeSender(...)` executes **strictly before** `languageIdentifier.identify(...)`, `translator.translateWithLanguage(...)`, and optional cloud fallback. Verified by `Phase5UnifiedEngineTest` (unauthorized sender causes `0` cloud calls and `CANCELLED` status).
- **Replay Protection**: Processed `commandId` and `telegramUpdateId` deduplicated in `CommandValidator`.
- **Cloud Disabled by Default**: `AppModule.provideCloudIntelligenceConfig()` returns `enabled = false`. Zero private phone data leaves the device during normal operation.
- **Ambiguous / Prohibited Never Sent to Cloud**: `shouldInvokeCloudFallback(...)` explicitly returns `false` for `CommandAction.Prohibited` and `CommandAction.Ambiguous`, even if a cloud provider is enabled.
- **Strict Local Action Validation**: Every command — offline or cloud — passes through `CommandValidator.validateAction(...)`.
- **Lexical Scorer Safety (`HybridLexicalSemanticScorer`)**: Blocks parameter-requiring schemas and destructive/high-risk IDs (`UNINSTALL`, `LOCK`, `BACKUP`, `ZIP`, `FILE`, `DELETE`, `REMOVE`, `SWIPE`, `TAP`, `INPUT_TEXT`, `ELEMENT`, `DISCONNECT`).
- **Manifest Hardening**: `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, Play-Policy-compliant `<queries>` (no broad `QUERY_ALL_PACKAGES` / storage permissions).
- **Log Redaction**: `securityValidator.redactSecrets(...)` and `securityValidator.maskChatId(...)` applied to execution records and Telegram replies; backend structured logger redacts tokens and bearer secrets (verified in backend test #18).

## 3. Remaining Security / Privacy Risks

1. **Unsigned Release APK**: `app/build/outputs/apk/release/app-release-unsigned.apk` must be signed with a protected production release keystore prior to distribution.
2. **R8 Kotlin Metadata Warnings (`47`)**: Test the R8-minified APK on real devices to ensure no reflection/serialization regression occurs for `kotlinx.serialization` or Hilt components.
3. **Cloud Opt-In UX Missing**: Any future runtime enablement of cloud intelligence must include explicit user consent, provider/key entry stored in Keystore, HTTPS-only enforcement, and rate limiting.
4. **No Git History Audit**: `.git` is absent in this snapshot, so historical commits prior to this workspace cannot be scanned for previously leaked secrets.
