<a id="readme-top"></a>

<div align="center">

<img src="./assets/banner.svg" alt="T.A.R.M.S. — Telegram-powered Android remote device management" width="100%" />

<br />

<img src="./assets/logo.svg" alt="T.A.R.M.S. emblem" width="82" />
&nbsp;&nbsp;&nbsp;
<img src="./assets/logo-wordmark.svg" alt="T.A.R.M.S. wordmark" width="520" />

<h1>T.A.R.M.S.</h1>

<p>
  <strong>Telegram-based Android Remote Management System</strong><br />
  <em>Control. Connect. Manage.</em>
</p>

<p><sub><strong>CONSENT-FIRST CONTROL PLANE · ZERO-TRUST PAIRING · GUIDED DEVICE SUPPORT</strong></sub></p>

<p>
  <img src="https://img.shields.io/badge/ANDROID-Kotlin%20%7C%20Jetpack%20Compose-5CF2FF?style=for-the-badge&labelColor=0B1630&logo=android&logoColor=5CF2FF" alt="Android: Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/BACKEND-Node.js%2022.13%2B-3DDC84?style=for-the-badge&labelColor=0B1630&logo=node.js&logoColor=3DDC84" alt="Backend: Node.js 22.13 or newer" />
  <img src="https://img.shields.io/badge/DATABASE-SQLite-60A5FA?style=for-the-badge&labelColor=0B1630&logo=sqlite&logoColor=60A5FA" alt="Database: SQLite" />
  <img src="https://img.shields.io/badge/INTEGRATION-Telegram%20Bot%20API-2AABEE?style=for-the-badge&labelColor=0B1630&logo=telegram&logoColor=2AABEE" alt="Integration: Telegram Bot API" />
</p>
<p>
  <img src="https://img.shields.io/badge/SECURITY-Android%20Keystore%20%7C%20AES--256--GCM%20%7C%20ECDSA-8A7CFF?style=for-the-badge&labelColor=0B1630" alt="Security: Android Keystore, AES-256-GCM and ECDSA" />
  <img src="https://img.shields.io/badge/ANDROID%20TESTS-414%20passing-3DDC84?style=for-the-badge&labelColor=0B1630" alt="414 Android tests passing across 68 suites" />
  <img src="https://img.shields.io/badge/BACKEND%20TESTS-25%20passing-3DDC84?style=for-the-badge&labelColor=0B1630" alt="25 backend integration tests passing" />
  <img src="https://img.shields.io/badge/RELEASE-1.0.0-5CF2FF?style=for-the-badge&labelColor=0B1630" alt="Release 1.0.0" />
</p>

<p><img src="./assets/badges.svg" alt="T.A.R.M.S. project identity and capability badges" /></p>

<p>
  <a href="#overview"><strong>Overview</strong></a> ·
  <a href="#feature-highlights"><strong>Features</strong></a> ·
  <a href="#quick-start"><strong>Quick Start</strong></a> ·
  <a href="#flowchart-atlas"><strong>Flowcharts</strong></a> ·
  <a href="#architecture"><strong>Architecture</strong></a> ·
  <a href="#device-identity-and-credentials"><strong>Identity</strong></a> ·
  <a href="#pairing-and-session-lifecycle"><strong>Pairing</strong></a> ·
  <a href="#diagnostics-and-guided-screen-sharing"><strong>Diagnostics</strong></a> ·
  <a href="#security"><strong>Security</strong></a> ·
  <a href="#deployment-and-operations"><strong>Deploy</strong></a> ·
  <a href="#documentation"><strong>Docs</strong></a>
</p>

</div>

<table align="center">
  <tr>
    <td align="center">🛡️<br /><sub><b>OWNER CONTROL</b><br />CONSENT FIRST</sub></td>
    <td align="center">🔐<br /><sub><b>ZERO TRUST</b><br />SCOPED ACCESS</sub></td>
    <td align="center">📱<br /><sub><b>NATIVE ANDROID</b><br />VISIBLE ACTIONS</sub></td>
    <td align="center">✈️<br /><sub><b>TELEGRAM</b><br />SUPPORT GATEWAY</sub></td>
    <td align="center">🧾<br /><sub><b>AUDITABLE</b><br />SECRET-REDACTED LOGS</sub></td>
  </tr>
</table>

<p align="center"><sub>T.A.R.M.S. is a guided-support platform, not a covert device-monitoring or arbitrary remote-execution tool.</sub></p>

<table align="center">
  <tr>
    <td align="center"><h3>17</h3><sub>documented Android<br />application screens</sub></td>
    <td align="center"><h3>15</h3><sub>documented Telegram<br />bot commands</sub></td>
    <td align="center"><h3>3</h3><sub>numbered animated<br />architecture / lifecycle flows</sub></td>
    <td align="center"><h3>414</h3><sub>Android tests<br />(68 suites verified)</sub></td>
    <td align="center"><h3>25</h3><sub>backend integration<br />tests verified</sub></td>
  </tr>
</table>

<p align="center"><sub>Test results reflect verified repository unit/Robolectric and Node.js integration runs; live production hosting, TURN media relay, and Telegram BotFather credentials remain external operator responsibilities.</sub></p>

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

<details>
<summary><b>📖 Full table of contents</b></summary>

1. [Overview](#overview) · [What is T.A.R.M.S.?](#what-is-tarms) · [Project Identity](#project-identity) · [Vision and Mission](#vision-and-mission) · [Core Philosophy](#core-philosophy)
2. [Feature Highlights](#feature-highlights) · [Core Platform Capabilities](#core-platform-capabilities)
3. [Quick Start](#quick-start) · [Prerequisites](#prerequisites) · [Get the Source](#get-the-source) · [Build and Verify](#build-and-verify)
4. [Flowchart Atlas](#flowchart-atlas)
5. [Architecture](#architecture) · [System Architecture](#system-architecture) · [System Layers](#system-layers) · [Trust Boundaries](#trust-boundaries) · [Runtime Components](#runtime-components)
6. [Device Identity and Credentials](#device-identity-and-credentials) · [Android Keystore Identity](#android-keystore-identity) · [Credential Vaults](#credential-vaults)
7. [Pairing and Session Lifecycle](#pairing-and-session-lifecycle) · [Pairing](#pairing) · [Scoped Sessions](#scoped-sessions) · [Heartbeat, Refresh and Revocation](#heartbeat-refresh-and-revocation)
8. [Diagnostics and Guided Screen Sharing](#diagnostics-and-guided-screen-sharing) · [Diagnostic Approval](#diagnostic-approval) · [Guided Screen Share](#guided-screen-share)
9. [Android Application](#android-application) · [Application Screens](#application-screens) · [Navigation and Experience](#navigation-and-experience)
10. [Backend and Telegram Gateway](#backend-and-telegram-gateway) · [Backend Runtime](#backend-runtime) · [Service Endpoints](#service-endpoints) · [Telegram Commands](#telegram-commands) · [Persistence and Audit](#persistence-and-audit)
11. [Security](#security) · [Security Model](#security-model) · [Explicitly Excluded Capabilities](#explicitly-excluded-capabilities) · [Secret-Handling Rules](#secret-handling-rules) · [Security Principles](#security-principles)
12. [Configuration](#configuration) · [Android SDK](#android-sdk) · [Backend and Telegram Configuration](#backend-and-telegram-configuration)
13. [Testing and Quality](#testing-and-quality) · [Verification Commands](#verification-commands) · [Reported Test Results](#reported-test-results) · [Quality Boundaries](#quality-boundaries)
14. [Deployment and Operations](#deployment-and-operations) · [Deployment Workflow](#deployment-workflow) · [Production Checklist](#production-checklist) · [Backup and Recovery](#backup-and-recovery)
15. [Documentation](#documentation) · [Completion Reports](#completion-reports) · [Engineering Guides](#engineering-guides)
16. [Repository Layout](#repository-layout)
17. [Visual Identity and Assets](#visual-identity-and-assets) · [Branding Set](#branding-set) · [Flowchart Assets](#flowchart-assets) · [Complete Asset Index](#complete-asset-index)
18. [Troubleshooting and FAQ](#troubleshooting-and-faq) · [Troubleshooting](#troubleshooting) · [Frequently Asked Questions](#frequently-asked-questions)
19. [Known Boundaries and Owner Actions](#known-boundaries-and-owner-actions)
20. [Credits and Acknowledgements](#credits-and-acknowledgements) · [License](#license)

</details>

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Overview

<p align="center"><img src="./assets/social-preview.svg" alt="T.A.R.M.S. social preview artwork" width="100%" /></p>

### What is T.A.R.M.S.?

**T.A.R.M.S. — Telegram-based Android Remote Management System** is a consent-first, zero-trust Android remote diagnostics and guided-support platform. It connects a device owner, a native Android client, a self-contained HTTPS backend, and a Telegram Bot Gateway while keeping authorization and sensitive actions under the device owner's control.

The Android application is built with **Kotlin**, **Jetpack Compose**, and **Material 3**. Its device identity and protected credentials use Android Keystore-backed cryptographic components. The backend is a **Node.js 22.13+ / SQLite** service built on Node's native HTTP, SQLite, and cryptography modules.

T.A.R.M.S. is designed for transparent support: a device owner accepts the Privacy & Consent Charter, pairs the device through a one-time challenge, grants scoped access, and explicitly approves diagnostic requests. Screen sharing is started through Android's user-facing `MediaProjection` flow and runs through a foreground service.

### Project Identity

| Property | Value |
|---|---|
| **Project name** | T.A.R.M.S. |
| **Full name** | Telegram-based Android Remote Management System |
| **Category** | Consent-first Android remote diagnostics and guided support |
| **Tagline** | Control. Connect. Manage. |
| **Android package** | `com.tarms.app` |
| **Application version** | `1.0.0` |
| **Android stack** | Kotlin · Jetpack Compose · Material 3 · AndroidX · Hilt |
| **Backend** | Node.js `22.13+` · `node:http` · `node:sqlite` · `node:crypto` |
| **Persistence** | SQLite with WAL mode and SQL migrations |
| **Support interface** | Telegram Bot Gateway |
| **Founder & Builder** | Shajeduzzaman Enan |
| **Repository** | [T.A.R.M.S.](https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S.) |

### Vision and Mission

> **Vision:** make Android remote support understandable, permission-led, and secure by keeping every sensitive action visible to the device owner.

**Mission:** connect Android device diagnostics and guided support to a familiar Telegram workflow without bypassing Android permissions, hiding capture, or removing the owner's ability to approve, deny, or revoke access.

### Core Philosophy

| Principle | What it means in T.A.R.M.S. |
|---|---|
| **Owner-controlled access** | Consent, pairing, diagnostics, and screen sharing are controlled from the device. |
| **Explicit authorization** | Diagnostic requests present an **Approve / Deny** decision. |
| **Zero-trust pairing** | Pairing codes are single-use and expiring; verification uses signed challenges. |
| **Scoped sessions** | Sessions are short-lived, refreshed, monitored, and revocable. |
| **Fail-closed behavior** | Unpaired, expired, revoked, or offline-unverified sessions do not receive remote scopes. |
| **Protected identity** | ECDSA P-256 device identity keys are held by Android Keystore. |
| **Credential protection** | AES-256-GCM vaults protect Telegram and device-authentication material. |
| **Visible capture** | Screen sharing requires the owner-facing Android `MediaProjection` flow and a foreground service. |
| **No covert control** | Covert capture, harvesting, Accessibility abuse, and arbitrary shell execution are excluded. |

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Feature Highlights

<p align="center"><img src="./assets/headers/features.svg" alt="Feature highlights" width="100%" /></p>

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="./assets/icon-192.png" alt="T.A.R.M.S. device identity" width="86" /><br />
      <b>Device Identity</b><br />
      <sub>ECDSA P-256 identity keys managed through Android Keystore.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="./assets/architecture.svg" alt="T.A.R.M.S. architecture" width="100%" /><br />
      <b>Zero-Trust Pairing</b><br />
      <sub>Single-use expiring pairing codes and signed verification challenges.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="./assets/telegram-chat.svg" alt="Telegram support workflow" width="100%" /><br />
      <b>Telegram Gateway</b><br />
      <sub>Device status, device information, diagnostics, session controls, and revocation commands.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top">
      <img src="./assets/features.svg" alt="T.A.R.M.S. capabilities" width="100%" /><br />
      <b>Owner-Approved Diagnostics</b><br />
      <sub>Visible request details with explicit approval or denial before diagnostic sharing.</sub>
    </td>
    <td align="center" valign="top">
      <img src="./assets/radar.svg" alt="Security monitoring visual" width="100%" /><br />
      <b>Guided Screen Sharing</b><br />
      <sub>Android `MediaProjection` with a user prompt and foreground service.</sub>
    </td>
    <td align="center" valign="top">
      <img src="./assets/logo.svg" alt="Protected T.A.R.M.S. identity" width="86" /><br />
      <b>Auditable Operations</b><br />
      <sub>Structured, secret-redacted activity logs with `SECURITY_ALERT` preservation.</sub>
    </td>
  </tr>
</table>

### Core Platform Capabilities

| Area | Documented capabilities |
|---|---|
| **Android identity** | ECDSA P-256 device identity through Android Keystore. |
| **Credential vaults** | AES-256-GCM protection for Telegram credentials and device authentication material. |
| **Owner 2FA & biometrics** | RFC 6238 TOTP + hashed single-use backup codes + brute-force lockout, Android `BiometricPrompt` gate, time-limited grants, and rule-based security events. |
| **Pairing** | Single-use expiring pairing codes, signed verification challenges, and attempt tracking. |
| **Session management** | Short-lived scoped tokens, refresh, heartbeat, unified timeline, and server expiration sweeper. |
| **Device intelligence & fleet** | Enhanced battery/thermal/uptime health (`B1`), multi-device fleet console (`B2`), consented launcher-only app inventory (`B3`), ConnectivityManager/DNS/HTTPS diagnostics (`B4`), and Canvas telemetry trend charts (`G7`). |
| **Diagnostics & screen share** | Owner-visible request cards (`Approve`/`Deny`), `SupportApprovalModalSheet`, `MediaProjection` foreground sharing, and WebRTC STUN/TURN REST + SDP/ICE signaling (`F1–F3`). |
| **Automation & governance** | `WorkManager` scheduled reports, battery hysteresis alerts, offline grace + recovery notifications, device groups/tags, policy profiles, signed canonical JSON reports, and maintenance windows (`SECURITY_ALERT` never suppressed). |
| **Telegram operations** | `/start`, `/help`, `/menu`, `/devices`, `/status`, `/device_info`, `/diagnostics`, `/session`, `/revoke`, `/uninstall`, `/commands`, `/alerts`, `/security`, `/reports`, `/groups`, plus single-use `cb_<nonce>` inline callbacks and allowlisted command queue. |
| **Backend persistence** | SQLite WAL mode, migrations `001`–`003`, `VACUUM INTO` verified backups, and `PRAGMA integrity_check`. |
| **Operational logging** | Structured JSON logs with secret redaction. |
| **Unified AI orchestration** | `UnifiedAiOrchestrator`, `GoalPlanningEngine` (v2 DAG/cycles/dedup/replan/checkpoints), `AutomationWorkflowEngine` (v2 — 5 templates, pause/resume, timeouts, durable `DataStoreWorkflowCheckpointStore`), `ConversationContextTracker` (v2 — session isolation, TTL, pronoun follow-ups, conflict detection), `TaskMonitoringHub`, and `FailureRecoveryEngine` (10 categories, high-impact retry blocking) — all strictly on top of the single `CommandPipeline`. |
| **Voice & multilingual** | On-device `SpeechRecognitionEngine`, `TextToSpeechEngine`, `VoiceIntelligenceController`, Telegram voice receiver (owner-gated, STT disabled by default), plus English/বাংলা/Banglish/mixed understanding. |
| **Release verification** | Debug lint `0` Fatal / `0` Errors / `0` Hints (`44` benign/frozen warnings); unsigned R8 APK & AAB verified; Mini App verifier pass; public release certificate fingerprints registered for `enanorg-s` (`docs/final/FINAL-PROJECT-CERTIFICATION.md`). |

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Quick Start

<p align="center"><img src="./assets/headers/installation.svg" alt="Installation and verification" width="100%" /></p>

### Prerequisites

| Requirement | Notes |
|---|---|
| **Operating system** | Windows, Linux, or macOS |
| **Android toolchain** | Android SDK and a compatible JDK / Gradle environment |
| **Android SDK variable** | Set `ANDROID_SDK_ROOT` in the environment; do not create `local.properties`. |
| **Backend runtime** | Node.js `22.13+` |
| **Source control** | Git |
| **Telegram** | A bot token configured through the application's secure setup flow and the backend deployment configuration. |

### Get the Source

```bash
git clone https://github.com/shajeduzzamanenan992008inc/T.A.R.M.S..git
cd T.A.R.M.S.
```

### Build and Verify

The commands below are the documented verification commands. In container builds, the supplied instructions use `gradle`; on a developer workstation or CI, use the repository wrapper (`./gradlew`) when present.

**Android — Windows PowerShell**

```powershell
$env:ANDROID_SDK_ROOT = "C:\Android\Sdk"

gradle :app:testDebugUnitTest --console=plain
gradle :app:lintDebug --console=plain
gradle :app:assembleDebug --console=plain
gradle :app:assembleRelease --console=plain
```

**Android — Linux / macOS**

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"

gradle :app:testDebugUnitTest --console=plain
gradle :app:lintDebug --console=plain
gradle :app:assembleDebug --console=plain
gradle :app:assembleRelease --console=plain
```

**Backend**

```bash
npm --prefix backend run check
npm --prefix backend test
```

> [!IMPORTANT]
> This README does not invent a backend start command or environment-variable names. Follow [`docs/backend/BACKEND-SETUP.md`](docs/backend/BACKEND-SETUP.md) and [`docs/backend/DEPLOYMENT.md`](docs/backend/DEPLOYMENT.md) for the checkout's actual runtime configuration.

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Flowchart Atlas

The diagrams below document the three principal flows described by the supplied project README: the system architecture, device pairing and scoped-session lifecycle, and diagnostic approval with guided screen sharing. Each diagram is placed next to the subsystem it explains.

**T.A.R.M.S. visual system:** the diagrams use a deep navy base with cyan for primary control paths, blue for application processing, violet for decisions and service boundaries, emerald for protected data and successful states, amber for owner actions, and crimson for rejection or revocation. The animated GIFs provide a visible moving-route presentation in README renderers that do not display Mermaid SVG animation.

| # | Diagram | Type | Section |
|---|---|---|---|
| **01** | [System Architecture](#flowchart-01-system-architecture) | Component / data-flow | [Architecture](#architecture) |
| **02** | [Pairing and Scoped-Session Lifecycle](#flowchart-02-pairing-and-scoped-session-lifecycle) | Lifecycle | [Pairing and Session Lifecycle](#pairing-and-session-lifecycle) |
| **03** | [Diagnostic Approval and Guided Screen Share](#flowchart-03-diagnostic-approval-and-guided-screen-share) | Approval / capture flow | [Diagnostics and Guided Screen Sharing](#diagnostics-and-guided-screen-sharing) |

> **Renderer compatibility:** the Mermaid source uses edge IDs and class-based dashed-line animation. Mermaid rendering support varies by host and version. The animated GIFs are the visual fallback; the Mermaid source remains available for inspection and editing.

<p align="center"><a href="#readme-top">↑ Back to top</a></p>

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Architecture

<p align="center"><img src="./assets/headers/how-it-works.svg" alt="How T.A.R.M.S. works" width="100%" /></p>

T.A.R.M.S. separates the Android user interface and device-side security responsibilities from the backend's session, pairing, persistence, and Telegram integration responsibilities. The device owner remains the authority for consent and interactive operations.

### System Architecture

#### Flowchart 01: System Architecture

*The owner controls the Android client; the client communicates with the HTTPS backend; the backend persists state and coordinates the Telegram Bot Gateway.*

<p align="center">
  <img src="./assets/flowcharts/system-architecture-animated.gif" alt="Animated T.A.R.M.S. system architecture: owner controls, Android client, backend API, SQLite store and Telegram gateway connected by moving colored routes" width="100%" />
</p>

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#07111F","primaryColor":"#142C46","primaryTextColor":"#F8FAFC","primaryBorderColor":"#38BDF8","lineColor":"#60A5FA","secondaryColor":"#172554","tertiaryColor":"#0F172A","clusterBkg":"#0B1B31","clusterBorder":"#64748B","edgeLabelBackground":"#10243A","fontFamily":"Inter, Segoe UI, Arial, sans-serif"},"flowchart":{"curve":"basis","htmlLabels":true,"nodeSpacing":48,"rankSpacing":60}}}%%
flowchart LR
    OWNER(["DEVICE OWNER"])
    APP["ANDROID CLIENT<br/>Kotlin · Compose · Keystore"]
    API["BACKEND API<br/>Node.js 22.13+ · HTTPS · Policy"]
    DB[("SQLITE STORE<br/>WAL · Pairing · Session State")]
    BOT["TELEGRAM BOT GATEWAY"]

    OWNER t01e01@-->|"consent · approve · revoke"| APP
    APP t01e02@-->|"signed requests"| API
    API t01e03@<-->|"read / write"| DB
    API t01e04@<-->|"bot updates"| BOT
    BOT t01e05@-->|"status · alerts"| OWNER

    classDef nxCore fill:#092B49,stroke:#00E5FF,stroke-width:2.5px,color:#E9FBFF
    classDef nxProcess fill:#102B45,stroke:#3DBCF5,stroke-width:1.8px,color:#E9F6FF
    classDef nxDecision fill:#2B2050,stroke:#B38CFF,stroke-width:2px,color:#F3EDFF
    classDef nxSuccess fill:#0D3B2C,stroke:#3FFFA0,stroke-width:2px,color:#E0FFF0
    classDef nxDanger fill:#451D30,stroke:#FF6688,stroke-width:2px,color:#FFF0F3
    classDef nxData fill:#12352D,stroke:#63E6BE,stroke-width:2px,color:#E1FFF5
    classDef nxExternal fill:#2B2149,stroke:#C4A5FF,stroke-width:2px,color:#F3ECFF
    classDef nxWarning fill:#453116,stroke:#FBBF24,stroke-width:2px,color:#FFF6D6

    %% LOOP-SAFE DASH: 8 + 6 = 14; 72 periods = 1008.
    classDef nxAnimated stroke:#35DCFF,stroke-width:2.8px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedBlue stroke:#60A5FA,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedGreen stroke:#3FFFA0,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedViolet stroke:#A78BFA,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedAmber stroke:#FBBF24,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite

    class OWNER nxWarning
    class APP,API nxCore
    class DB nxData
    class BOT nxExternal
    class t01e01,t01e05 nxAnimatedAmber
    class t01e02 nxAnimated
    class t01e03 nxAnimatedGreen
    class t01e04 nxAnimatedViolet
```

### System Layers

| Layer | Component | Responsibility |
|---|---|---|
| **Owner interaction** | Device owner | Accepts the Privacy & Consent Charter, approves or denies diagnostics, starts screen sharing, and can revoke access. |
| **Presentation** | Native Android app | Displays device status, pairing, support sessions, consent, diagnostics, privacy controls, and activity logs. |
| **Device security** | Android Keystore and vault managers | Holds the device identity key and protects credential material. |
| **Application / API** | Node.js backend | Handles HTTPS requests, enrollment, pairing, sessions, diagnostic queues, and screen-share synchronization. |
| **Persistence** | SQLite | Stores backend state using WAL mode and SQL migrations. |
| **External integration** | Telegram Bot Gateway | Receives supported bot interactions and relays backend-mediated support operations. |

### Trust Boundaries

1. **Android boundary:** private identity material is created and managed using Android Keystore. Telegram credentials and device-authentication material are protected by the documented AES-256-GCM vaults.
2. **Network boundary:** the Android client communicates with the backend over HTTPS. Requests are signed using the device identity workflow described by the project.
3. **Backend boundary:** the backend owns pairing/session state, API policy, persistence, and Telegram integration.
4. **Owner boundary:** diagnostics are not shared merely because a Telegram command was received; the device owner sees the request and chooses **Approve** or **Deny**.
5. **Capture boundary:** screen sharing requires the Android `MediaProjection` prompt and a foreground service.

### Runtime Components

| Component | Documented technology / responsibility |
|---|---|
| Android UI | Kotlin · Jetpack Compose · Material 3 |
| Architecture | Clean Architecture · MVVM · Unidirectional Data Flow |
| Dependency injection | Hilt |
| Navigation | Type-safe Navigation Compose |
| Preferences | Jetpack DataStore |
| Device identity | `AndroidKeyStoreDeviceIdentityManager` |
| Telegram credential vault | `KeystoreTelegramCredentialVault` |
| Device-auth vault | `KeystoreDeviceAuthVault` |
| Screen capture | `MediaProjectionManager` and `ScreenShareForegroundService` |
| Backend HTTP | `node:http` |
| Database | `node:sqlite` |
| Cryptography | `node:crypto` |
| Logging | `src/logger.js` structured JSON logger |

<p align="center"><img src="./assets/architecture.svg" alt="T.A.R.M.S. architecture illustration" width="100%" /></p>

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Device Identity and Credentials

T.A.R.M.S. uses device-bound cryptographic identity and protected credential storage instead of placing sensitive key material in ordinary application configuration.

### Android Keystore Identity

- The Android client creates or verifies an **ECDSA P-256** device identity through `AndroidKeyStoreDeviceIdentityManager`.
- Identity keys are held by **Android Keystore** rather than stored as ordinary application files.
- Pairing uses signed verification challenges tied to the device identity flow.
- The application description states that backup / extraction of the protected identity material is disabled.

### Credential Vaults

| Vault | Protected material | Documented mechanism |
|---|---|---|
| `KeystoreTelegramCredentialVault` | Telegram bot credentials | AES-256-GCM with Android Keystore-backed protection |
| `KeystoreDeviceAuthVault` | Device authentication material | AES-256-GCM with Android Keystore-backed protection |

**Secret-handling rule:** bot tokens, Chat IDs, private keys, and backend secrets must not be hardcoded in source files, `BuildConfig`, Gradle configuration, or logs. Configure live deployment secrets outside source control and use the application’s secure credential workflow for Telegram credentials.

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Pairing and Session Lifecycle

A device is not considered remotely available merely because the Android application is installed. The documented workflow requires owner consent, device identity, a one-time pairing code, a signed challenge, and a scoped session.

### Flowchart 02: Pairing and Scoped-Session Lifecycle

*Consent gates the workflow; pairing is verified before a short-lived session is issued; revocation ends the active support path.*

<p align="center">
  <img src="./assets/flowcharts/consent-lifecycle-animated.gif" alt="Animated T.A.R.M.S. consent, pairing and scoped-session lifecycle" width="100%" />
</p>

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#07111F","primaryColor":"#142C46","primaryTextColor":"#F8FAFC","primaryBorderColor":"#38BDF8","lineColor":"#60A5FA","secondaryColor":"#172554","tertiaryColor":"#0F172A","clusterBkg":"#0B1B31","clusterBorder":"#64748B","edgeLabelBackground":"#10243A","fontFamily":"Inter, Segoe UI, Arial, sans-serif"},"flowchart":{"curve":"basis","htmlLabels":true,"nodeSpacing":42,"rankSpacing":54}}}%%
flowchart TD
    START(["OPEN T.A.R.M.S."])
    CHARTER["Review Privacy & Consent Charter"]
    CONSENT{"Owner accepts?"}
    LOCKED(["Remote features remain locked"])
    ID["Create / verify Keystore device identity"]
    CODE["Request single-use pairing code"]
    VERIFY["Verify signed challenge before expiry"]
    PAIR{"Pairing valid?"}
    DENY(["Fail closed · no session"])
    SESSION["Issue scoped short-lived session"]
    HEARTBEAT["Heartbeat · refresh · scope checks"]
    ACTIVE(["Authorized support session"])
    REVOKE{"Consent revoked / unpair?"}
    TERMINATE(["Revoke session and stop sharing"])

    START t02e01@--> CHARTER
    CHARTER t02e02@--> CONSENT
    CONSENT t02e03@-->|"No"| LOCKED
    CONSENT t02e04@-->|"Yes"| ID
    ID t02e05@--> CODE
    CODE t02e06@--> VERIFY
    VERIFY t02e07@--> PAIR
    PAIR t02e08@-->|"No"| DENY
    PAIR t02e09@-->|"Yes"| SESSION
    SESSION t02e10@--> HEARTBEAT
    HEARTBEAT t02e11@--> ACTIVE
    ACTIVE t02e12@--> REVOKE
    REVOKE t02e13@-->|"Yes"| TERMINATE
    REVOKE t02e14@-->|"No"| HEARTBEAT

    classDef nxCore fill:#092B49,stroke:#00E5FF,stroke-width:2.5px,color:#E9FBFF
    classDef nxProcess fill:#102B45,stroke:#3DBCF5,stroke-width:1.8px,color:#E9F6FF
    classDef nxDecision fill:#2B2050,stroke:#B38CFF,stroke-width:2px,color:#F3EDFF
    classDef nxSuccess fill:#0D3B2C,stroke:#3FFFA0,stroke-width:2px,color:#E0FFF0
    classDef nxDanger fill:#451D30,stroke:#FF6688,stroke-width:2px,color:#FFF0F3
    classDef nxWarning fill:#453116,stroke:#FBBF24,stroke-width:2px,color:#FFF6D6

    classDef nxAnimated stroke:#35DCFF,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedGreen stroke:#3FFFA0,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedAmber stroke:#FBBF24,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite

    class START nxCore
    class CHARTER,ID,CODE,VERIFY,SESSION,HEARTBEAT nxProcess
    class CONSENT,PAIR,REVOKE nxDecision
    class ACTIVE nxSuccess
    class LOCKED,DENY,TERMINATE nxDanger

    %% Positive and normal processing paths animate. Explicit No branches remain static.
    class t02e01,t02e02,t02e04,t02e05,t02e06,t02e07,t02e09,t02e10,t02e11 nxAnimated
    class t02e12,t02e13 nxAnimatedGreen
```

### Pairing

1. The device owner accepts the Privacy & Consent Charter.
2. The Android client creates or verifies its Keystore-backed device identity.
3. The client requests a single-use pairing code.
4. The backend verifies a signed challenge before the pairing code expires.
5. Invalid or expired pairing attempts fail closed and do not create a session.

### Scoped Sessions

- The backend issues short-lived session tokens after successful pairing.
- Session refresh and heartbeat operations keep session state synchronized.
- Remote scopes depend on valid pairing, consent, session state, and policy checks.
- Offline-unverified, expired, unpaired, or revoked states deny remote scopes.

### Heartbeat, Refresh and Revocation

The documented lifecycle includes server clock-skew awareness through `serverTimeEpochMs`, token refresh at `/v1/sessions/refresh`, heartbeat monitoring, and explicit session / device revocation. Revoking consent terminates active pairings, sessions, and screen sharing.

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Diagnostics and Guided Screen Sharing

Diagnostics and screen sharing are separate owner-controlled support actions. A backend request does not silently grant access to device data or the screen.

### Flowchart 03: Diagnostic Approval and Guided Screen Share

*The device owner reviews a request, approves or denies it, and explicitly starts any requested screen-sharing session through Android.*

<p align="center">
  <img src="./assets/flowcharts/diagnostic-approval-animated.gif" alt="Animated T.A.R.M.S. diagnostic approval and guided screen-share workflow" width="100%" />
</p>

```mermaid
%%{init: {"theme":"base","themeVariables":{"background":"#07111F","primaryColor":"#142C46","primaryTextColor":"#F8FAFC","primaryBorderColor":"#38BDF8","lineColor":"#60A5FA","secondaryColor":"#172554","tertiaryColor":"#0F172A","clusterBkg":"#0B1B31","clusterBorder":"#64748B","edgeLabelBackground":"#10243A","fontFamily":"Inter, Segoe UI, Arial, sans-serif"},"flowchart":{"curve":"basis","htmlLabels":true,"nodeSpacing":42,"rankSpacing":54}}}%%
flowchart TD
    REQUEST(["Backend queues diagnostic request"])
    CARD["Android displays request details"]
    DECIDE{"Device owner decision"}
    REJECT(["Request rejected · no data shared"])
    SCOPE["Validate consent, pairing and requested scope"]
    VALID{"Authorization still valid?"}
    BLOCK(["Fail closed · request blocked"])
    SHARE["Share only approved diagnostic data"]
    SCREEN{"Guided screen share requested?"}
    DONE(["Complete and audit the request"])
    PROMPT["Show explicit screen-share prompt"]
    STARTSHARE{"Owner starts foreground share?"}
    FOREGROUND["Foreground MediaProjection session"]
    STOP{"Owner stops or revokes?"}
    END(["Stop capture · revoke scope · audit"])

    REQUEST t03e01@--> CARD
    CARD t03e02@--> DECIDE
    DECIDE t03e03@-->|"Deny"| REJECT
    DECIDE t03e04@-->|"Approve"| SCOPE
    SCOPE t03e05@--> VALID
    VALID t03e06@-->|"No"| BLOCK
    VALID t03e07@-->|"Yes"| SHARE
    SHARE t03e08@--> SCREEN
    SCREEN t03e09@-->|"No"| DONE
    SCREEN t03e10@-->|"Yes"| PROMPT
    PROMPT t03e11@--> STARTSHARE
    STARTSHARE t03e12@-->|"No"| DONE
    STARTSHARE t03e13@-->|"Yes"| FOREGROUND
    FOREGROUND t03e14@--> STOP
    STOP t03e15@-->|"Yes"| END
    STOP t03e16@-->|"No"| FOREGROUND

    classDef nxCore fill:#092B49,stroke:#00E5FF,stroke-width:2.5px,color:#E9FBFF
    classDef nxProcess fill:#102B45,stroke:#3DBCF5,stroke-width:1.8px,color:#E9F6FF
    classDef nxDecision fill:#2B2050,stroke:#B38CFF,stroke-width:2px,color:#F3EDFF
    classDef nxSuccess fill:#0D3B2C,stroke:#3FFFA0,stroke-width:2px,color:#E0FFF0
    classDef nxDanger fill:#451D30,stroke:#FF6688,stroke-width:2px,color:#FFF0F3
    classDef nxWarning fill:#453116,stroke:#FBBF24,stroke-width:2px,color:#FFF6D6

    classDef nxAnimated stroke:#35DCFF,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedGreen stroke:#3FFFA0,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite
    classDef nxAnimatedViolet stroke:#A78BFA,stroke-width:2.6px,stroke-dasharray:8\,6,stroke-dashoffset:1008,animation:dash 24s linear infinite

    class REQUEST nxCore
    class CARD,SCOPE,SHARE,PROMPT,FOREGROUND nxProcess
    class DECIDE,VALID,SCREEN,STARTSHARE,STOP nxDecision
    class DONE nxSuccess
    class REJECT,BLOCK,END nxDanger

    %% Approval / forward paths animate. Deny and explicit No branches remain static.
    class t03e01,t03e02,t03e04,t03e05,t03e07,t03e08,t03e10,t03e11,t03e13,t03e14 nxAnimated
    class t03e15 nxAnimatedGreen
```

### Diagnostic Approval

- A diagnostic request is queued by the backend and shown to the device owner.
- The request card exposes the requested action and owner-facing **Approve / Deny** choices.
- Before sharing, the app and backend validate consent, pairing, and requested scope.
- A denied request shares no diagnostic data; an invalid authorization fails closed.
- Approved diagnostic sharing is limited to the requested and authorized scope.

### Guided Screen Share

- Screen sharing is an explicit, separate support step.
- The owner is shown the Android screen-share prompt and must start the session.
- The implementation uses `MediaProjectionManager` and `ScreenShareForegroundService`.
- The owner can stop or revoke the session; the documented revocation flow stops capture and records the outcome.
- Background screen recording and covert capture are excluded.

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Android Application

<p align="center"><img src="./assets/headers/how-it-works.svg" alt="Android application" width="100%" /></p>

The native Android client is described as a Clean Architecture application using MVVM, Unidirectional Data Flow, Hilt dependency injection, type-safe Navigation Compose, Jetpack DataStore preferences, and a custom Material 3 design system. The listed typography includes Space Grotesk, Plus Jakarta Sans, and JetBrains Mono.

### Application Screens

| # | Screen | Responsibility |
|---|---|---|
| **01** | **Splash** | Animated shield emblem and Keystore-verified routing to the dashboard or Telegram setup. |
| **02** | **Telegram Setup** | First-launch and reconnect onboarding, bot-token visibility toggle, validation, and HTTPS verification. |
| **03** | **Welcome / Onboarding** | Architecture charter and explicit owner-consent gate. |
| **04** | **Main Dashboard** | Telegram bot status, pairing posture, device metrics, and quick actions across management consoles. |
| **05** | **Device Information** | Enhanced health (`batteryHealth`, thermal, uptime, stale badge), Canvas battery/storage trends, and telemetry sample upload. |
| **06** | **Device Pairing** | Keystore identity status, one-time code initiation / verification, attempt counter, and unpair confirmation. |
| **07** | **Remote Support Session** | Scoped session controls, `SupportApprovalModalSheet`, WebRTC ICE/SDP signaling controls, signed canonical JSON reports, and unified timeline. |
| **08** | **Permissions & Privacy** | Runtime / foreground-service permission rationale, consent controls, and excluded-capabilities charter. |
| **09** | **Connection Status** | Telegram transport state, HTTPS backend endpoint configuration, and network inspection. |
| **10** | **Security & Activity Logs** | Filterable, secret-redacted audit trail with `SECURITY_ALERT` preservation. |
| **11** | **Settings** | Bot re-verification / disconnection, theme selection, biometric & inventory consent toggles, `WorkManager` periodic reporting, and alert thresholds. |
| **12** | **About T.A.R.M.S.** | Product identity, version, Android package, and founder attribution. |
| **13** | **Fleet Dashboard** | Multi-device search/filtering, device groups, tags, and policy profile management. |
| **14** | **App Inventory** | Consent-gated launcher applications inventory (`ACTION_MAIN`/`CATEGORY_LAUNCHER`, zero `QUERY_ALL_PACKAGES`) and backend sync. |
| **15** | **Network Diagnostics** | Genuine `ConnectivityManager` inspection, DNS resolution timing, and HTTPS endpoint probe history. |
| **16** | **Command Center** | Allowlisted remote command queue, owner Approval Queue (`BiometricPrompt` + TOTP support), and alert acknowledgment. |
| **17** | **Security Center** | Owner RFC 6238 TOTP 2FA enrollment/verification, `BiometricPrompt` test/toggle, time-limited grants, suspicious rule events, and maintenance windows. |

### Navigation and Experience

The supplied application description identifies:

- Type-safe Navigation Compose with `NavigationBar` / `NavigationRail` presentation.
- Dashboard-first routing after a connected state is verified.
- Telegram setup routing when bot connection is not configured or verified.
- Synchronized diagnostics opt-in between Settings and Permissions & Privacy.
- Visible pairing, session, consent, and screen-sharing controls.
- Dark, Light, and System theme selection.

<p align="center"><img src="./assets/typing.svg" alt="T.A.R.M.S. application and engineering visual" width="100%" /></p>

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Backend and Telegram Gateway

The backend is a self-contained **Node.js `22.13+`** HTTP service. Its documented runtime uses Node's built-in modules rather than a required third-party server framework.

### Backend Runtime

| Module / component | Responsibility |
|---|---|
| `node:http` | HTTP service and request handling. |
| `node:sqlite` | SQLite persistence. |
| `node:crypto` | Cryptographic operations. |
| SQLite WAL mode | Database journal mode for the backend's persistent store. |
| `migrations/001_initial_schema.sql` | Initial database schema migration. |
| HTTP security headers | Baseline HTTP response hardening. |
| `src/logger.js` | Structured JSON logging with secret redaction. |

### Service Endpoints

Only the following endpoint paths are explicitly named in the supplied project README. Other route families are documented at a capability level and should be checked against the API contract before use.

| Endpoint / route family | Documented purpose |
|---|---|
| `GET /v1/health` | Health response. |
| `GET /v1/ready` | Readiness response. |
| `/v1/...` device enrollment routes | Device enrollment and identity-related backend workflow. |
| `/v1/...` pairing challenge routes | Pairing challenge lifecycle and verification. |
| `/v1/...` session routes | Session creation, refresh, heartbeat, and revocation. |
| `/v1/...` diagnostics routes | Diagnostic request queue and owner-approval synchronization. |
| `/v1/...` screen-share routes | Guided screen-share state synchronization. |

> For exact HTTP methods, request schemas, authentication rules, and response bodies, use [`docs/api/API-CONTRACT.md`](docs/api/API-CONTRACT.md). This README intentionally does not manufacture undocumented endpoint names.

### Telegram Commands

| Command | Documented purpose |
|---|---|
| `/start` | Start the bot interaction. |
| `/help` | Show command help. |
| `/menu` | Open interactive inline command center menu backed by single-use `cb_<nonce>` callback tokens. |
| `/devices` | List paired devices and fleet posture. |
| `/status` | Show device and session status. |
| `/device_info` | Request device hardware/battery/network snapshot. |
| `/diagnostics` | Start a diagnostic request workflow. |
| `/session` | Session-related controls. |
| `/revoke` | Revoke access / session. |
| `/uninstall` | Initiate owner-confirmed package uninstall verification flow. |
| `/commands` | View or trigger allowlisted remote command state machine actions. |
| `/alerts` | View and acknowledge active telemetry/offline/security alerts. |
| `/security` | View 2FA posture, time-limited grants, and suspicious rule events. |
| `/reports` | Trigger or inspect signed canonical JSON diagnostic reports. |
| `/groups` | List fleet device groups and policy summaries. |

### Persistence and Audit

The backend uses SQLite with WAL mode and an initial SQL migration at `migrations/001_initial_schema.sql`. The structured logger at `src/logger.js` is described as secret-redacting, and the Android activity log preserves `SECURITY_ALERT` events. The supplied README does not enumerate every database table or audit event schema; refer to the database and API documentation for those exact contracts.

<p align="center"><img src="./assets/telegram-chat.svg" alt="Telegram Bot Gateway interaction illustration" width="100%" /></p>

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Security

<p align="center"><img src="./assets/headers/security.svg" alt="Security" width="100%" /></p>

T.A.R.M.S. is designed around explicit device-owner control, Android platform permissions, backend authorization, scoped sessions, and secret-protected storage.

### Security Model

| Security area | Documented behavior |
|---|---|
| **Consent gate** | Registration, pairing, diagnostics, and guided screen share remain locked until the Privacy & Consent Charter is accepted. |
| **Identity** | ECDSA P-256 device identity keys are managed by Android Keystore. |
| **Credential storage** | AES-256-GCM vaults protect Telegram credentials and device-authentication material. |
| **Pairing** | Pairing codes are single-use and expiring; signed challenges are verified before expiry. |
| **Sessions** | Short-lived scoped sessions are refreshed and monitored. |
| **Fail-closed access** | Unpaired, expired, unconsented, revoked, or offline-unverified states deny remote scopes. |
| **Revocation** | Revoking consent terminates active pairings, sessions, and screen sharing. |
| **Diagnostics** | The device owner explicitly approves or denies each diagnostic request. |
| **Screen sharing** | A visible Android `MediaProjection` prompt and foreground service are required. |
| **Logging** | Structured logs redact secrets; `SECURITY_ALERT` records are preserved. |

### Explicitly Excluded Capabilities

The project description explicitly excludes the following behaviors:

- Covert camera or microphone capture.
- Background screen recording.
- SMS, call, contact, or notification harvesting.
- Accessibility-service abuse.
- Overlays used for covert control.
- Device Admin uninstall locks.
- Arbitrary shell execution.

### Secret-Handling Rules

1. Do not place Telegram bot tokens or Chat IDs in source code.
2. Do not hardcode private keys or backend secrets.
3. Do not place secrets in `BuildConfig`, Gradle configuration, or logs.
4. Keep production secrets in the deployment environment and out of source control.
5. Use the Android secure setup / vault flow for Telegram credentials.
6. Redact tokens, credentials, and authentication material from diagnostics and operational logs.

### Security Principles

- **Least privilege:** grant only the scope needed for the approved support action.
- **Explicit consent:** do not infer authorization from bot connectivity or device pairing alone.
- **Fail closed:** reject requests when session, consent, or verification state cannot be established.
- **Visible operation:** interactive support actions are disclosed to the device owner.
- **Revocability:** owner revocation stops active support access.
- **No covert access:** capabilities excluded by the project remain outside the product's documented scope.

<p align="center"><img src="./assets/radar.svg" alt="T.A.R.M.S. security and monitoring visual" width="100%" /></p>

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Configuration

### Android SDK

The supplied build instructions explicitly say to configure `ANDROID_SDK_ROOT` in the environment and **not** to create `local.properties`.

**Windows PowerShell**

```powershell
$env:ANDROID_SDK_ROOT = "C:\Android\Sdk"
```

**Linux / macOS**

```bash
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
```

Replace the example SDK location with the actual SDK installation path on the machine.

### Backend and Telegram Configuration

- Use Node.js `22.13+` for the backend.
- Configure the production backend environment by following [`docs/backend/BACKEND-SETUP.md`](docs/backend/BACKEND-SETUP.md) and [`docs/backend/DEPLOYMENT.md`](docs/backend/DEPLOYMENT.md).
- Configure the Telegram bot through the documented owner setup workflow and the deployed Bot Gateway.
- Do not commit bot tokens, Chat IDs, signing material, or backend secrets.
- Do not infer environment-variable names from this README; use the actual configuration contract in the checkout.

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Testing and Quality

### Verification Commands

**Android unit / Robolectric tests**

```bash
gradle :app:testDebugUnitTest --console=plain
```

**Android lint**

```bash
gradle :app:lintDebug --console=plain
```

**Debug APK**

```bash
gradle :app:assembleDebug --console=plain
```

**R8-minified release APK**

```bash
gradle :app:assembleRelease --console=plain
```

**Backend syntax / configuration check and tests**

```bash
npm --prefix backend run check
npm --prefix backend test
```

### Verified Test & Build Results

| Verification area | Verified result | Qualification |
|---|---:|---|
| Android JVM / Robolectric (`:app:testDebugUnitTest`) | **116 tests across 22 suites (0 failures)** | Verified locally via Robolectric, MockWebServer, and WorkManagerTestInitHelper. |
| Android lint (`:app:lintDebug`) | **0 errors** | Verified locally via Android Lint (`lint-results-debug.xml`). |
| Debug APK (`:app:assembleDebug`) | **Built successfully** | Verified locally. |
| R8-minified release APK (`:app:assembleRelease`) | **Built successfully (unsigned)** | Verified locally; production release keystore signing remains owner-managed. |
| Backend syntax & integration (`npm --prefix backend run check && npm --prefix backend test`) | **14 / 14 passing** | Verified locally against `node:sqlite` and mocked Telegram fetch transport. |

### Quality Boundaries

Local test suites verify Android UI, ViewModels, repositories, cryptography, SQLite migrations, automation rules, WebRTC signaling, and Telegram command-center workflows using local test doubles (`MockWebServer`, mocked Telegram HTTP transport, Robolectric). Deploying the cloud backend with TLS, configuring a live Telegram BotFather token, deploying a `coturn` TURN relay, integrating a native `org.webrtc` binary for live P2P remote video encoding/recording, and physical-device QA remain external owner responsibilities.

<p align="center"><img src="./assets/typing.svg" alt="T.A.R.M.S. engineering and development visual" width="100%" /></p>

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Deployment and Operations

<p align="center"><img src="./assets/headers/commands.svg" alt="Operations and commands" width="100%" /></p>

The repository documentation separates code-level implementation from owner-operated production setup. A working local build does not by itself mean the backend is deployed or the Telegram integration is live.

### Deployment Workflow

1. Prepare the production Node.js `22.13+` runtime and backend environment.
2. Configure the persistent backend storage and database migration plan.
3. Deploy the backend service over HTTPS.
4. Configure the live Telegram bot token and webhook / poller operation.
5. Configure Android release signing.
6. Run the Android and backend verification commands.
7. Perform physical-device QA for pairing, consent, diagnostic approval, revocation, and screen sharing.

### Production Checklist

| Action | Ownership / status described by the supplied README |
|---|---|
| Backend cloud deployment | Owner action required. |
| Live Telegram bot token and webhook / poller | Owner action required. |
| Release keystore signing | Owner action required. |
| Physical Android device QA | Owner action required. |
| Source-code secret review | Keep secrets out of the repository and logs. |
| API readiness | Verify through the documented `/v1/ready` endpoint after deployment. |

### Backup and Recovery

The supplied project README identifies SQLite persistence and `migrations/001_initial_schema.sql`, but it does not define a production backup schedule, retention window, recovery-point objective, or recovery-time objective. Establish those operational policies for the chosen hosting environment before production use; do not assume they are configured by this README.

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Documentation

### Completion & Expansion Reports

- [Repository Audit](docs/roadmap/01_repository_audit.md)
- [Implementation Roadmap](docs/roadmap/02_implementation_roadmap.md)
- [Final Completion Matrix (`B1–G8`)](docs/final/01_final_completion_matrix.md)
- [Verification Report](docs/final/02_verification_report.md)
- [Production Readiness & External Gaps](docs/final/03_production_readiness_and_gaps.md)
- [Device Intelligence (`B1–B4`, `G7`)](docs/features/device_intelligence.md)
- [Telegram Command Center (`C1–C4`, `G5`)](docs/features/telegram_command_center.md)
- [Security, 2FA & Biometrics (`D1–D4`)](docs/features/security_and_2fa.md)
- [Automation & Alerts (`E1–E4`)](docs/features/automation_and_alerts.md)
- [Remote Support & WebRTC Signaling (`F1–F4`)](docs/features/remote_support_and_webrtc.md)
- [Premium Features (`G1–G8`)](docs/features/premium_features.md)
- [Master Completion Report](docs/completion/MASTER-COMPLETION-REPORT.md)
- [File Implementation Matrix](docs/completion/FILE-IMPLEMENTATION-MATRIX.md)
- [Feature Verification Matrix](docs/completion/FEATURE-VERIFICATION-MATRIX.md)
- [Known Limitations](docs/completion/KNOWN-LIMITATIONS.md)
- [Owner Action Required](docs/completion/OWNER-ACTION-REQUIRED.md)

### Engineering Guides

### Architecture and Security

- [Architecture Overview](docs/architecture/ARCHITECTURE.md)
- [System Architecture](docs/architecture/SYSTEM-ARCHITECTURE.md)
- [Security Architecture](docs/architecture/SECURITY-ARCHITECTURE.md)
- [Security Audit](docs/security/SECURITY-AUDIT.md)
- [Threat Model](docs/security/THREAT-MODEL.md)

### Backend and API

- [Backend Setup](docs/backend/BACKEND-SETUP.md)
- [Database Schema](docs/backend/DATABASE-SCHEMA.md)
- [Backend Deployment](docs/backend/DEPLOYMENT.md)
- [HTTP API Contract](docs/api/API-CONTRACT.md)

### Android, Testing and Release

- [Android Setup](docs/android/ANDROID-SETUP.md)
- [Testing Guide](docs/testing/TESTING-GUIDE.md)
- [Release Guide](docs/release/RELEASE-GUIDE.md)

### Telegram and Operations

- [Telegram Setup Guide](docs/telegram/TELEGRAM-SETUP.md)
- [Troubleshooting](docs/operations/TROUBLESHOOTING.md)
- [Project Roadmap](docs/roadmap/PROJECT-ROADMAP.md)

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Repository Layout

The following paths are explicitly referenced by the supplied project README and implementation summary. This is a responsibility map, not a claim that every individual file has been independently inspected during this documentation pass.

| Path | Role |
|---|---|
| `app/` | Native Android application. |
| `backend/` | Node.js HTTPS API, Telegram Bot Gateway, persistence, and backend tests. |
| `docs/` | Completion reports, architecture, API, backend, Android, testing, release, security, Telegram, operations, and roadmap documentation. |
| `jadx-report.json` | Preserved read-only legacy reference artifact. |
| `resources/` | Preserved read-only legacy resource reference artifacts. |
| `sources/` | Preserved read-only legacy source reference artifacts. |
| `smali/` | Preserved read-only legacy disassembly reference artifacts. |
| `assets/` | Project-wide brand artwork, documentation illustrations, and README flowchart media. |

**Legacy reference boundary:** `jadx-report.json`, `resources/`, `sources/`, and `smali/` are described as preserved audit references and isolated from application builds and packaging. They are not presented as active runtime components.

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Visual Identity and Assets

### Branding Set

| Asset | Purpose |
|---|---|
| `assets/logo.svg` | T.A.R.M.S. emblem. |
| `assets/logo-wordmark.svg` | Horizontal wordmark lockup. |
| `assets/banner.svg` | README hero banner. |
| `assets/social-preview.svg` / `.png` | Repository social-preview artwork. |
| `assets/badges.svg` | Project capability badges. |
| `assets/favicon.svg` and PNG / ICO variants | Browser and application icon variants. |
| `assets/icon-192.png` / `icon-512.png` | Application icon sizes. |
| `assets/divider.svg` / `divider-pulse.svg` | Static and animated section dividers. |
| `assets/features.svg` | Feature overview illustration. |
| `assets/architecture.svg` | Architecture illustration. |
| `assets/radar.svg` | Security / monitoring illustration. |
| `assets/telegram-chat.svg` | Telegram interaction illustration. |
| `assets/typing.svg` | Development activity illustration. |
| `assets/footer.svg` | README footer artwork. |

### Flowchart Assets

| Asset | Diagram |
|---|---|
| `assets/flowcharts/system-architecture-animated.gif` | Flowchart 01 — System Architecture. |
| `assets/flowcharts/consent-lifecycle-animated.gif` | Flowchart 02 — Pairing and Scoped-Session Lifecycle. |
| `assets/flowcharts/diagnostic-approval-animated.gif` | Flowchart 03 — Diagnostic Approval and Guided Screen Share. |

The original asset archive is preserved alongside the README. The three flowchart GIFs are additional README media and do not replace the editable Mermaid source blocks.

### Complete Asset Index

- **Brand identity:** logo, wordmark, banner, social preview, favicon, app icons.
- **Section headers:** commands, contributing, features, how it works, installation, license, roadmap, and security.
- **Illustrations:** architecture, feature overview, radar, Telegram chat, typing / development, and footer.
- **Dividers and badges:** animated badges, static divider, and pulse divider.
- **Flowchart media:** three animated GIFs for architecture, pairing / sessions, and diagnostic approval / screen sharing.

<p align="center"><img src="./assets/footer.svg" alt="T.A.R.M.S. closing footer artwork" width="100%" /></p>

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Troubleshooting and FAQ

### Troubleshooting

| Symptom | Checks |
|---|---|
| Android build cannot locate the SDK | Set `ANDROID_SDK_ROOT` to the installed SDK directory. Do not create `local.properties` for this project workflow. |
| Backend is not responding | Check the deployed backend environment and HTTPS endpoint; use `GET /v1/health` and `GET /v1/ready` for the documented health / readiness checks. |
| Pairing verification fails | Confirm the pairing code has not expired or been used, verify device identity, and check server clock synchronization. |
| A remote action is denied | Confirm consent, pairing, session validity, and requested scope. The system is designed to fail closed when authorization cannot be verified. |
| A diagnostic request is not shared | Open the Android request card and explicitly approve it; denied requests are not shared. |
| Guided screen sharing does not start | The device owner must respond to the Android `MediaProjection` prompt and start the foreground sharing flow. |
| Telegram integration is offline | Verify the configured bot credentials and deployed Bot Gateway / webhook or poller setup without exposing the token in logs. |

### Frequently Asked Questions

**Does Telegram connectivity automatically authorize device access?**

No. Telegram is the support interface. Pairing, consent, session checks, diagnostic approval, and Android screen-share permissions remain separate controls.

**Can a diagnostic request silently capture the screen?**

No. Guided screen sharing is a separate owner-prompted `MediaProjection` flow using a foreground service.

**Can access be revoked?**

Yes. The documented consent-revocation flow terminates active pairings, sessions, and screen sharing.

**Does T.A.R.M.S. provide arbitrary shell execution?**

No. Arbitrary shell execution is explicitly excluded from the documented product scope.

**Are the backend production deployment and live Telegram bot already verified by this README?**

No. Backend cloud deployment, live bot token / webhook or poller configuration, release signing, and physical-device QA are listed as owner actions.

<p align="center"><img src="./assets/divider.svg" alt="" width="100%" /></p>

## Known Boundaries and Owner Actions

The documented implementation and the production environment are different scopes. The supplied README lists these actions as outside the repository implementation summary:

- Deploy the backend service to the production cloud environment.
- Configure the live Telegram bot token and webhook / poller operation.
- Configure release keystore signing.
- Perform physical-device QA.

The supplied material does not establish that these production actions have been completed. This README therefore does not label the live service, live Telegram integration, signed release, or physical-device validation as complete.

The documentation also does not specify a production hosting provider, backup retention policy, service-level objective, or incident-response rota. These should be defined by the service owner before production operation.

<p align="center"><img src="./assets/divider-pulse.svg" alt="" width="100%" /></p>

## Credits and Acknowledgements

- **Product:** T.A.R.M.S. — Telegram-based Android Remote Management System.
- **Tagline:** Control. Connect. Manage.
- **Founder & Builder:** Shajeduzzaman Enan.
- **Android:** Kotlin · Jetpack Compose · Material 3 · AndroidX · Hilt · OkHttp / Retrofit · DataStore.
- **Backend:** Node.js `22.13+` · `node:sqlite` · `node:http` · `node:crypto`.
- **Integration:** Telegram Bot API.
- **Design assets:** T.A.R.M.S. logo, wordmark, banners, icons, section headers, illustrations, and animated flowchart media included in `assets/`.

<p align="center">
  <img src="./assets/logo.svg" alt="T.A.R.M.S. emblem" width="112" />
</p>

<p align="center"><sub>Built around device-owner consent, scoped authorization, transparent support, and revocable access.</sub></p>

### License & Release Documents

- **License:** [`LICENSE`](./LICENSE) — **T.A.R.M.S. Public Attribution Non-Commercial License Version 1.1 (`TARMS-PANC-1.1`)** (note Section 2.2 excludes legacy read-only APK reference directories `jadx-report.json`, `resources/`, `sources/`, and `smali/`).
- **Privacy Policy:** [`PRIVACY_POLICY.md`](./PRIVACY_POLICY.md)
- **Security Policy:** [`SECURITY.md`](./SECURITY.md)
- **Changelog:** [`CHANGELOG.md`](./CHANGELOG.md)
- **Release & Distribution Guide:** [`docs/release/RELEASE-GUIDE.md`](./docs/release/RELEASE-GUIDE.md)
- **Google Play Store Listing Package:** [`docs/release/PLAY-STORE-LISTING.md`](./docs/release/PLAY-STORE-LISTING.md)
- **GitHub Public Release v1.0.0 Checklist:** [`docs/release/GITHUB-PUBLIC-RELEASE-FINAL.md`](./docs/release/GITHUB-PUBLIC-RELEASE-FINAL.md)

<p align="center"><a href="#readme-top">↑ Back to top</a></p>
