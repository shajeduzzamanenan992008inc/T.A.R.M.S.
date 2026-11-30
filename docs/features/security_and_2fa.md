# Advanced Security, 2FA, Biometrics & Rules (`D1–D4`)

## D1: Owner 2FA (TOTP RFC 6238)
- **Backend**: `backend/src/security.js` implements pure Node `node:crypto` HMAC-SHA1 RFC 6238 TOTP (`computeTotpCode`, `verifyTotpCode`, `buildOtpAuthUri`) with configurable step tolerance, 6-digit codes, and hashed single-use backup codes persisted in `totp_enrollments` and `totp_backup_codes`.
- **Brute-Force Lockout**: Repeated invalid codes increment `failed_attempts` and lock verification until `locked_until_epoch_ms`.
- **Android & Backend APIs**: `/v1/security/totp/enroll`, `/v1/security/totp/verify`, `/v1/security/totp/disable`, and `/v1/security/status`, surfaced in `SecurityCenterScreen` (`SecurityCenterViewModel`) and TOTP verification dialogs on `CommandCenterScreen`.

## D2: Android BiometricPrompt Hardware Gate
- **Implementation**: `app/src/main/java/com/tarms/app/security/biometric/BiometricGateHelper.kt` wraps `androidx.biometric.BiometricPrompt` configured with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`.
- **Lifecycle**: `MainActivity` extends `FragmentActivity` so Compose screens can invoke `BiometricPrompt` directly via `LocalContext.current as? FragmentActivity`.
- **Enforcement**: Owners can enable global biometric enforcement in `SettingsScreen` or `SecurityCenterScreen`, and `CommandCenterViewModel` requires biometric verification before dispatching approve calls when enabled or required by device policy/command.

## D3: Time-Limited Grants
- **Backend**: `POST /v1/grants` and `POST /v1/grants/:grantId/revoke` manage short-lived scope-bound grants in `time_limited_grants` with explicit `granteeLabel`, `scope`, `expiresAtEpochMs`, and audit `reason`.
- **Android UI**: `SecurityCenterScreen` allows creating and immediately revoking active operator grants.

## D4: Rule-Based Suspicious Activity Detection
- **Hooks**: Backend triggers security rule events (`RULE_INVALID_SIGNATURE`, `RULE_PAIRING_BRUTE_FORCE`, `RULE_COMMAND_ABUSE`) stored in `security_rule_events` and raised to audit logs + Telegram alerts.
- **Audit Preservation**: Security rule alerts cannot be suppressed by maintenance windows (`G4`) and require explicit owner acknowledgment (`POST /v1/security/events/:eventId/ack`).
