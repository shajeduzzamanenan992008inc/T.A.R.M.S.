<p align="center">
  <img src="assets/logo-wordmark.svg" alt="T.A.R.M.S. — Telegram Remote Device Management" width="760">
</p>

<p align="center">
  <img src="assets/banner.svg" alt="T.A.R.M.S. — Control. Connect. Manage." width="100%">
</p>

<p align="center">
  <strong>Telegram-based Android Remote Management System</strong><br>
  <em>Control. Connect. Manage.</em>
</p>

<p align="center">
  <img src="assets/badges.svg" alt="T.A.R.M.S. technology and project badges">
</p>

<p align="center">
  <img src="assets/divider-pulse.svg" alt="" width="100%">
</p>

T.A.R.M.S. is a **consent-first, zero-trust Android remote diagnostics and guided-support platform**. Its native Android client is built with Kotlin, Jetpack Compose, and Material 3; a self-contained Node.js 22+ / SQLite service provides the HTTPS API and Telegram Bot Gateway.

| Project | Details |
|---|---|
| Product | T.A.R.M.S. — Telegram-based Android Remote Management System |
| Android package | `com.tarms.app` |
| Version | `1.0.0` |
| Android stack | Kotlin · Jetpack Compose · Material 3 · AndroidX · Hilt |
| Backend | Node.js `22.13+` · `node:sqlite` · `node:http` · `node:crypto` |
| Founder & Builder | Shajeduzzaman Enan |

---

## Contents

- [Overview](#overview)
- [System Architecture](#system-architecture)
- [Security and Consent Model](#security-and-consent-model)
- [Android Application](#android-application)
- [Backend and Telegram Gateway](#backend-and-telegram-gateway)
- [Build and Verification](#build-and-verification)
- [Documentation](#documentation)
- [Deployment and Owner Actions](#deployment-and-owner-actions)
- [Project Assets](#project-assets)
- [Credits](#credits)

<p align="center"><img src="assets/divider.svg" alt="" width="100%"></p>

## Overview

T.A.R.M.S. connects an Android device owner with a Telegram-based support workflow while keeping authorization on the device owner's side.

### Core capabilities

- **Device identity:** ECDSA P-256 identity keys held by Android Keystore.
- **Credential protection:** AES-256-GCM vaults for Telegram credentials and device authentication material.
- **Pairing:** Single-use, expiring pairing codes and signed verification challenges.
- **Scoped sessions:** Short-lived session tokens, refresh, heartbeat, and revocation.
- **Diagnostics:** Owner-visible request cards with explicit **Approve / Deny** actions.
- **Guided screen sharing:** User-prompted Android `MediaProjection` flow with a foreground service.
- **Telegram operations:** Bot commands for device status, device information, diagnostics, sessions, and revocation.
- **Auditability:** Structured, secret-redacted activity logs with `SECURITY_ALERT` preservation.

<p align="center"><img src="assets/features.svg" alt="T.A.R.M.S. feature overview" width="100%"></p>

<p align="center"><img src="assets/divider-pulse.svg" alt="" width="100%"></p>

## System Architecture

### Animated architecture flow

<p align="center">
  <img src="assets/flowcharts/system-architecture-animated.gif" alt="Animated T.A.R.M.S. system architecture flowchart" width="100%">
</p>

### Architecture flowchart (Mermaid source)

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#07111F","primaryColor":"#142C46","primaryTextColor":"#F8FAFC","primaryBorderColor":"#38BDF8","lineColor":"#60A5FA","secondaryColor":"#172554","tertiaryColor":"#0F172A","clusterBkg":"#0B1B31","clusterBorder":"#64748B","edgeLabelBackground":"#10243A","fontFamily":"Inter, Segoe UI, Arial, sans-serif"},"flowchart":{"curve":"basis","htmlLabels":true,"nodeSpacing":48,"rankSpacing":60}}}%%
flowchart LR
    OWNER(["Device Owner"])
    APP["Android Client<br/>Kotlin · Compose · Keystore"]
    API["Backend API<br/>HTTPS · Auth · Policy"]
    DB[("SQLite<br/>Device · Pairing · Session State")]
    BOT["Telegram Bot Gateway"]
    OWNER e01@-->|"consent and actions"| APP
    APP e02@-->|"signed requests"| API
    API e03@<-->|"read / write"| DB
    API e04@<-->|"bot updates"| BOT
    BOT e05@-->|"status and alerts"| OWNER

    classDef actor fill:#102A43,stroke:#38BDF8,stroke-width:2px,color:#F0F9FF
    classDef process fill:#12345A,stroke:#60A5FA,stroke-width:2px,color:#EFF6FF
    classDef data fill:#103B35,stroke:#34D399,stroke-width:2px,color:#ECFDF5
    class OWNER actor
    class APP,API,BOT process
    class DB data

    classDef flowCyan stroke:#38BDF8,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowBlue stroke:#60A5FA,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowViolet stroke:#A78BFA,stroke-width:2.8px,stroke-dasharray:8\,5
    classDef flowGreen stroke:#34D399,stroke-width:2.8px,stroke-dasharray:9\,5
    class e01 flowCyan
    class e02,e03 flowBlue
    class e04 flowViolet
    class e05 flowGreen
    e01@{ animation: fast }
    e02@{ animation: fast }
    e03@{ animation: fast }
    e04@{ animation: fast }
    e05@{ animation: fast }
```

> **Animated-flow implementation:** Each Mermaid connection has a stable edge ID, a color-coded dashed route class, and an explicit `animation: fast` or `animation: slow` directive. This follows the same edge-level animation approach as the supplied OMEGA GUARDIAN-X demo README; the GIFs above remain visual fallbacks for viewers that do not render Mermaid edge animation.

> **Animated-flow implementation:** Each Mermaid connection has a stable edge ID, a color-coded dashed route class, and an explicit `animation: fast` or `animation: slow` directive. This follows the same edge-level animation approach as the supplied OMEGA GUARDIAN-X demo README; the GIFs above remain visual fallbacks for viewers that do not render Mermaid edge animation.

### Architecture layers

1. **Native Android client (`app/`)** — Clean Architecture, MVVM, Unidirectional Data Flow, Hilt dependency injection, type-safe Navigation Compose, DataStore preferences, and a custom Material 3 design system.
2. **Backend API (`backend/`)** — Node.js `22.13+` HTTP service using built-in Node modules and `node:sqlite`, with database WAL mode and SQL migrations.
3. **Telegram Bot Gateway** — Webhook/poller integration for the documented bot commands and backend-mediated support operations.
4. **Read-only legacy reference artifacts** — `jadx-report.json`, `resources/`, `sources/`, and `smali/` are described as preserved audit references and isolated from builds and packaging.

### Consent and session lifecycle

<p align="center">
  <img src="assets/flowcharts/consent-lifecycle-animated.gif" alt="Animated T.A.R.M.S. consent and session lifecycle flowchart" width="100%">
</p>

### Pairing and scoped-session lifecycle flowchart

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#07111F","primaryColor":"#142C46","primaryTextColor":"#F8FAFC","primaryBorderColor":"#38BDF8","lineColor":"#60A5FA","secondaryColor":"#172554","tertiaryColor":"#0F172A","clusterBkg":"#0B1B31","clusterBorder":"#64748B","edgeLabelBackground":"#10243A","fontFamily":"Inter, Segoe UI, Arial, sans-serif"},"flowchart":{"curve":"basis","htmlLabels":true,"nodeSpacing":42,"rankSpacing":54}}}%%
flowchart TD
    START(["Open T.A.R.M.S."])
    START e01@--> CHARTER["Review Privacy & Consent Charter"]
    CHARTER e02@--> CONSENT{"Owner accepts?"}
    CONSENT e03@-->|"No"| LOCKED(["Remote features remain locked"])
    CONSENT e04@-->|"Yes"| ID["Create / verify Keystore device identity"]
    ID e05@--> CODE["Request single-use pairing code"]
    CODE e06@--> VERIFY["Verify signed challenge before expiry"]
    VERIFY e07@--> PAIR{"Pairing valid?"}
    PAIR e08@-->|"No"| DENY(["Fail closed · no session"])
    PAIR e09@-->|"Yes"| SESSION["Issue scoped short-lived session"]
    SESSION e10@--> HEARTBEAT["Heartbeat · refresh · scope checks"]
    HEARTBEAT e11@--> ACTIVE(["Authorized support session"])
    ACTIVE e12@--> REVOKE{"Consent revoked / unpair?"}
    REVOKE e13@-->|"Yes"| TERMINATE(["Revoke session and stop sharing"])
    REVOKE e14@-->|"No"| HEARTBEAT

    classDef entry fill:#102A43,stroke:#38BDF8,stroke-width:2px,color:#F0F9FF
    classDef process fill:#12345A,stroke:#60A5FA,stroke-width:2px,color:#EFF6FF
    classDef decision fill:#312E5B,stroke:#A78BFA,stroke-width:2px,color:#F5F3FF
    classDef success fill:#123D2B,stroke:#4ADE80,stroke-width:2px,color:#F0FDF4
    classDef danger fill:#451A2A,stroke:#FB7185,stroke-width:2px,color:#FFF1F2
    class START entry
    class CHARTER,ID,CODE,VERIFY,SESSION,HEARTBEAT process
    class CONSENT,PAIR,REVOKE decision
    class ACTIVE success
    class LOCKED,DENY,TERMINATE danger

    classDef flowCyan stroke:#38BDF8,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowBlue stroke:#60A5FA,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowViolet stroke:#A78BFA,stroke-width:2.8px,stroke-dasharray:8\,5
    classDef flowGreen stroke:#34D399,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowAmber stroke:#FBBF24,stroke-width:2.8px,stroke-dasharray:8\,5
    classDef flowRed stroke:#FB7185,stroke-width:2.8px,stroke-dasharray:7\,5
    class e01,e05,e06,e07,e10,e11,e14 flowCyan
    class e02,e04,e09 flowBlue
    class e03,e08,e13 flowRed
    class e12 flowAmber

    e01@{ animation: fast }
    e02@{ animation: fast }
    e03@{ animation: slow }
    e04@{ animation: fast }
    e05@{ animation: fast }
    e06@{ animation: fast }
    e07@{ animation: fast }
    e08@{ animation: slow }
    e09@{ animation: fast }
    e10@{ animation: fast }
    e11@{ animation: fast }
    e12@{ animation: slow }
    e13@{ animation: slow }
    e14@{ animation: fast }
```

### Diagnostic approval and guided screen-share flowchart

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#07111F","primaryColor":"#142C46","primaryTextColor":"#F8FAFC","primaryBorderColor":"#38BDF8","lineColor":"#60A5FA","secondaryColor":"#172554","tertiaryColor":"#0F172A","clusterBkg":"#0B1B31","clusterBorder":"#64748B","edgeLabelBackground":"#10243A","fontFamily":"Inter, Segoe UI, Arial, sans-serif"},"flowchart":{"curve":"basis","htmlLabels":true,"nodeSpacing":42,"rankSpacing":54}}}%%
flowchart TD
    REQUEST(["Backend queues diagnostic request"])
    REQUEST e01@--> CARD["Android displays request details"]
    CARD e02@--> DECIDE{"Device owner decision"}
    DECIDE e03@-->|"Deny"| REJECT(["Request rejected · no data shared"])
    DECIDE e04@-->|"Approve"| SCOPE["Validate consent, pairing and requested scope"]
    SCOPE e05@--> VALID{"Authorization still valid?"}
    VALID e06@-->|"No"| BLOCK(["Fail closed · request blocked"])
    VALID e07@-->|"Yes"| SHARE["Share only approved diagnostic data"]
    SHARE e08@--> SCREEN{"Guided screen share requested?"}
    SCREEN e09@-->|"No"| DONE(["Complete and audit the request"])
    SCREEN e10@-->|"Yes"| PROMPT["Show explicit screen-share prompt"]
    PROMPT e11@--> STARTSHARE{"Owner starts foreground share?"}
    STARTSHARE e12@-->|"No"| DONE
    STARTSHARE e13@-->|"Yes"| FOREGROUND["Foreground MediaProjection session"]
    FOREGROUND e14@--> STOP{"Owner stops or revokes?"}
    STOP e15@-->|"Yes"| END(["Stop capture · revoke scope · audit"])
    STOP e16@-->|"No"| FOREGROUND

    classDef entry fill:#102A43,stroke:#38BDF8,stroke-width:2px,color:#F0F9FF
    classDef process fill:#12345A,stroke:#60A5FA,stroke-width:2px,color:#EFF6FF
    classDef decision fill:#312E5B,stroke:#A78BFA,stroke-width:2px,color:#F5F3FF
    classDef success fill:#123D2B,stroke:#4ADE80,stroke-width:2px,color:#F0FDF4
    classDef danger fill:#451A2A,stroke:#FB7185,stroke-width:2px,color:#FFF1F2
    class REQUEST entry
    class CARD,SCOPE,SHARE,PROMPT,FOREGROUND process
    class DECIDE,VALID,SCREEN,STARTSHARE,STOP decision
    class DONE success
    class REJECT,BLOCK,END danger

    classDef flowCyan stroke:#38BDF8,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowBlue stroke:#60A5FA,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowViolet stroke:#A78BFA,stroke-width:2.8px,stroke-dasharray:8\,5
    classDef flowGreen stroke:#34D399,stroke-width:2.8px,stroke-dasharray:9\,5
    classDef flowAmber stroke:#FBBF24,stroke-width:2.8px,stroke-dasharray:8\,5
    classDef flowRed stroke:#FB7185,stroke-width:2.8px,stroke-dasharray:7\,5
    class e01,e04,e05,e07,e08,e10,e11,e13,e14,e16 flowCyan
    class e02 flowBlue
    class e03,e06,e15 flowRed
    class e09,e12 flowGreen

    e01@{ animation: fast }
    e02@{ animation: fast }
    e03@{ animation: slow }
    e04@{ animation: fast }
    e05@{ animation: fast }
    e06@{ animation: slow }
    e07@{ animation: fast }
    e08@{ animation: fast }
    e09@{ animation: fast }
    e10@{ animation: fast }
    e11@{ animation: fast }
    e12@{ animation: slow }
    e13@{ animation: fast }
    e14@{ animation: fast }
    e15@{ animation: slow }
    e16@{ animation: fast }
```

### Backend service endpoints

| Endpoint | Purpose |
|---|---|
| `GET /v1/health` | Health response |
| `GET /v1/ready` | Readiness response |
| `/v1/...` device and session routes | Enrollment, pairing challenge lifecycle, session refresh, heartbeat, revocation, diagnostic request queue, and guided screen-share synchronization |

The supplied project summary identifies `migrations/001_initial_schema.sql` as the initial schema migration and `src/logger.js` as the structured, secret-redacting logger.

<p align="center"><img src="assets/architecture.svg" alt="T.A.R.M.S. architecture visual" width="100%"></p>

---

## Security and Consent Model

T.A.R.M.S. is designed around explicit device-owner control.

| Principle | Project behavior described in the supplied implementation summary |
|---|---|
| Owner consent | Registration, pairing, diagnostics, and guided screen share remain locked until the Privacy & Consent Charter is accepted. |
| Revocation | Revoking consent terminates active pairings, sessions, and screen sharing. |
| Secret handling | No Telegram bot tokens, Chat IDs, private keys, or backend secrets are intended to be stored in source files, `BuildConfig`, Gradle configuration, or logs. |
| Fail-closed access | Unpaired, expired, offline-unverified, unconsented, or revoked sessions deny remote scopes. |
| Visible support | Diagnostic requests require explicit **Approve / Deny** decisions; screen sharing is user-prompted. |

### Explicitly excluded capabilities

The project summary explicitly excludes:

- Covert camera or microphone capture
- Background screen recording
- SMS, call, contact, or notification harvesting
- Accessibility-service abuse
- Overlays used for covert control
- Device Admin uninstall locks
- Arbitrary shell execution

<p align="center"><img src="assets/radar.svg" alt="T.A.R.M.S. security and monitoring visual" width="100%"></p>

---

## Android Application

The supplied implementation summary lists these application screens and workflows:

1. **Splash** — Animated shield emblem and Keystore-verified routing.
2. **Telegram setup** — First-launch and reconnect onboarding, token visibility toggle, validation, and HTTPS verification.
3. **Welcome / onboarding** — Architecture charter and explicit owner-consent gate.
4. **Main dashboard** — Telegram bot status, pairing posture, device metrics, and quick actions.
5. **Device information** — OS, hardware, RAM, storage, battery, and network telemetry through public Android APIs.
6. **Device pairing** — Keystore identity status, single-use code initiation/verification, attempt counter, and unpair confirmation.
7. **Remote support session** — Scoped session controls, heartbeat monitor, token refresh, diagnostic approvals, and foreground guided screen-share controls.
8. **Permissions & privacy** — Runtime and foreground-service permission rationale, consent controls, and excluded-capabilities charter.
9. **Connection status** — Telegram transport state, HTTPS backend endpoint configuration, and network inspection.
10. **Security & activity logs** — Filterable, secret-redacted audit trail.
11. **Settings** — Bot re-verification/disconnection, theme selection, session timeout policy, diagnostics opt-in, and consent reset.
12. **About T.A.R.M.S.** — Product identity, version, package, and founder attribution.

<p align="center"><img src="assets/telegram-chat.svg" alt="Telegram support interaction illustration" width="100%"></p>

---

## Backend and Telegram Gateway

The backend is described as a zero-external-dependency Node.js `22.13+` HTTP service using:

- `node:http` for the HTTP service
- `node:sqlite` for SQLite persistence
- `node:crypto` for cryptographic operations
- SQLite WAL mode and `migrations/001_initial_schema.sql`
- HTTP security headers
- Structured JSON logging with secret redaction

### Telegram bot commands

| Command | Described purpose |
|---|---|
| `/start` | Start the bot interaction |
| `/help` | Show help |
| `/devices` | List paired devices |
| `/status` | Show device status |
| `/device_info` | Request device information |
| `/diagnostics` | Start a diagnostic request workflow |
| `/session` | Session-related controls |
| `/revoke` | Revoke access/session |

---

## Build and Verification

> **Environment note:** Do not create `local.properties`. Configure `ANDROID_SDK_ROOT` in the environment. The supplied instructions use `gradle` inside container builds and `./gradlew` on developer workstations or CI.

### Android

```bash
# Android JVM and Robolectric tests
gradle :app:testDebugUnitTest --console=plain

# Android lint
gradle :app:lintDebug --console=plain

# Debug and R8-minified release APKs
gradle :app:assembleDebug --console=plain
gradle :app:assembleRelease --console=plain
```

### Backend

```bash
npm --prefix backend run check
npm --prefix backend test
```

### Verification figures in the supplied README

The provided project README reports:

- Android JVM/Robolectric: **51 tests across 11 suites**
- Android lint: **0 errors**
- Backend integration/database tests: **4 tests**

These are reproduced as supplied project-reported results; they have **not been independently rerun as part of this README packaging pass**.

<p align="center"><img src="assets/typing.svg" alt="T.A.R.M.S. development activity illustration" width="100%"></p>

---

## Documentation

### Completion and verification reports

- [Master Completion Report](docs/completion/MASTER-COMPLETION-REPORT.md)
- [File Implementation Matrix](docs/completion/FILE-IMPLEMENTATION-MATRIX.md)
- [Feature Verification Matrix](docs/completion/FEATURE-VERIFICATION-MATRIX.md)
- [Known Limitations](docs/completion/KNOWN-LIMITATIONS.md)
- [Owner Action Required](docs/completion/OWNER-ACTION-REQUIRED.md)

### Engineering, architecture, and guides

- [Architecture Overview](docs/architecture/ARCHITECTURE.md)
- [System Architecture](docs/architecture/SYSTEM-ARCHITECTURE.md)
- [Security Architecture](docs/architecture/SECURITY-ARCHITECTURE.md)
- [Backend Setup](docs/backend/BACKEND-SETUP.md)
- [Database Schema](docs/backend/DATABASE-SCHEMA.md)
- [Backend Deployment](docs/backend/DEPLOYMENT.md)
- [HTTP API Contract](docs/api/API-CONTRACT.md)
- [Android Setup](docs/android/ANDROID-SETUP.md)
- [Testing Guide](docs/testing/TESTING-GUIDE.md)
- [Release Guide](docs/release/RELEASE-GUIDE.md)
- [Telegram Setup Guide](docs/telegram/TELEGRAM-SETUP.md)
- [Troubleshooting](docs/operations/TROUBLESHOOTING.md)
- [Security Audit](docs/security/SECURITY-AUDIT.md)
- [Threat Model](docs/security/THREAT-MODEL.md)
- [Project Roadmap](docs/roadmap/PROJECT-ROADMAP.md)

---

## Deployment and Owner Actions

The supplied project README identifies these as owner-side actions outside the repository implementation summary:

- Deploy the backend service to the production cloud environment.
- Configure the live Telegram bot token and webhook/poller operation.
- Configure release keystore signing.
- Perform physical-device QA.

Do not place live bot tokens, Chat IDs, signing keys, or backend secrets in source control.

---

## Project Assets

The original asset archive is included without replacing or renaming its supplied files. It contains:

- T.A.R.M.S. logo, wordmark, icon, and favicon variants
- Banner and social-preview artwork
- Architecture, feature, radar, Telegram, and typing illustrations
- Section headers, badges, dividers, and footer graphics
- Additional animated flowchart GIFs created for this README pack

<p align="center"><img src="assets/footer.svg" alt="T.A.R.M.S. footer artwork" width="100%"></p>

---

## Credits

- **Product:** T.A.R.M.S. — Telegram-based Android Remote Management System
- **Tagline:** Control. Connect. Manage.
- **Founder & Builder:** Shajeduzzaman Enan
- **Android:** Kotlin, Jetpack Compose, Material 3, AndroidX, Hilt, OkHttp/Retrofit, DataStore
- **Backend:** Node.js 22+ (`node:sqlite`, `node:http`, `node:crypto`)

<p align="center">
  <img src="assets/logo.svg" alt="T.A.R.M.S. emblem" width="120">
</p>

<p align="center"><sub>Built around device-owner consent, scoped access, and transparent support.</sub></p>
