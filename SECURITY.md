# Security Policy — T.A.R.M.S.

**Project:** T.A.R.M.S. (Telegram-based Android Remote Management System)  
**Package ID:** `com.tarms.app`  
**Founder & Builder:** Shajeduzzaman Enan  
**Official Repository:** https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S.

---

## Supported Versions

Only the latest release line receives security fixes and reliability updates:

| Version | Supported |
| ------- | --------- |
| `1.0.x` | Yes |
| `< 1.0.0` | No |

---

## Reporting a Vulnerability

**Please do not report security vulnerabilities in public GitHub Issues, Discussions, or Pull Requests.**

To report a potential vulnerability privately:

1. Open the repository **Security** tab on GitHub and submit a **Private Vulnerability Report** (`Security → Advisories → Report a vulnerability`).
2. Include the following details so the issue can be reproduced safely:
   - Affected component (`app`, `backend`, `mini-app`, or `.github/workflows`) and version/commit SHA.
   - Steps to reproduce or a minimal proof of concept.
   - Expected vs. actual security behavior and potential impact.
   - Do **not** attach real Telegram bot tokens, chat IDs, upload keystores, passwords, or private user data.

### What to Expect

- **Acknowledgement:** Best-effort target within 72 hours.
- **Triage & Fix:** Confirmed vulnerabilities affecting `1.0.x` are prioritized based on severity (critical credential/auth exposure first).
- **Disclosure:** Please allow reasonable time for a fix and release tag before publicly disclosing details.

---

## Security Architecture Highlights

- **Owner-consent control model:** T.A.R.M.S. is designed for explicit device-owner management and guided support—never covert monitoring or silent remote execution.
- **Hardware-backed & encrypted local storage:** Android Keystore-protected AES-256-GCM storage for sensitive bot credentials; `android:allowBackup="false"`, `android:fullBackupContent="false"`, and restrictive `data_extraction_rules.xml`.
- **Transport security:** `android:usesCleartextTraffic="false"` with system-only certificate trust in `network_security_config.xml`.
- **Least-privilege platform APIs:**
  - `TarmsAccessibilityService` enforces `canRetrieveWindowContent="false"`, empty `accessibilityEventTypes`, and `canRequestFilterKeyEvents="false"`, with an in-app prominent disclosure.
  - `TarmsDeviceAdminReceiver` requests `<force-lock />` only (no wipe, password reset, or uninstall blocking).
  - `ScreenShareForegroundService` runs with `exported="false"`, `foregroundServiceType="mediaProjection"`, explicit OS consent, and a persistent stoppable notification.
  - Zero broad storage (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`), SMS, Call Log, Contacts, `QUERY_ALL_PACKAGES`, or dynamic code loading (DCL).
- **Secret handling & redaction:** Runtime credentials live exclusively in device-encrypted storage or GitHub Actions Secrets (`ANDROID_UPLOAD_*`). Bot tokens, auth headers, and sensitive payloads are redacted from logs, Telegram messages, and error outputs.

---

## Out of Scope / User Responsibilities

- Compromised Telegram accounts or leaked user-supplied BotFather tokens (revoke immediately via `@BotFather → /revoke`).
- Misconfigured self-hosted backend deployments running without TLS (`https://`), weak `TARMS_TOKEN_SECRET`, or exposed SQLite databases.
- Issues reported exclusively against archived read-only reference directories excluded under `LICENSE` Section 2.2 (`jadx-report.json`, `resources/`, `sources/`, `smali/`).

---

## License

Security fixes and contributions follow the repository's [`LICENSE`](./LICENSE) (`TARMS-PANC-1.1`).
