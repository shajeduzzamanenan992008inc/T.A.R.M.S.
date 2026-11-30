package com.tarms.app.security

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.session.AuthFailureClassifier
import com.tarms.app.security.session.AuthSessionEventBus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSessionEventBusTest {

    private val clock = object : TimeProvider {
        var now = 1_000L
        override fun nowEpochMs(): Long = now
    }

    @Test
    fun `invalidation is published once and duplicates are ignored`() {
        val bus = AuthSessionEventBus(clock)

        assertEquals(AuthSessionEventBus.State.Active, bus.state.value)
        assertTrue(bus.invalidate("Session revoked by owner.", "pairing_revocation"))
        val first = bus.state.value as AuthSessionEventBus.State.Invalidated
        assertEquals("Session revoked by owner.", first.reason)
        assertEquals("pairing_revocation", first.source)

        clock.now = 2_000L
        assertFalse(bus.invalidate("Backend rejected token.", "advanced_api"))
        val still = bus.state.value as AuthSessionEventBus.State.Invalidated
        assertEquals(first, still, "duplicate invalidation must not replace the first proven reason")
    }

    @Test
    fun `explicit revocation and unauthorized responses are classified as invalidation`() {
        assertTrue(AuthFailureClassifier.isSessionInvalidating(401, "INVALID_TOKEN"))
        assertTrue(AuthFailureClassifier.isSessionInvalidating(403, "SESSION_INVALID"))
        assertTrue(AuthFailureClassifier.isSessionInvalidating(401, "TOKEN_EXPIRED_OR_REVOKED"))
        assertTrue(AuthFailureClassifier.isSessionInvalidating(403, "SESSION_REVOKED_OR_EXPIRED"))
    }

    @Test
    fun `network failures and device-scoped rejections never end the session`() {
        assertFalse(AuthFailureClassifier.isSessionInvalidating(0, "IO_EXCEPTION"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(502, "INVALID_TOKEN"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(503, "BACKEND_HTTP_503"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(500, "SESSION_INVALID"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(200, "SESSION_INVALID"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(403, "DEVICE_IDENTITY_MISMATCH"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(403, "CROSS_DEVICE_FORBIDDEN"))
        assertFalse(AuthFailureClassifier.isSessionInvalidating(403, "OWNER_APPROVAL_REQUIRED"))
    }

    @Test
    fun `markAuthenticated clears a prior invalidation and allows a later one`() {
        val bus = AuthSessionEventBus(clock)
        assertTrue(bus.invalidate("Expired.", "session_expiry"))
        bus.markAuthenticated("session_start")
        assertEquals(AuthSessionEventBus.State.Active, bus.state.value)
        assertTrue(bus.invalidate("Revoked.", "pairing_revocation"))
    }
}
