# T.A.R.M.S. ULTRA — Known Limitations

1. **No physical Android device or emulator** in this cloud environment — runtime behavior, sensors, gestures, `MediaProjection`, and R8-minified JNI execution are unverified on hardware.
2. **No deployed TURN server** — strict NAT / mobile carrier WebRTC streaming requires deploying TURN (e.g., coturn) and setting `TURN_URLS` and `TURN_SHARED_SECRET`.
3. **Release APK unsigned** — production keystore must be supplied via `TARMS_RELEASE_*` environment variables.
4. **R8 Kotlin metadata warnings (47)** — Kotlin `2.4.21` vs AGP `9.0.1` bundled R8.
5. **No Voice / TTS engine yet** — `SpeechRecognizer` and `TextToSpeech` are not yet implemented.
6. **No Multi-Step Task Planner or Alarm/Calendar intents yet** — commands currently execute single-step only.
7. **Dual command stacks** — Telegram (`CommandPipeline` → `DefaultAndroidActionExecutor`) and In-App (`AndroidActionDispatcher` → `control/controllers/*`) share `control.TarmsAccessibilityService` after Phase 01, but still maintain separate translators/executors.
8. **No element-label clicking or automated text input** — intentionally blocked while `canRetrieveWindowContent="false"` enforces privacy isolation.
9. **Android OS restrictions** — Wi-Fi (API 29+) and Bluetooth (API 33+) require user Settings confirmation; app install/uninstall require system confirmation UI.
10. **APK size (`70M` debug / `50M` unsigned release)** — bundles WebRTC native `.so` libraries for 4 ABIs; Play App Bundle or ABI splits recommended before distribution.
