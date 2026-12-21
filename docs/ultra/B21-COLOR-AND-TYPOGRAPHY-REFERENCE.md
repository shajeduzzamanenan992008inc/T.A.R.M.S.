# B21 — Color & Typography Reference

- **Timestamp (UTC):** `2026-12-21T17:45:15Z`
- **Source of Truth:** `app/src/main/java/com/tarms/app/presentation/theme/TARMSColors.kt`, `app/src/main/java/com/tarms/app/presentation/brand/TARMSBrandSystem.kt`, `mini-app/styles.css`

## OMEGA Cosmic Palette (B21)

| Token Name | Hex | Role |
|---|---|---|
| `OmegaVoid` | `#050711` | Primary deep-space canvas background |
| `OmegaDeepSpace` | `#090E1D` | Secondary atmospheric layer / hero surface |
| `OmegaCosmicNavy` | `#101A32` | Elevated card & glass surface base |
| `OmegaElectricCyan` | `#00E5FF` | Primary interactive accent & active glow |
| `OmegaQuantumBlue` | `#477BFF` | Secondary accent, validation, voice processing |
| `IntelligenceViolet` | `#9B5CFF` | AI thinking & intent recognition accent |
| `AuroraMagenta` | `#E45BFF` | Subtle neural aurora gradient stop |
| `OmegaEmerald` | `#25E6A5` | Ready / connected / completed semantic state |
| `OmegaSolarAmber` | `#FFBD59` | Confirmation needed / warning / reconnecting |
| `OmegaPlasmaRed` | `#FF526B` | Action failed / error semantic state |
| `OmegaPureIce` | `#F4F8FF` | High-contrast primary typography |
| `OmegaSoftSilver` | `#AAB7D0` | Secondary muted metadata & subtitles |

## Backward-Compatible Legacy Palette (`TARMSColors`)

Preserved verbatim to protect existing UI regression tests (`DesignSystemAndRedesignRobolectricTest.kt:279-297`):
- `Background`: `#070B14`, `SecondaryBackground`: `#0D1422`, `Surface`: `#121D30`
- `PrimaryAccent`: `#00D9FF`, `SecondaryAccent`: `#557BFF`
- `Success`: `#29D391`, `Warning`: `#FFB547`, `Error`: `#FF5577`
- `PrimaryText`: `#F2F6FF`, `SecondaryText`: `#9AAAC3`

## Gradient Tokens (`TarmsGradients`)

- `CosmicHorizon`: `OmegaVoid` → `OmegaDeepSpace` → `OmegaCosmicNavy` (vertical)
- `QuantumFlow`: `OmegaElectricCyan` → `OmegaQuantumBlue` (horizontal)
- `NeuralAurora`: `OmegaElectricCyan` → `IntelligenceViolet` → `AuroraMagenta` (horizontal)
- `ElectricPulse`: `OmegaElectricCyan` → `OmegaEmerald` (horizontal)
- `DeepNebula`: `OmegaDeepSpace` → `#161838` → `OmegaDeepSpace` (linear)
- `SuccessEnergy`: `OmegaEmerald` → `OmegaElectricCyan` (horizontal)
- `WarningSpectrum`: `OmegaSolarAmber` → `OmegaPlasmaRed` (horizontal)

## Layout & Spacing Tokens (`TARMSBrandSystem`)

- Card corner radius: `18.dp`
- Pill corner radius: `999.dp`
- Standard gap: `12.dp` | Compact gap: `8.dp`
- Minimum interactive touch target: `48.dp`
- Typography: Uses centralized Material 3 `Typography` with adaptive `sp` scaling and high-contrast `OmegaPureIce` / `OmegaSoftSilver` hierarchy.
