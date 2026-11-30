# Identity Replacement Report — T.A.R.M.S.

**Product Name:** T.A.R.M.S.  
**Full Name:** Telegram-based Android Remote Management System  
**Official Tagline:** Control. Connect. Manage.  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Package Name:** `com.tarms.app`  
**Android Application Label:** `T.A.R.M.S.`

---

## 1. Executive Summary

The **Legacy APK reference archive** (`resources/`, `sources/`, `smali/`, `jadx-report.json`) was analyzed strictly as **read-only reference material** and remains untouched and completely isolated from the Android build.

A brand-new native Kotlin + Jetpack Compose Android application (`com.tarms.app`) was built from scratch under the single, unified **T.A.R.M.S.** identity (**Founder & Builder: Shajeduzzaman Enan**). All application code, XML resources, Gradle configuration, manifests, and public/developer documentation use exclusively the official T.A.R.M.S. identity, with zero previous branding retained.

---

## 2. Identity Replacement Disposition

| Surface Category | Previous Reference State (Read-Only Archive) | Disposition in T.A.R.M.S. (`com.tarms.app`) |
| :--- | :--- | :--- |
| **Application Name / Label** | Legacy APK reference application label in reference manifest/strings | **Replaced & Removed.** Set exclusively to official `"T.A.R.M.S."` in `app/src/main/res/values/strings.xml` and `AndroidManifest.xml`. |
| **Package Identifier** | Legacy APK reference package identifier | **Replaced & Removed.** Set to `com.tarms.app` in `app/build.gradle.kts`, `AndroidManifest.xml`, and all Kotlin packages. |
| **App Disguise / Web Wrapper** | Legacy third-party media disguise and default WebView wrapper | **Permanently Excluded.** Replaced with transparent T.A.R.M.S. remote management console, Telegram Bot Setup, and About screen. |
| **Accessibility Labels & Service** | Legacy accessibility service component and descriptions | **Permanently Excluded.** Removed Accessibility Service component, XML config, and all related strings. |
| **Device Admin & Lock Branding** | Legacy Device Admin receiver, uninstall PIN lock, and overlays | **Permanently Excluded.** Removed Device Admin receiver, uninstall obstruction prompt, and screen-lock overlays. |
| **Notification Listener & Channels** | Legacy third-party notification interceptor labels | **Replaced & Removed.** Excluded `NotificationListenerService`; notifications align solely with T.A.R.M.S. identity. |
| **Credential Placeholders & Copy** | Legacy hardcoded/placeholder copy and informal strings | **Replaced & Removed.** Eliminated hardcoded secrets and legacy copy; replaced with clear English enterprise UI copy and Android Keystore encryption. |
| **Legacy Icons & Assets** | Legacy drawable/icon vectors in reference `res/` | **Replaced & Removed.** Created original T.A.R.M.S. adaptive launcher icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `mipmap-anydpi-v26/`) and custom animated Canvas shield emblem on `SplashScreen.kt`. |
| **Theme & Visual Identity** | Legacy dark purple color palette and static XML layout | **Replaced & Removed.** Replaced with midnight black (`#050811`), graphite surfaces (`#111726`), deep navy backdrop (`#0A1224`), electric cyan (`#00E5FF`) & blue (`#3B82F6`) Material 3 theme (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`). |

---

## 3. Official T.A.R.M.S. Identity & Founder Attribution Placement

| Surface | Attribution / Branding Applied |
| :--- | :--- |
| **Android Manifest & Strings** | `android:label="@string/app_name"` -> `T.A.R.M.S.`; tagline `Control. Connect. Manage.` |
| **Launcher Icon & Splash Screen** | Custom geometric cyan/blue T.A.R.M.S. shield & telemetry node crest + wordmark |
| **Telegram Connection Setup** (`TelegramSetupScreen.kt`) | T.A.R.M.S. **Connect Your Telegram Bot** header and enterprise security rationale |
| **About T.A.R.M.S. Screen** (`AboutScreen.kt`) | Product Name, Official Tagline, `Founder & Builder: Shajeduzzaman Enan`, `com.tarms.app`, and Project Credits |
| **Settings Screen** (`SettingsScreen.kt`) | T.A.R.M.S. Configuration header, Telegram Bot management, and navigation row to `About T.A.R.M.S.` |
| **README.md & Docs** | Unified T.A.R.M.S. identity + `Founder & Builder: Shajeduzzaman Enan` in `README.md`, `docs/architecture/`, `docs/telegram/`, `docs/roadmap/`, and `docs/audit/` |

*Design Hygiene Note:* Founder attribution is placed cleanly on the About screen, `README.md`, architecture/implementation docs, and project credits—avoiding cluttered repetition on operational dashboard cards or notifications.

---

## 4. Verification Status

- Automated scans confirm zero outdated branding, package identifiers, or obsolete product names across `app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/`, `README.md`, and `docs/`.
- See [Documentation Identity Cleanup Report](DOCUMENTATION-IDENTITY-CLEANUP-REPORT.md) for the complete cross-repository verification audit.
- **Read-Only Reference Archive Separation:** `jadx-report.json`, `resources/`, `sources/`, and `smali/` remain untouched in place and excluded from Gradle builds and public documentation.
