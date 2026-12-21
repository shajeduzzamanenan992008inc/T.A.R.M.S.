# B21 — Animation State Matrix

- **Timestamp (UTC):** `2026-12-21T17:45:15Z`
- **Source of Truth:** `app/src/main/java/com/tarms/app/presentation/brand/TARMSBrandSystem.kt` (`TarmsVisualState`)

All 18 canonical states collapse to `0 ms` when `reducedMotion = true` or `AnimationIntensity.REDUCED`, and scale to `60%` (min `120 ms`) under `AnimationIntensity.SUBTLE`.

| State | Label | Glyph | Accent Hex | Animated | Base Duration (ms) | Legacy Alias |
|---|---|---|---|---|---|---|
| `BOOT_SEQUENCE` | Booting | `◐` | `#00E5FF` | Yes | `SPLASH_REVEAL_MS` | `STARTUP` |
| `WELCOME_REVEAL` | Welcome | `◈` | `#00E5FF` | Yes | `600` | `WELCOME` |
| `IDLE_AMBIENT` | Ready | `●` | `#25E6A5` | No | `0` | `IDLE` |
| `COMMAND_RECEIVED` | Command Received | `◉` | `#00E5FF` | Yes | `220` | — |
| `LISTENING` | Listening | `◉` | `#00E5FF` | Yes | `900` | — |
| `VOICE_PROCESSING` | Transcribing Voice | `◎` | `#477BFF` | Yes | `750` | — |
| `AI_THINKING` | AI Thinking | `◈` | `#9B5CFF` | Yes | `800` | — |
| `INTENT_RECOGNITION` | Recognizing Intent | `◇` | `#9B5CFF` | Yes | `650` | `RESPONSE_GENERATION` |
| `VALIDATION` | Validating Authorization | `◆` | `#477BFF` | Yes | `450` | `COMMAND_VALIDATION` |
| `CONFIRMATION_REQUIRED` | Confirmation Needed | `!` | `#FFBD59` | Yes | `520` | — |
| `TASK_EXECUTION` | Executing Action | `▸` | `#00E5FF` | Yes | `700` | — |
| `TASK_PROGRESS` | In Progress | `▸` | `#477BFF` | Yes | `650` | — |
| `SUCCESS` | Completed | `✓` | `#25E6A5` | No | `220` | — |
| `WARNING` | Attention Needed | `!` | `#FFBD59` | No | `260` | — |
| `ERROR` | Action Failed | `×` | `#FF526B` | No | `260` | — |
| `DISCONNECTED` | Disconnected | `○` | `#AAB7D0` | No | `0` | — |
| `RECONNECTING` | Reconnecting | `↻` | `#FFBD59` | Yes | `1200` | — |
| `SHUTDOWN` | Shutting Down | `■` | `#477BFF` | Yes | `SHUTDOWN_INTERACTIVE_MS` | — |

## Hero Banner Orbital Ring

- `TarmsHeroBannerCard` animates subtle orbital cyan/violet arcs over `12,000 ms` linear loop when `reducedMotion = false`.
- Freezes cleanly at `35°` static position when `reducedMotion = true`.
