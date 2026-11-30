# T.A.R.M.S. — Phase 2 Asset Integration Matrix

**Package:** `com.tarms.app` | **Founder & Builder:** Shajeduzzaman Enan  
**Reference Inventory:** `docs/ui-redesign/ASSET-INVENTORY.md` (31 Active Android `res/` files, 33 `/assets/` source files)

---

## 1. Phase 2 Android Drawable, Font, WebP & Animation Resource Mapping

| Asset / Resource | Origin / Derivation | Format & Size | Integrated Screens & Components | Purpose in UI |
| :--- | :--- | :--- | :--- | :--- |
| `app/src/main/res/drawable/ic_tarms_emblem.xml` | Derived from `assets/logo.svg` | VectorDrawable (`48dp`, `1.1 KiB`) | `DashboardScreen` (`TARMSAppTopBar` `leadingContent`), `TarmsNavigationChrome` (`TARMSNavigationRail`), `TarmsAnimations` | Branded geometric shield mark without crowding top bar titles |
| `app/src/main/res/drawable/ic_tarms_terminal.xml` | Derived from `assets/features.svg` (terminal frame) | VectorDrawable (`24dp`, `873 B`) | `TelegramSetupScreen`, `OnboardingScreen`, `DashboardScreen`, `AuditLogsScreen`, `AboutScreen` | Represents bot gateway command relay, API execution, and system audit events |
| `app/src/main/res/drawable/ic_tarms_radar_node.xml` | Derived from `assets/radar.svg` (node & orbital ring) | VectorDrawable (`24dp`, `856 B`) | `ConnectionStatusScreen`, `OnboardingScreen`, `DashboardScreen`, `AuditLogsScreen`, `AboutScreen` | Represents network health, telemetry discovery, and peer connectivity |
| `app/src/main/res/drawable/ic_tarms_shield_check.xml` | Derived from `assets/features.svg` (shield guard) | VectorDrawable (`24dp`, `668 B`) | `OnboardingScreen`, `AuditLogsScreen`, `AboutScreen` | Represents zero-trust Keystore verification, operator consent, and fail-closed security |
| `app/src/main/res/drawable/ic_tarms_pulse_wave.xml` | Derived from `assets/features.svg` / `divider-pulse.svg` | VectorDrawable (`24dp`, `545 B`) | `DeviceInfoScreen`, `ConnectionStatusScreen`, `AuditLogsScreen`, `AboutScreen` | Represents live heartbeat, battery/RAM telemetry cadence, and diagnostic probes |
| `app/src/main/res/drawable-nodpi/tarms_hero_banner.webp` | Optimized WebP export of `assets/banner.png` (`1.33 MiB` -> `34.7 KiB`) | WebP (`960x300 px`) | `OnboardingScreen`, `AboutScreen` | Compact dark-midnight command hero header with zero multi-megabyte APK bloat |
| `app/src/main/res/drawable-nodpi/tarms_logo_emblem.webp` | Optimized WebP export of `assets/logo.png` (`584.8 KiB` -> `26.4 KiB`) | WebP (`384x384 px`) | `SplashScreen` / branded visual emblem slot | High-detail metallic emblem artwork |
| `app/src/main/res/drawable-nodpi/tarms_logo_wordmark.webp` | Optimized WebP export of `assets/logo-wordmark.png` (`296.6 KiB` -> `31.8 KiB`) | WebP (`780x250 px`) | `SplashScreen`, `AboutScreen` | Official crisp T.A.R.M.S. wordmark lockup |
| `app/src/main/res/anim/tarms_startup_enter.xml` | Custom Android window transition XML | View Anim (`300ms` / `320ms`) | `res/values/themes.xml` (`Theme.Tarms` window animations) | Smooth `0.96 -> 1.0` scale & fade entry tuned for responsive launch |
| `app/src/main/res/anim/tarms_shutdown_exit.xml` | Custom Android window transition XML | View Anim (`280ms` / `320ms`) | `res/values/themes.xml` (`Theme.Tarms` window animations) | Clean `1.0 -> 0.96` scale & fade exit tuned for responsive task dismissal |
| `app/src/main/res/font/space_grotesk.ttf` | Local Google Font bundle | TTF (`31.2 KiB`) | `Type.kt` (`Display`, `Headline`, `Title` typography scale) | Technical geometric display typography |
| `app/src/main/res/font/plus_jakarta_sans.ttf` | Local Google Font bundle | TTF (`28.8 KiB`) | `Type.kt` (`Body`, `Label` typography scale) | High-legibility body and form control text |
| `app/src/main/res/font/jetbrains_mono.ttf` | Local Google Font bundle | TTF (`56.1 KiB`) | `Type.kt` (`Mono` pairing codes, URLs, session IDs, fingerprints, timestamps) | Unambiguous character spacing for cryptographic fingerprints & pairing codes |
| `mipmap-*/ic_launcher*.png` & `mipmap-anydpi-v26/ic_launcher*.xml` | Generated adaptive icon pipeline from brand shield | Adaptive XML + PNGs (`mdpi`–`xxxhdpi`) | `AndroidManifest.xml` (`@mipmap/ic_launcher`, `@mipmap/ic_launcher_round`) | Consistent Midnight Navy + Electric Cyan launcher badge across all Android densities |

---

## 2. Repository `/assets/` Visual Architecture Mapping into Compose

| Source `/assets/` File | How Integrated into Android App (Without Shipping Heavy Unneeded SVGs) |
| :--- | :--- |
| `assets/architecture.svg` | Synthesized into `TarmsArchitectureFlowVisual` composable (`TarmsAnimations.kt`): 4-hop animated relay (`Operator` -> `Bot API` -> `HTTPS Core` -> `Android`) rendered cleanly on `ConnectionStatusScreen` and `AboutScreen`. |
| `assets/radar.svg` | Synthesized into `TarmsRadarSweep` Canvas visual + `ic_tarms_radar_node.xml` integrated on `SplashScreen`, `DashboardScreen`, `DeviceInfoScreen`, `RemoteSessionScreen`, and `PairingScreen`. |
| `assets/telegram-chat.svg` | Synthesized into `TarmsTelegramBridgeVisual` animated 3-node link on `TelegramSetupScreen`, `ConnectionStatusScreen`, and `AboutScreen`. |
| `assets/divider-pulse.svg` & `assets/divider.svg` | Synthesized into `TarmsPulseDivider` animated energy beam used across `SplashScreen`, `DeviceInfoScreen`, `AuditLogsScreen`, and `RemoteSessionScreen`. |
| `assets/features.svg` | Four core glyphs extracted cleanly into `ic_tarms_terminal.xml`, `ic_tarms_pulse_wave.xml`, `ic_tarms_shield_check.xml`, and `ic_tarms_radar_node.xml`. |
| `assets/banner.png`, `assets/logo.png`, `assets/logo-wordmark.png` | Compressed from `2.2 MiB` raw PNGs down to `92.9 KiB` total WebP drawables (`tarms_*_webp` in `drawable-nodpi/`). |

---

## 3. Legacy Archive Isolation (`/resources/res/`)

- All legacy decompiled reference files in `/resources/res/` remain completely isolated from `app/src/main/res/`.
- Zero files from `/resources/res/` are compiled into `app-debug.apk` or `app-release-unsigned.apk`.
- Automated asset scan confirms **31/31** files inside `app/src/main/res/` are **Active** (0 unused or orphaned assets).
