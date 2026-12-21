# T.A.R.M.S. ULTRA — Security & Privacy Report

**Date:** 2026-12-21  

- **No hardcoded secrets:** `SECRET_SCAN_CLEAN`; zero `BuildConfig.TELEGRAM_*` fields.
- **Transport & backup hardening:** `allowBackup="false"`, `fullBackupContent="false"`, `usesCleartextTraffic="false"`, `HttpsEnforcementInterceptor`, `RedactingHttpLogger`.
- **Owner authorization ordering:** Verified strictly before LID, translator, context, and cloud fallback (`CommandPipeline.kt:81-149`).
- **Accessibility privacy isolation:** `tarms_accessibility_service.xml` keeps `canRetrieveWindowContent="false"`, `canRequestFilterKeyEvents="false"`, `canRequestEnhancedWebAccessibility="false"`, and `onAccessibilityEvent` is a permanent no-op. Phase 01 explicitly preserved this guarantee and surfaced an honest `UnsupportedOperationException` for element/text lookup instead of enabling window scraping.
- **Screen sharing privacy:** Single-use `MediaProjection` consent Intent, visible foreground notification with immediate Stop, zero disk recording, zero AI ingestion of frames, strict CSP & runtime Bearer auth on `/viewer`.
- **Cloud AI:** Disabled by default (`enabled = false`); zero private device data transmitted.
