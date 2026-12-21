# T.A.R.M.S. — Phase 5 Repository Baseline Audit

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan  
**Audit Date:** 2026-12-21  

## 1. Snapshot & Tooling Reality

| Item | Verified Value |
|---|---|
| `.git` directory | **Absent** in container snapshot (`fatal: not a git repository`) — remote HEAD `773d3dfe98cc0a0edf68352693e856bb3ec74975` could not be re-verified locally |
| Tree entries (excl. `.gradle`, `app/build`, `backend/node_modules`, `.git`) | `342` |
| Gradle Wrapper | `9.3.1` (`gradle-9.3.1-bin.zip`) |
| Android Gradle Plugin | `9.0.1` |
| Kotlin | `2.4.21` |
| KSP | `2.3.14` |
| Hilt | `2.60.1` |
| ML Kit Language ID | `17.0.6` |
| Robolectric | `4.14.1` |
| App Java Compatibility | source `17` / target `17` |
| CI JDK Version | `21` (`temurin`) |
| Workflows in `.github/workflows/` | `android-ci.yml` (`153` lines), `codeql.yml` (`94` lines), `dependency-graph.yml` (`45` lines) |
| Scripts in `scripts/` | `check-build-versions.sh`, `generate_asset_inventory.py`, `train_banglish_lid.py`, `artifacts/banglish_model_v2.json` |

## 2. Pre-Phase-5 Defects Confirmed

1. **Duplicate / Divergent Command Translation Paths**:
   - Authoritative direct-Telegram path: `TarmsApplication` → `TelegramCommandPoller` → `CommandPipeline` → `LocalNaturalLanguageCommandTranslator`.
   - Secondary path: `CommandIntelligenceViewModel` → `TelegramCommandCoordinator` (manual poll button + backend-delivered commands) and `AndroidActionDispatcher` → `OnDeviceAiCommandTranslator`, which previously defaulted to `NoOpSemanticCommandScorer`.
2. **Build-time Telegram Secrets in APK `BuildConfig`**:
   - `AppConfig` and `AppConfig.resolveConfiguredTelegramSecret(...)` previously defaulted to `BuildConfig.TELEGRAM_*` values injected by the Secrets Gradle Plugin.
3. **Colloquial Banglish Gaps**:
   - `CommandTranslator` lacked `"jalai"`, `"barai"`, `"komai"`, and `"amar"`.
   - `parseSearchAppsAction` did not filter `DEVICE_WORDS` or Bengali locative particles (`"e"`, `"te"`, `"এ"`, `"তে"`), causing `"amar phone e app ta search koro"` to return `SearchApps(appQuery="phone e")` instead of prompting clarification.
4. **Cloud Fallback Over-Triggering Bug (discovered during Phase 5 test run)**:
   - `CommandUnderstandingResult.fromLanguageAndTranslation(...)` unconditionally OR-ed `needsCloudFallback` with `languageResult?.needsCloudFallback == true`, overriding high-confidence offline parses.
5. **Translation Source Telemetry Drift (discovered during Phase 5 test run)**:
   - Passing `understanding.parserSource` directly in `CommandPipeline` exposed the default `"local-deterministic-v3"` label instead of the established `"offline-hybrid-v4"` contract expected by `Phase4MlKitAndPipelineRobolectricTest`.
6. **WebRTC Live Video Limitation**:
   - `ScreenShareForegroundService` handles `MediaProjection` consent + ongoing foreground notification with Stop control, but there is **no** `VirtualDisplay`, video encoder, or native WebRTC dependency in `app/build.gradle.kts`. `WebRtcSignalingClient.buildSignalingOfferSdp(...)` generates a static/synthetic SDP (`c=IN IP4 0.0.0.0`).
7. **Cloud Runtime Opt-In UI Absent**:
   - `AppModule.provideCloudIntelligenceConfig()` keeps cloud intelligence disabled (`enabled = false`); no user-facing cloud provider configuration UI exists yet.
8. **Dataset Gap**:
   - `banglish-ngram-lr-v2` is trained on `541` deduplicated starter samples (`scripts/artifacts/banglish_model_v2.json`), **not** the external Dakshina dataset.

## 3. Preserved Working Baseline

- Play-Policy-compliant `<queries>` and `allowBackup="false"`, `usesCleartextTraffic="false"` in `AndroidManifest.xml`.
- Encrypted Android Keystore credential storage for user-entered Telegram Bot Token + Chat ID.
- Backend Node.js 22.13+ SQLite server (`18/18` integration tests passing).
- Phase 4 ML Kit `17.0.6` + `banglish-ngram-lr-v2` (`35 KB` Kotlin weights) offline hybrid LID pipeline.
- Owner Chat ID gate executed before LID, translator, or cloud fallback.
