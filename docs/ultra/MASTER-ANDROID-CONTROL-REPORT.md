# T.A.R.M.S. — Master Android Control Report

**Project:** T.A.R.M.S. (`com.tarms.app`)  
**Founder & Builder:** Shajeduzzaman Enan

## 1. Preserved Android Control Capabilities

| Domain | Capabilities | Status |
|---|---|---|
| Device Modes | Wi-Fi, Bluetooth, Flashlight, Battery Saver, Airplane Mode, Mobile Data, Hotspot, DND, Silent/Vibrate/Normal Ringer, Dark Mode, Auto-Rotate, Location, NFC, Data Saver, Night Light, VPN, Cast, Auto Sync, `CheckAllModes` | `EXISTING_AND_PRESERVED` |
| Volume & Display | Media/Ringtone/Notification/Alarm volume set/adjust, brightness set/adjust, screen timeout | `EXISTING_AND_PRESERVED` |
| App Management | Open app, open app details/permissions, search apps, open Play Store, request uninstall (owner confirmed) | `EXISTING_AND_PRESERVED` |
| Universal App Search | `OpenAppAndSearch` with deep-link/search intents + clipboard fallback and local personal-data search guards | `IMPLEMENTED_AND_TESTED` |
| Links, Media & Social | `OpenUrl` (`http`/`https` only), `MediaControl` (play/pause/next/previous/seek/stop/next & previous reel), `SocialPlatformAction` (honest assisted handoff — `?sub_confirmation=1`, clipboard comment copy, zero fake silent clicks) | `IMPLEMENTED_AND_TESTED` |
| Navigation & Gestures | Back, Home, Recents, Notifications, Quick Settings, Tap, Swipe, Long Press, Scroll | `EXISTING_AND_PRESERVED` |
| Phone & Screen | Call dial/end, lock device, screen share start/stop | `EXISTING_AND_PRESERVED` |
| Diagnostics | Battery, storage, installed apps, permissions, connection status, command history | `EXISTING_AND_PRESERVED` |

## 2. Platform-Honest Android Restrictions

- Modes where Android prohibits silent third-party toggles (`directToggleSupported = false`, e.g., Wi-Fi, Bluetooth, Battery Saver, Airplane Mode, Mobile Data, Hotspot, Dark Mode, Location, NFC, Data Saver, Night Light, VPN, Cast, Auto Sync) open the official Settings panel or system panel honestly instead of reporting false success.
- Social actions (Subscribe, Unsubscribe, Like, Dislike, Comment) use honest assisted handoff to official platform URLs/pages; T.A.R.M.S. does not fabricate silent background clicks.
- `TarmsAccessibilityService` retains `canRetrieveWindowContent = false`. Remote gesture support stays enabled per owner directive (`SKIPPED_BY_OWNER`).

## 3. External QA Boundaries

- Physical Android device QA across OS versions/OEM skins: `SKIPPED_BY_OWNER`.
