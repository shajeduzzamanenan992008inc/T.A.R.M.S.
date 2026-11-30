package com.tarms.app.security.consent

import com.tarms.app.domain.model.ConsentRecord
import javax.inject.Inject

data class ConsentPrinciple(
    val title: String,
    val summary: String,
)

class ConsentPolicy @Inject constructor() {

    fun isConsentCurrent(record: ConsentRecord): Boolean {
        return record.isAccepted && record.policyVersion == ConsentRecord.CURRENT_POLICY_VERSION
    }

    val onboardingPrinciples: List<ConsentPrinciple> = listOf(
        ConsentPrinciple(
            title = "Explicit Owner Consent",
            summary = "No remote session or diagnostic report can run until you explicitly accept this policy and authorize a pairing.",
        ),
        ConsentPrinciple(
            title = "Zero Covert Surveillance",
            summary = "T.A.R.M.S. excludes hidden camera/mic access, SMS/call/notification interception, lock overlays, and accessibility auto-clicking.",
        ),
        ConsentPrinciple(
            title = "Server-Side Credentials Only",
            summary = "Telegram bot tokens are never embedded in this app. Future pairing communicates strictly over HTTPS with an authenticated backend.",
        ),
        ConsentPrinciple(
            title = "Instant Revocation & Audit Trail",
            summary = "You can revoke pairing, disable diagnostics, or end any session in one tap. Every security event is logged transparently.",
        ),
    )

    val excludedCapabilities: List<String> = listOf(
        "Accessibility Service remote tapping, key filtering, or auto-consent clicking",
        "Device Admin uninstall obstruction or persistent screen-lock overlays",
        "Silent SMS, call log, contacts, or third-party notification forwarding",
        "Hidden background camera, microphone, or gallery photo watching",
        "Arbitrary shell command execution or public unauthenticated relays",
    )
}
