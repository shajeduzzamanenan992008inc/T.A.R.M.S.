package com.tarms.app.security

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.pairing.SecurePairingCodeGenerator
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingCodeGeneratorTest {

    private class FakeTimeProvider(var now: Long) : TimeProvider {
        override fun nowEpochMs(): Long = now
    }

    @Test
    fun `generated code matches XXXX-XXXX format and clamps ttl bounds`() {
        val clock = FakeTimeProvider(1_700_000_000_000L)
        val generator = SecurePairingCodeGenerator(clock)
        val validator = SecurityValidator()

        val code = generator.generate(ttlMs = 300_000L)
        assertTrue(validator.validatePairingCodeFormat(code.code) is ValidationResult.Valid)
        assertEquals(clock.now, code.issuedAtEpochMs)
        assertEquals(clock.now + 300_000L, code.expiresAtEpochMs)
        assertFalse(code.isExpired(clock.now + 299_999L))
        assertTrue(code.isExpired(clock.now + 300_000L))

        val tooShort = generator.generate(ttlMs = 1_000L)
        assertEquals(60_000L, tooShort.expiresAtEpochMs - tooShort.issuedAtEpochMs)

        val tooLong = generator.generate(ttlMs = 999_999_999L)
        assertEquals(15 * 60_000L, tooLong.expiresAtEpochMs - tooLong.issuedAtEpochMs)
    }
}
