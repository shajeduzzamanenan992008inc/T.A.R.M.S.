# Device Intelligence (`B1–B4` & `G7`)

## B1: Enhanced Device Health
- **Provider**: `app/src/main/java/com/tarms/app/core/diagnostics/DeviceDiagnosticsProvider.kt`
- **Model**: `DeviceSnapshot` in `app/src/main/java/com/tarms/app/domain/model/DeviceSnapshot.kt`
- **Fields Captured**: `batteryHealth` (`BatteryManager.EXTRA_HEALTH`), `batteryTemperatureCelsius` (`BatteryManager.EXTRA_TEMPERATURE / 10.0`), `uptimeMs` (`SystemClock.elapsedRealtime()`), `isNetworkValidated` (`NET_CAPABILITY_VALIDATED`), `isNetworkMetered` (`!NET_CAPABILITY_NOT_METERED`), plus `isStale(nowEpochMs, staleThresholdMs)` helper.
- **UI**: Displayed on `DeviceInfoScreen` with a `STALE` status badge whenever the latest snapshot age exceeds 5 minutes.

## B2: Multi-Device Fleet Dashboard
- **Backend**: `GET /v1/devices` in `backend/src/advancedRoutes.js` supports search (`query`), group filter (`groupId`), tag filter (`tag`), and status (`status`) queries across all devices linked to the authenticated caller's ownership context (`ownerChatId` / pairing context).
- **Android**: `FleetDashboardScreen` + `FleetDashboardViewModel` render multi-device cards with stale/online/active-session indicators, battery/RAM/network summary, group membership, tags, assigned policy, and open alert count.

## B3: Consented App Inventory (Google Play Policy Compliant)
- **Manifest**: `AndroidManifest.xml` uses `<queries>` targeting `Intent.ACTION_MAIN` + `Intent.CATEGORY_LAUNCHER`. **`QUERY_ALL_PACKAGES` is strictly omitted.**
- **Provider**: `AndroidAppInventoryProvider` queries `PackageManager.queryIntentActivities` and sorts launcher applications.
- **Consent Gate**: `AppSettings.appInventoryConsentGranted` (`false` by default) blocks both local querying and backend syncing (`POST /v1/devices/:deviceId/app-inventory`) unless explicitly enabled by the device owner in `AppInventoryScreen` or `SettingsScreen`.

## B4: Genuine Network Diagnostics
- **Provider**: `AndroidNetworkDiagnosticsProvider` captures live `ConnectivityManager` transport & validated/metered flags, resolves user-supplied hostnames via `InetAddress.getAllByName` with nanosecond latency timing, and probes the configured HTTPS backend `/v1/health` endpoint via OkHttp.
- **UI & Persistence**: `NetworkDiagnosticsScreen` triggers real probes and uploads records to `POST /v1/devices/:deviceId/network-diagnostics` (history read via `GET /v1/devices/:deviceId/network-diagnostics`).

## G7: Battery & Storage Trend Analytics
- **Backend**: `POST /v1/telemetry/samples` and `GET /v1/telemetry/history` persist historical snapshots in SQLite `telemetry_samples`.
- **Android UI**: `TelemetryTrendCanvas` in `DeviceInfoScreen.kt` uses Jetpack Compose `Canvas` (`size.width`/`size.height` dynamic bounds) to plot battery percentage and storage usage curves across historical samples.
