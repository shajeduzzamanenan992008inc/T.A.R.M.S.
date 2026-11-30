# DEVICE INTELLIGENCE (B1–B4)

## Existing implementation reused

| Capability | Android | Backend |
|---|---|---|
| Health telemetry | `DeviceDiagnosticsProvider`, `DeviceInfoScreen`, `DeviceInfoViewModel` | `POST /v1/telemetry/samples`, `GET /v1/telemetry/history` |
| Multi-device fleet | `FleetDashboardScreen`, `FleetDashboardViewModel` | `GET /v1/devices`, groups/tags/policies routes |
| App inventory | `AppInventoryProvider`, `AppInventoryScreen` (consent-gated) | `app_inventories` upsert on consented snapshot |
| Network diagnostics | `NetworkDiagnosticsProvider`, `NetworkDiagnosticsScreen` | `network_diagnostics` rows per capture |

## Data contract (verified by tests)

`device_telemetry_samples` stores `battery_percent`, `battery_health`, `temperature_celsius`, `is_charging`, `ram_used_mb`, `ram_total_mb`, `storage_used_gb`, `storage_total_gb`, `network_transport`, `uptime_ms`, `android_release`, `sdk_int`, `stale`.

Honesty rules enforced in code:

- Unknown battery health is stored as `UNKNOWN`, unknown percentages as `-1` — never a fabricated number.
- `stale` marks samples beyond the freshness window; the API returns it rather than hiding outdated data.
- No continuous polling: the device uploads on demand/`WorkManager`, the backend never polls the device.

## Ownership isolation

`canAccessDevice()` resolves a target device only when it is the caller's own device or shares the same `paired_operator_chat_id`. A blocked attempt raises a `CROSS_DEVICE_ACCESS_ATTEMPT` security event. Fleet, telemetry history, inventory and network diagnostics all pass through this guard.

## Gaps

- Android UI states (loading/empty/stale) are implemented but were not re-run here (no Android SDK).
- Trend charts read stored samples only; no interpolation of missing points.
