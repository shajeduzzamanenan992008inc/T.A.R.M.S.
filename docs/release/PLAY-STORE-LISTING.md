# Google Play Store Submission Package — T.A.R.M.S.

**Application ID:** `com.tarms.app`  
**Version:** `1.0.0` (`versionCode = 1`)  
**SDK Configuration:** `minSdk = 26` · `targetSdk = 35` · `compileSdk = 36`  
**Founder & Builder:** Shajeduzzaman Enan

> **Important Target API Note:** Google Play periodically raises the minimum `targetSdk` required for **new app submissions** (API 35 for 2025; check the current Play Console requirement banner at upload time). This project currently targets `targetSdk = 35` to preserve the verified Gradle/AGP baseline.

---

## 1. Store Listing Copy (Ready to Paste)

### App Name (10 / 30 characters)
```
T.A.R.M.S.
```

### Short Description (78 / 80 characters)
```
Consent-first Telegram remote management for your own Android device.
```

### Full Description
```
T.A.R.M.S. (Telegram-based Android Remote Management System) is a consent-first Android utility that connects your own Android device to a Telegram bot that you create and control.

Designed around transparent owner control, explicit consent, and encrypted local credential storage, T.A.R.M.S. lets you manage your personal device safely through a structured Telegram Command Center with English, Bangla, and Banglish support.

Key Features
• Your Own Bot, Your Own Control — Connect directly to your personal Telegram BotFather token over HTTPS. No developer-operated tracking servers or ads.
• Unified Command Center — Structured four-step command lifecycle, adaptive Telegram menus, real-time connection health monitoring, and clear error feedback.
• Continuous Availability — Automatic reconnection with exponential backoff, Telegram 429 retry-after handling, persistent reply-delivery queue, and WorkManager recovery.
• Push-to-Talk Voice Commands — Optional microphone input triggered only when you tap Speak. Never records in the background.
• Temporal Tools — Local alarms, timers, calendar intents, and reminders scheduled with WorkManager.
• Guided Screen Share — Optional owner-consented screen sharing using Android MediaProjection with a persistent notification and instant Stop Sharing button.
• Encrypted Credential Storage — Bot tokens and session credentials are protected locally with Android Keystore and AES-256-GCM. Android Auto Backup is disabled.
• Full Disconnect & Control — Disconnect locally at any time and revoke your token directly in @BotFather.

Security & Privacy
• No advertisements, analytics SDKs, or third-party tracking.
• No hidden monitoring, keystroke logging, or covert execution.
• No broad storage (READ_MEDIA / READ_EXTERNAL_STORAGE), SMS, Call Log, Contacts, or QUERY_ALL_PACKAGES permissions.
• Optional Accessibility Service never reads screen text, window content, or keystrokes (canRetrieveWindowContent is permanently false).
• Optional Device Admin requests screen lock only (cannot wipe data or reset passwords).

Requirements
• A Telegram account and your own BotFather bot token.
• Android 8.0 (API 26) or newer.
```

### Category & Tags
- **App or Game:** App
- **Category:** Productivity (or Tools)
- **Content Rating:** Complete IARC questionnaire honestly (Utility, User-to-User via external Telegram bot, No ads, No in-app purchases).

---

## 2. Visual Asset Checklist (Owner to Upload in Play Console)

| Asset | Required Size | Status |
| ----- | ------------- | ------ |
| App Icon | `512 × 512` PNG (32-bit, no alpha) | Export from adaptive icon foreground/background |
| Feature Graphic | `1024 × 500` PNG or JPEG | Owner to export/create from `assets/banner.svg` or `tarms_hero_banner` |
| Phone Screenshots | Minimum 2 (16:9 or 9:16, 320–3840 px) | Capture on physical Android device (Connect Bot, Dashboard, Command Center, Voice/Temporal, Accessibility Disclosure) |
| Privacy Policy URL | Public HTTPS URL | Host root `PRIVACY_POLICY.md` publicly (e.g., GitHub Pages) |
| Support Email | Valid public email | Owner to enter in Play Console Store Listing & Privacy Policy |

---

## 3. Data Safety Form Matrix (Play Console)

Because T.A.R.M.S. stores credentials on-device and sends data **only** to the user's own Telegram Bot API endpoint (or an optional user-configured self-hosted HTTPS server):

- **Does your app collect or share any of the required user data types?**  
  - Answer carefully based on Google Play's definition: Telegram commands/diagnostics leave the device to `api.telegram.org` (chosen and owned by the user via their own BotFather token). No data is sent to the app developer or advertisers.
  - **Encrypted in transit:** **Yes** (`usesCleartextTraffic="false"`, system-trusted TLS only).
  - **Do you provide a way for users to request data deletion?** **Yes** (in-app **Disconnect Bot** clears local token/chat ID/state; clearing app data/uninstalling removes all local storage; `@BotFather /revoke` invalidates the bot token at Telegram).
  - **Ads / Third-Party Analytics:** **No**.
  - **Data shared with third parties:** **No** (user-directed requests go to the user's own Telegram bot / optional self-hosted backend).

---

## 4. High-Risk Permission Declarations (Play Console)

### A. AccessibilityService API (`TarmsAccessibilityService`)
- **Play Console Answer — Is your app an accessibility tool?** No (select the appropriate owner-initiated remote control / navigation justification carefully; Google Play strictly reviews AccessibilityService apps).
- **Declaration text (accurate to code):**
  > T.A.R.M.S. uses `AccessibilityService` optionally and solely when enabled by the device owner after accepting an in-app prominent disclosure dialog. It executes explicit owner-triggered global navigation actions (`Back`, `Home`, `Recents`, `Notifications`, `Quick Settings`, `Lock Screen`) and coordinate gestures (tap, swipe, long press, scroll) sent from the owner's own connected Telegram bot. `canRetrieveWindowContent` is permanently `false`, `accessibilityEventTypes` is empty (`""`), and `canRequestFilterKeyEvents` is `false`. The app never reads screen text, passwords, notifications, or keystrokes, and never runs unapproved automated actions.
- **Required Video:** Short unlisted YouTube video showing:
  1. Opening T.A.R.M.S. and navigating to the Accessibility disclosure dialog.
  2. Showing the full disclosure text and user tapping **Agree & Open Settings**.
  3. Enabling T.A.R.M.S. Remote Navigation in Android Settings.
  4. Triggering a visible global action (e.g., Back / Home / Lock) from the owner's connected Telegram chat.

### B. Foreground Service (`foregroundServiceType="mediaProjection"`)
- **Component:** `com.tarms.app.service.ScreenShareForegroundService` (`android:exported="false"`)
- **Declaration text:**
  > Used exclusively for optional, owner-initiated Guided Screen Share sessions. Android's OS `MediaProjectionManager.createScreenCaptureIntent()` consent dialog is shown before every session. A persistent notification with an immediate **Stop Sharing** action remains visible throughout sharing, and disconnecting stops the service immediately.
- **Required Video:** Short clip showing the user starting Guided Screen Share, tapping Start Now on the Android OS dialog, viewing the persistent notification, and tapping **Stop Sharing**.

### C. Device Admin (`TarmsDeviceAdminReceiver`)
- **Policy declared:** `<force-lock />` only (see `app/src/main/res/xml/tarms_device_admin.xml`).
- **Declaration text:** Allows the device owner's connected Telegram bot to lock the screen on explicit request. Cannot wipe data, reset passwords, or block uninstallation.

### D. Other Declared Permissions Justification
| Permission | Justification |
| ---------- | ------------- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | HTTPS communication with user's Telegram Bot API / optional self-hosted backend and reconnection health checks. |
| `POST_NOTIFICATIONS` | Foreground service indicator, timer/reminder alerts, and availability status notifications. |
| `CAMERA` (optional) | Used only when the owner explicitly triggers a capture command; never covert or background. |
| `RECORD_AUDIO` (optional) | Push-to-talk voice commands triggered only on button press; never background recording. |
| `CALL_PHONE`, `ANSWER_PHONE_CALLS` (optional) | Explicit owner-triggered call placement/ending; falls back to `ACTION_DIAL` if denied. |
| `WRITE_SETTINGS` (optional, protected) | Only used when explicitly granted by the user for settings toggles. |
| `RECEIVE_BOOT_COMPLETED` | Reschedules persisted WorkManager reminders/timers and restores permitted availability state after reboot. |

---

## 5. External Owner Actions Remaining Before Play Store Publish

1. Provide a real upload keystore in GitHub Actions Secrets (`ANDROID_UPLOAD_*`) and run `.github/workflows/android-release.yml` (`signed_release`) to produce the signed `app-release.aab` (enable **Play App Signing** in Play Console).
2. Host `PRIVACY_POLICY.md` at a public HTTPS URL and enter your public developer support email.
3. Verify the active Google Play `targetSdk` requirement banner in Play Console (current project: `targetSdk = 35`).
4. Capture screenshots, Feature Graphic (`1024×500`), and the Accessibility + `mediaProjection` review videos on a physical Android device.
5. Complete **Internal Testing** with the signed AAB from Play Console before promoting to **Closed Testing** / **Production**.
