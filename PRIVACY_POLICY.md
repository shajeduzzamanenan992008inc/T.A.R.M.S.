# Privacy Policy — T.A.R.M.S.

**Effective Date:** December 23, 2026  
**Application Name:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Package Name:** `com.tarms.app`  
**Developer / Founder:** Shajeduzzaman Enan  
**Official Repository:** https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S.

> **Owner Publishing Note:** Before submitting to Google Play Console, host this policy at a publicly accessible **HTTPS URL** (for example, GitHub Pages or your project website) and add your dedicated public developer support email address to the Contact section below so it matches your Play Console Store Listing.

---

## 1. Overview

T.A.R.M.S. is a consent-first Android utility that connects a user's own Android device to a Telegram bot that **the user creates and controls**. T.A.R.M.S. does not include advertising SDKs, third-party analytics trackers, hidden background monitoring, or data-broker integrations, and we do not sell or rent user data.

---

## 2. Information Handled by the App

All configuration and sensitive credentials stay on your device unless you explicitly send a command through your own Telegram bot or configure your own self-hosted backend server:

- **Telegram Credentials (User-Provided):** Your Telegram Bot Token and authorized Chat ID are stored locally on the device using encrypted storage (Android Keystore / AES-256-GCM) and are transmitted only over HTTPS to the official Telegram Bot API (`https://api.telegram.org`) to poll and reply to your authorized commands.
- **Preferences & Local State:** App preferences (language, notification/availability settings, command history summaries, pending Telegram reply queue, and locally scheduled timers/reminders) are stored locally on the device via Android DataStore/local persistence. Sensitive command arguments and tokens are redacted from logs and history summaries.
- **Device Diagnostics & Status (On Request Only):** Basic device information (e.g., battery level, network status, app/connection health) is read and returned to your own connected Telegram chat only when explicitly requested or approved.
- **Optional Self-Hosted Backend Data:** If you explicitly configure a self-hosted T.A.R.M.S. backend URL (`https://`), pairing data, ECDSA P-256 device public keys, and session tokens are exchanged only with the server you control. The default Android build ships with `DEFAULT_BACKEND_URL = ""` (no developer-operated backend is connected by default).

---

## 3. Permissions & How They Are Used

T.A.R.M.S. requests only permissions needed for explicit, user-triggered features:

- **`INTERNET` & `ACCESS_NETWORK_STATE`:** Connects over HTTPS to your Telegram Bot API endpoint (or optional self-hosted backend) and monitors network availability for safe reconnection.
- **`POST_NOTIFICATIONS`:** Displays persistent foreground status indicators (e.g., guided screen sharing), timer/reminder alerts, and availability notifications.
- **`FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MEDIA_PROJECTION`:** Runs **Guided Screen Share** strictly after you approve the Android OS screen-capture prompt. A persistent notification with a **Stop Sharing** button remains visible throughout the session.
- **`CAMERA` (Optional):** Used only when you explicitly invoke a camera action/capture. Never runs covertly or in the background.
- **`RECORD_AUDIO` (Optional):** Used strictly for push-to-talk voice commands when you explicitly tap Speak. Never records audio in the background.
- **`CALL_PHONE` & `ANSWER_PHONE_CALLS` (Optional):** Used only when you explicitly trigger a direct call or call-end command; otherwise opens the standard system dialer.
- **`WRITE_SETTINGS` (Optional, OS Protected):** Used only if you grant system settings modification access for explicit owner-triggered settings toggles.
- **`RECEIVE_BOOT_COMPLETED`:** Allows persisted local reminders/timers scheduled with WorkManager and permitted availability recovery to resume after a device restart.
- **`BIND_ACCESSIBILITY_SERVICE` (Optional, Explicit Consent):** `TarmsAccessibilityService` executes only owner-triggered global navigation actions (`Back`, `Home`, `Recents`, `Notifications`, `Quick Settings`, `Lock Screen`) and coordinate gestures (tap, swipe, long press, scroll). Screen content retrieval (`canRetrieveWindowContent`), accessibility event reading (`accessibilityEventTypes`), and keystroke filtering (`canRequestFilterKeyEvents`) are permanently disabled.
- **`BIND_DEVICE_ADMIN` (Optional, Explicit Consent):** Requests `<force-lock />` only so your connected Telegram bot can lock the screen on explicit request. It cannot wipe data, reset passwords, or prevent uninstallation once deactivated.

T.A.R.M.S. does **not** request broad storage permissions (`READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`), SMS, Call Log, Contacts read permissions, `QUERY_ALL_PACKAGES`, `SYSTEM_ALERT_WINDOW`, or background location.

---

## 4. Backups, Security & Retention

- **Android Auto Backup is disabled** (`android:allowBackup="false"`, `android:fullBackupContent="false"`, and restrictive `data_extraction_rules.xml`) so credentials and local queues are not uploaded to cloud backup services.
- **Encrypted transport:** Cleartext HTTP traffic is disabled (`android:usesCleartextTraffic="false"`), and only system-trusted TLS certificates are accepted.
- **Retention:** Data remains on your device only until you disconnect your bot, clear app data, or uninstall the app.

---

## 5. Third-Party Services

When you connect your own Telegram bot, messages and bot commands pass through **Telegram** under Telegram's own Privacy Policy (`https://telegram.org/privacy`). T.A.R.M.S. does not share data with any other third parties, advertisers, or analytics providers.

---

## 6. Data Deletion & Token Revocation

You have full control over your data at all times:

1. **In-App Disconnect:** Tap **Disconnect Bot** inside T.A.R.M.S. to stop Telegram communication and erase the stored Bot Token, Chat ID, and connection state from the device.
2. **Revoke Token at Telegram:** Because disconnecting removes only the local copy, open **`@BotFather`** in Telegram and run **`/revoke`** to permanently invalidate your bot token.
3. **Clear Data / Uninstall:** Clearing app storage in Android Settings or uninstalling T.A.R.M.S. permanently removes all local preferences, history summaries, pending reply queues, and scheduled local reminders.
4. **Revoke Optional System Access:** You can disable Accessibility Service, Device Admin lock, Camera, Microphone, Notifications, or System Settings permissions at any time from Android Settings.

---

## 7. Children's Privacy

T.A.R.M.S. is not directed at children under 13 and does not knowingly collect personal information from children.

---

## 8. Changes to This Policy

Updates to this Privacy Policy will be published in the official repository (`PRIVACY_POLICY.md`) and reflected at the hosted Privacy Policy URL with an updated Effective Date.

---

## 9. Contact

For privacy questions or data requests, open a report or inquiry through the official repository:  
https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S.  
For security-sensitive issues, please use GitHub Private Vulnerability Reporting as described in [`SECURITY.md`](./SECURITY.md).
