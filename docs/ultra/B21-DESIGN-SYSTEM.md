# T.A.R.M.S. — B21 Design System

**Product:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. OMEGA Cosmic Color System (Centralized in `TARMSColors.kt` & `TARMSBrandSystem.kt`)

| Token | Hex | Role |
|---|---|---|
| OMEGA Void | `#050711` | Primary deep-space backdrop |
| Deep Space | `#090E1D` | Secondary layered surface |
| Cosmic Navy | `#101A32` | Elevated cards & glass panels |
| Electric Cyan | `#00E5FF` | Primary interactive accent |
| Quantum Blue | `#477BFF` | Secondary technical accent |
| Plasma Violet | `#9B5CFF` | AI intelligence & reasoning states |
| Aurora Magenta | `#E45BFF` | Rare special highlights |
| Pure Ice | `#F4F8FF` | Primary high-contrast text |
| Soft Silver | `#AAB7D0` | Secondary readable text |
| Emerald | `#25E6A5` | Verified success & online state |
| Solar Amber | `#FFBD59` | Warning, permission & confirmation |
| Plasma Red | `#FF526B` | Real errors & emergency stop |

## 2. Reusable Gradient Tokens (`TarmsGradients`)
1. `CosmicHorizon` (`#050711 → #090E1D → #101A32`)
2. `QuantumFlow` (`#00E5FF → #477BFF`)
3. `NeuralAurora` (`#00E5FF → #9B5CFF → #E45BFF`)
4. `ElectricPulse` (`#00E5FF → #25E6A5`)
5. `DeepNebula` (`#090E1D → #161838 → #090E1D`)
6. `SuccessEnergy` (`#25E6A5 → #00E5FF`)
7. `WarningSpectrum` (`#FFBD59 → #FF526B`)

## 3. Typography Hierarchy (Preserving Bundled Fonts)
- **Headings / Display:** `SpaceGroteskFamily` (`space_grotesk.ttf`, already bundled — crisp geometric futuristic display without adding external font bloat)
- **Body / Readable Text:** `PlusJakartaSansFamily` (`plus_jakarta_sans.ttf`)
- **Technical Labels / IDs / Codes:** `JetBrainsMonoFamily` (`jetbrains_mono.ttf`)
- **Bangla Fallback:** Android/browser system `Noto Sans Bengali` fallback ensures Bengali script (`বাংলা`) renders cleanly without forcing Latin display glyphs onto Bengali characters.
