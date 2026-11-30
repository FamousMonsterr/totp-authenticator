package io.github.famousmonsterr.totpauthenticator

import io.github.famousmonsterr.totpauthenticator.core.Base32
import io.github.famousmonsterr.totpauthenticator.core.Totp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TotpTest {
    @Test
    fun base32VectorsFromRfc4648() {
        assertEquals("foobar", String(Base32.decode("MZXW6YTBOI======")))
        assertEquals("fooba", String(Base32.decode("MZXW6YTB")))
        assertEquals("", String(Base32.decode("")))
    }

    @Test
    fun base32IgnoresCaseSpacesAndDashes() {
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", Base32.normalize("gezd gnbv-gy3t qojq gezd gnbv gy3t qojq"))
        assertTrue(Base32.isValid("jbsw y3dp ehpk 3pxp"))
        assertFalse(Base32.isValid("0189"))
        assertFalse(Base32.isValid("   "))
    }

    @Test
    fun rfc6238Vectors() {
        val secret = Base32.decode("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ")
        val vectors = mapOf(
            59L to "94287082",
            1111111109L to "07081804",
            1111111111L to "14050471",
            1234567890L to "89005924",
            2000000000L to "69279037",
            20000000000L to "65353130",
        )
        // The RFC lists 8-digit codes; the app shows the last 6 of each.
        for ((seconds, expected) in vectors) {
            assertEquals(expected.takeLast(6), Totp.code(secret, seconds), "at t=$seconds")
        }
    }

    @Test
    fun remainingSecondsCountsDownWithinEachPeriod() {
        assertEquals(30L, Totp.remainingSeconds(300))
        assertEquals(1L, Totp.remainingSeconds(329))
    }
}
