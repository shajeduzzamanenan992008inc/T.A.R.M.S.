# T.A.R.M.S. — B21 18-State Animation Specification

Extends the single existing `TarmsVisualState` engine inside `TARMSBrandSystem.kt` (no competing animation engine).

| # | State | Accent | Animated | Duration | Motion / Fallback |
|---|---|---|---|---|---|
| 1 | `BOOT_SEQUENCE` | `#00E5FF` | Yes | 520 ms | Smooth fade/scale reveal; static instant when reduced |
| 2 | `WELCOME_REVEAL` | `#00E5FF` | Yes | 600 ms | Halo pulse reveal; static when reduced |
| 3 | `IDLE_AMBIENT` | `#25E6A5` | No | 0 ms | Calm static ready glow (low power) |
| 4 | `COMMAND_RECEIVED` | `#00E5FF` | Yes | 220 ms | Crisp receipt pulse |
| 5 | `LISTENING` | `#00E5FF` | Yes | 900 ms | Gentle waveform/dot breathing |
| 6 | `VOICE_PROCESSING` | `#477BFF` | Yes | 750 ms | Quantum flow pulse |
| 7 | `AI_THINKING` | `#9B5CFF` | Yes | 800 ms | Neural violet pulse |
| 8 | `INTENT_RECOGNITION` | `#9B5CFF` | Yes | 650 ms | Subtle violet-cyan transition |
| 9 | `VALIDATION` | `#477BFF` | Yes | 450 ms | Owner authorization check |
| 10 | `CONFIRMATION_REQUIRED` | `#FFBD59` | Yes | 520 ms | Amber attention pulse |
| 11 | `TASK_EXECUTION` | `#00E5FF` | Yes | 700 ms | Active progress bar |
| 12 | `TASK_PROGRESS` | `#477BFF` | Yes | 650 ms | Real event-driven progress |
| 13 | `SUCCESS` | `#25E6A5` | No | 220 ms | Emerald confirmation |
| 14 | `WARNING` | `#FFBD59` | No | 260 ms | Amber warning badge |
| 15 | `ERROR` | `#FF526B` | No | 260 ms | Plasma red error indicator |
| 16 | `DISCONNECTED` | `#AAB7D0` | No | 0 ms | Muted offline state |
| 17 | `RECONNECTING` | `#FFBD59` | Yes | 1200 ms | Slow reconnection pulse |
| 18 | `SHUTDOWN` | `#477BFF` | Yes | 850 ms | Controlled exit sequence |

All animations remain strictly non-blocking, respect `reducedMotion` and `AnimationIntensity.REDUCED`, and reflect genuine execution states (zero invented percentages or fake thinking delays).
