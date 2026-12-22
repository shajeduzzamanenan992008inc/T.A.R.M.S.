# T.A.R.M.S. — Master Existing Feature Inventory

**Founder & Builder:** Shajeduzzaman Enan  
**Inventory Count:** `34` existing feature families verified on disk prior to Phases B–J additions.  
**Preserved Count:** `34 / 34` (`0` removed, `0` disabled).

| # | Feature | Primary Source / Entry Point | Dependencies | Status | Existing Tests | Regression Risk |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Direct Telegram Bot Polling | `command/TelegramCommandPoller.kt` | `TelegramBotApi`, `TelegramCredentialVault`, `CommandPipeline` | `EXISTING_AND_PRESERVED` | `TelegramUltraExperienceTest`, `TelegramVoiceCommandReceiverTest` | High (polling offset/auth) |
| 2 | Telegram Inline Command Center | `command/TelegramMessageTemplates.kt` | `TARMSBrandSystem`, `TelegramBotApi` | `EXISTING_AND_PRESERVED` | `TelegramUltraExperienceTest` | Medium |
| 3 | Telegram Bot Identity Service | `command/TelegramBotIdentityService.kt` | `TelegramBotApi`, `SecurityValidator` | `EXISTING_AND_PRESERVED` | `TelegramUltraExperienceTest` | Low |
| 4 | Telegram Voice & Audio Receiver | `command/TelegramVoiceCommandReceiver.kt` | `TelegramBotApi`, `OkHttp`, `Json`, `SecurityValidator` | `EXISTING_AND_PRESERVED` | `TelegramVoiceCommandReceiverTest` | Medium (auth/size limits) |
| 5 | Authoritative Command Pipeline | `command/CommandPipeline.kt` | `CommandTranslator`, `CommandValidator`, `AndroidActionExecutor` | `EXISTING_AND_PRESERVED` | `CommandTranslatorAndPipelineTest`, `MasterCommandEngineTest` | High |
| 6 | Multilingual Local NL Translator | `command/CommandTranslator.kt` | `HybridSpellingCorrector`, `CommandIntentSchema` | `EXISTING_AND_PRESERVED` | `CommandTranslatorAndPipelineTest`, `DeviceModesCommandTest`, `OpenAppAndSearchTest`, `LinksMediaAndSocialCommandTest` | High (rule ordering) |
| 7 | Fail-Closed Command Validator | `command/CommandValidator.kt` | `SecurityValidator` | `EXISTING_AND_PRESERVED` | `CommandTranslatorAndPipelineTest`, `OpenAppAndSearchTest`, `LinksMediaAndSocialCommandTest` | High |
| 8 | Android Action Executor | `command/AndroidActionExecutor.kt` | `TarmsAccessibilityService`, `DeviceModeController`, `PhoneCallController`, `PackageManager` | `EXISTING_AND_PRESERVED` | `MasterCommandExecutorRobolectricTest`, `PermissionAndExecutorRobolectricTest` | High |
| 9 | All Android Device Modes | `control/controllers/DeviceModeController.kt` | `AudioManager`, `NotificationManager`, `PowerManager`, `Settings` | `EXISTING_AND_PRESERVED` | `DeviceModesCommandTest` | Medium |
| 10 | Universal Open-App & Search | `command/AndroidActionExecutor.kt` (`openAppAndSearch`) | `Intent`, `ClipboardManager`, `AppInventoryProvider` | `EXISTING_AND_PRESERVED` | `OpenAppAndSearchTest` | Low |
| 11 | Safe Link Execution (`OpenUrl`) | `command/AndroidActionExecutor.kt` (`openUrl`) | `Intent.ACTION_VIEW`, `java.net.URI` | `EXISTING_AND_PRESERVED` | `LinksMediaAndSocialCommandTest` | Medium (scheme safety) |
| 12 | Video & Reels Playback Control | `command/AndroidActionExecutor.kt` (`executeMediaControl`) | `AudioManager.dispatchMediaKeyEvent`, `TarmsAccessibilityService` | `EXISTING_AND_PRESERVED` | `LinksMediaAndSocialCommandTest` | Low |
| 13 | Assisted Social Channel Handoff | `command/AndroidActionExecutor.kt` (`executeSocialPlatformAction`) | `ClipboardManager`, `openUrl` | `EXISTING_AND_PRESERVED` | `LinksMediaAndSocialCommandTest` | Low |
| 14 | Phone Call & Call End | `control/controllers/PhoneCallController.kt` | `TelecomManager`, `CALL_PHONE`, `ANSWER_PHONE_CALLS` | `EXISTING_AND_PRESERVED` | Existing command tests | Medium |
| 15 | Package Install/Uninstall Tracker | `command/PackageInstallOutcomeTracker.kt` | `BroadcastReceiver`, `TelegramCommandPoller` | `EXISTING_AND_PRESERVED` | Existing command tests | Low |
| 16 | Accessibility Remote Gestures | `control/TarmsAccessibilityService.kt` | `AccessibilityService` (`canRetrieveWindowContent=false`) | `EXISTING_AND_PRESERVED` | `MasterCommandExecutorRobolectricTest` | High (OS service) |
| 17 | Device Admin Lock | `control/TarmsDeviceAdminReceiver.kt` | `DevicePolicyManager` | `EXISTING_AND_PRESERVED` | Existing permission tests | Low |
| 18 | Guided Screen Sharing | `service/ScreenShareController.kt` | `MediaProjection`, foreground service | `EXISTING_AND_PRESERVED` | Existing screen share tests | Medium |
| 19 | Secondary Delivery Coordinator | `control/delivery/TelegramCommandCoordinator.kt` | `AndroidActionDispatcher`, `CommandExecutionLedger` | `EXISTING_AND_PRESERVED` | `ActionControllersAndDispatcherRobolectricTest` | Medium (offset/auth) |
| 20 | In-App Voice Intelligence | `voice/VoiceIntelligenceController.kt` | `SpeechRecognitionEngine`, `TextToSpeechEngine` | `EXISTING_AND_PRESERVED` | Existing voice tests | Medium |
| 21 | Hybrid Language ID (EN/BN/Banglish) | `intelligence/lid/HybridLanguageIdentifier.kt` | `MlKitLanguageIdentifier`, `CharNgramBanglishClassifier` | `EXISTING_AND_PRESERVED` | Existing LID tests | Low |
| 22 | Spelling & Semantic Scorer | `intelligence/HybridSpellingCorrector.kt`, `HybridLexicalSemanticScorer.kt` | Pure Kotlin | `EXISTING_AND_PRESERVED` | Existing intelligence tests | Low |
| 23 | Optional Cloud AI Provider Contract | `intelligence/cloud/OkHttpCloudIntelligenceProvider.kt` | `OkHttp`, `Json`, `SecurityValidator` | `EXISTING_AND_PRESERVED` | Existing cloud intelligence tests | Low (disabled by default) |
| 24 | Conversation Context Tracker | `intelligence/ConversationContextTracker.kt` | `TimeProvider` | `EXISTING_AND_PRESERVED` | Existing intelligence tests | Low |
| 25 | Temporal Intelligence & Scheduling | `temporal/*` (`7` files) | `WorkManager`, `AlarmManager`, `Calendar` | `EXISTING_AND_PRESERVED` | Existing temporal tests | Medium |
| 26 | Device Capture & Mic Recorder | `control/capture/*` | `CAMERA`, `RECORD_AUDIO` (explicit user action) | `EXISTING_AND_PRESERVED` | Existing capture tests | Low |
| 27 | Security Validator & Secret Redaction | `security/validation/SecurityValidator.kt` | `MessageDigest`, regex rules | `EXISTING_AND_PRESERVED` | Existing security tests | High |
| 28 | Keystore Credential Vault | `security/vault/TelegramCredentialVault.kt` | Android Keystore / Encrypted prefs | `EXISTING_AND_PRESERVED` | Existing vault tests | High |
| 29 | DataStore Preferences | `data/preferences/TarmsPreferencesDataSource.kt` | `androidx.datastore` | `EXISTING_AND_PRESERVED` | Existing prefs tests | Medium |
| 30 | B21 OMEGA Visual System & Branding | `presentation/brand/TARMSBrandSystem.kt`, `TARMSColors.kt` | Jetpack Compose M3, official assets | `EXISTING_AND_PRESERVED` | `DesignSystemAndRedesignRobolectricTest` | Medium (legacy hex tokens) |
| 31 | 21 Compose App Screens | `presentation/screens/*` | Navigation Compose, Hilt ViewModels | `EXISTING_AND_PRESERVED` | UI Robolectric tests | Medium |
| 32 | WebRTC Media Engine | `networking/webrtc/WebRtcMediaEngine.kt` | `io.getstream:stream-webrtc-android` | `EXISTING_AND_PRESERVED` | Existing WebRTC tests | Low |
| 33 | Backend Node.js Service | `backend/src/*` (`13` modules) | Node SQLite, HTTP, Telegram webhook/gateway | `EXISTING_AND_PRESERVED` | `20/20` backend tests | Low |
| 34 | Telegram Mini App | `mini-app/*` | Vanilla JS, CSP, official assets | `EXISTING_AND_PRESERVED` | `mini-app/verify.mjs` | Low |
