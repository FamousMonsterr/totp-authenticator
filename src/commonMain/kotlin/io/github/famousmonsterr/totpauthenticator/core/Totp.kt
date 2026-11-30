package io.github.famousmonsterr.totpauthenticator.core

/** RFC 6238 with the parameters every mainstream authenticator uses: HMAC-SHA-1, 30 s, 6 digits. */
object Totp {
    const val periodSeconds = 30L
    const val digits = 6

    /** Seconds left before the code changes, in 1..[periodSeconds]. */
    fun remainingSeconds(nowSeconds: Long): Long = periodSeconds - nowSeconds % periodSeconds

    fun code(secret: ByteArray, nowSeconds: Long): String {
        val counter = nowSeconds / periodSeconds
        val message = ByteArray(8) { i -> (counter ushr (56 - 8 * i)).toByte() }
        val mac = hmacSha1(secret, message)
        val offset = mac[mac.size - 1].toInt() and 0x0F
        val binary = ((mac[offset].toInt() and 0x7F) shl 24) or
            ((mac[offset + 1].toInt() and 0xFF) shl 16) or
            ((mac[offset + 2].toInt() and 0xFF) shl 8) or
            (mac[offset + 3].toInt() and 0xFF)
        return (binary % 1_000_000).toString().padStart(digits, '0')
    }
}
