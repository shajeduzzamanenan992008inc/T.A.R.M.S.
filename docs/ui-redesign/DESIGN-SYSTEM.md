# T.A.R.M.S. Design System Specification

**Theme Identity:** Dark Cybersecurity Control-Center + Accessible High-Contrast Light Theme  
**Implementation:** `com.tarms.app.presentation.theme` (`TARMSColors.kt`, `Color.kt`, `Theme.kt`, `Type.kt`, `Shape.kt`) — backed by `object TARMSColors` exposing custom Compose `DarkColorScheme` and `LightColorScheme`.

---

## 1. Color System (`Color.kt` & `Theme.kt`)

### Dark Cybersecurity Palette (Default)
| Role | `TARMSColors` Token / Alias | Hex | Usage |
| :--- | :--- | :--- | :--- |
| Background | `TARMSColors.Background` / `TarmsBgPrimary` | `#070B14` | Root Scaffold & window background |
| Secondary Background | `TARMSColors.SecondaryBackground` / `TarmsBgSecondary` | `#0D1422` | Secondary backdrop & low-elevation containers |
| Surface | `TARMSColors.Surface` / `TarmsSurfaceElevated` | `#121D30` | Standard `TARMSCard`, navigation chrome, and `ColorScheme.surface` |
| Surface Highlight | `TARMSColors.SurfaceHighlight` / `TarmsSurfaceHighlight` | `#182640` | Dialogs & focused cards |
| Primary Accent | `TARMSColors.PrimaryAccent` / `TarmsCyan` | `#00D9FF` | Primary actions, active telemetry, brand HUD highlights |
| Secondary Accent | `TARMSColors.SecondaryAccent` / `TarmsElectricBlue` | `#557BFF` | Secondary accents, orbital arcs |
| Success | `TARMSColors.Success` / `TarmsSuccess` | `#29D391` | Verified bot/session/consent status |
| Warning | `TARMSColors.Warning` / `TarmsWarning` | `#FFB547` | Pending checks, disconnected/consent notices |
| Error | `TARMSColors.Error` / `TarmsError` | `#FF5577` | Fail-closed blocks, revocation, destructive actions |
| Primary Text | `TARMSColors.PrimaryText` / `TarmsTextPrimary` | `#F2F6FF` | High-contrast body & headlines |
| Secondary Text | `TARMSColors.SecondaryText` / `TarmsTextSecondary` | `#9AAAC3` | Metadata, subtitles, captions |
| Border / Divider | `TARMSColors.BorderOutline` / `TarmsOutline` | `#22324F` / `#18243A` | Crisp 1dp card outlines |

### Light Theme Palette (`ThemePreference.LIGHT` / System Light)
Provides full `>= 4.5:1` text contrast over `#F3F7FC` canvas and `#FFFFFF` elevated cards with `#006B8F` primary cyan-blue and `#2C54D6` secondary accent.

---

## 2. Typography Hierarchy (`Type.kt`)

- **Display & Headings (`SpaceGroteskFamily`):** `displayMedium` (`38sp`), `displaySmall` (`30sp`), `headlineMedium` (`24sp`), `headlineSmall` (`20sp`), `titleLarge` (`18sp`), `labelLarge` (`13sp`).
- **Body & UI Copy (`PlusJakartaSansFamily`):** `titleMedium` (`15sp`), `bodyLarge` (`15sp`), `bodyMedium` (`13sp`), `bodySmall` (`12sp`).
- **Telemetry & Cryptographic Identifiers (`JetBrainsMonoFamily`):** `labelMedium` (`11sp`), `labelSmall` (`10sp`), and `KeyValueRow(..., monospaceValue = true)` for Device IDs, ECDSA fingerprints, countdowns, and timestamps.

---

## 3. Shape, Spacing & Reusable Component Library

### Spacing & Shapes
- `TarmsSpacing`: `xs = 4.dp`, `sm = 8.dp`, `md = 16.dp`, `lg = 24.dp`, `xl = 32.dp`, `screenHorizontal = 16.dp`, `sectionGap = 14.dp`.
- `TarmsShapes`: `extraSmall = 8.dp`, `small = 12.dp`, `medium = 18.dp`, `large = 24.dp`, `extraLarge = 30.dp`.

### Component Catalog (`presentation/components/`)
- **`TARMSCard` / `HudSurfaceCard`**: Tinted 1dp-bordered container with animated accent borders when highlighted.
- **`TARMSGlassPanel`**: Gradient glass surface (`glassSurface` → `navyBackdrop`) with semantic border glow for primary actions, consent gates, and pending approvals.
- **`TARMSButton` / `TARMSIconButton`**: `PRIMARY`, `SECONDARY`, `DANGER`, `SUBTLE` styles with 48dp minimum touch targets and spring press scale.
- **`TARMSStatusIndicator` / `TARMSConnectionBadge`**: Semantic status pills with optional reduced-motion-safe heartbeat dot pulse.
- **`TARMSDeviceCard`**: Dedicated hardware card with `PhoneAndroid` icon badge, OS summary, and live transport pill.
- **`TARMSInputField`**: Outlined text input with focused cyan border, error styling, and leading/trailing icon slots.
- **`TARMSLoadingIndicator` / `TARMSEmptyState` / `TARMSErrorState` / `TARMSAnimatedDialog`**: Consistent branded feedback states and animated modals.
- **`TARMSAppTopBar` / `TARMSBottomNavigation` / `TARMSNavigationRail`**: Edge-to-edge system chrome switching automatically from bottom bar (`Compact`) to branded `NavigationRail` (`Medium` / `Expanded`).
