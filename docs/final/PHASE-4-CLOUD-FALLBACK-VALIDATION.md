# T.A.R.M.S. — Phase 4: Optional Cloud Fallback Validation Report

## Design Guarantees
- **Disabled by default**: `AppModule.provideCloudIntelligenceConfig()` returns `CloudIntelligenceConfig(enabled = false)`. No API key or paid service is required for full T.A.R.M.S. functionality.
- **Provider-independent**: Implemented against `CloudCommandIntelligenceProvider` (`OkHttpCloudIntelligenceProvider`).
- **HTTPS-only**: Production endpoints starting with `http://` are rejected before any network call (`CloudProviderResult.InsecureEndpoint`). Test-only plaintext allowance is restricted to the `internal` constructor used by `MockWebServer` unit tests.
- **Zero hardcoded credentials**: No API keys exist in code, resources, or docs. Secret scan (`MAIN_SECRET_SCAN_CLEAN`) confirmed clean.
- **Minimal privacy payload**: Outgoing JSON contains **only**:
  - `command` (secret-redacted, max 240 chars)
  - `language` (detected BCP-47 tag, max 16 chars)
  - `allowed_intents` (strict subset of `CommandIntentSchema.ALLOWED_INTENTS`)
  - Verified absent: `chatId`, `battery`, `contacts`, `sms`, `location`, diagnostics, and command history.
- **Strict local gatekeeping**: Every cloud response passes through `CommandIntentSchema.validateAndConvert(...)` **and** `CommandValidator.validateAction(...)`. Cloud responses cannot execute arbitrary intents, bypass confirmation flags (`UNINSTALL_APP`, `DISCONNECT`), or reach `AndroidActionExecutor` with out-of-range parameters.

## Failure-Mode Validation Matrix (`Phase4CloudFallbackTest` via `MockWebServer`)
All 8 required failure modes were exercised and verified with `0` uncaught exceptions and `0` API key leaks:

| # | Failure Mode | Simulated Condition | Result Returned | Recovery Behavior |
|---|---|---|---|---|
| 1 | Timeout | 1,200 ms body delay with 500 ms client timeout | `CloudProviderResult.Timeout` | Pipeline falls back cleanly to offline result |
| 2 | Unauthorized | HTTP `401` (body echoed API key) & HTTP `403` | `CloudProviderResult.Unauthorized` | Key redacted; honest offline fallback |
| 3 | Rate limited | HTTP `429` **and** local sliding-window limit exceeded | `CloudProviderResult.RateLimited` | Local limiter stops call before network egress |
| 4 | Server error | HTTP `500` & HTTP `503` | `CloudProviderResult.ServerError` | Honest offline fallback |
| 5 | Empty response | HTTP `200` with whitespace body | `CloudProviderResult.EmptyResponse` | Honest offline fallback |
| 6 | Malformed JSON | HTTP `200` with `{not valid json` | `CloudProviderResult.MalformedResponse` | Honest offline fallback |
| 7 | Invalid schema / unknown intent | `READ_ALL_SMS` and `SET_VOLUME` with `percent=999` | `CloudProviderResult.InvalidSchema` | Rejected before `CommandValidator` / executor |
| 8 | Network unavailable | Unreachable endpoint `127.0.0.1:1` | `CloudProviderResult.NetworkUnavailable` | Honest offline fallback |

## Additional Verified Guards
- **Disabled default**: `enabled = false` returns `CloudProviderResult.Disabled` with `server.requestCount == 0`.
- **Plaintext rejection**: `http://insecure.example.com/interpret` returns `InsecureEndpoint` with `server.requestCount == 0`.
- **Pipeline bypass prevention**: In `Phase4MlKitAndPipelineRobolectricTest`, unauthorized senders never invoke LID, translator, or cloud (`0` calls). Confident offline commands and contextual follow-ups also skip cloud (`0` calls).
- **Secrets note**: Real device Telegram connectivity still requires replacing `TELEGRAM_CHAT_ID` in the AI Studio Secrets panel with the owner's personal Telegram Chat ID (currently matches the bot's own numeric ID prefix; no secret values are printed here).
