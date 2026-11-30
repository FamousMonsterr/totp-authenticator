package io.github.famousmonsterr.totpauthenticator.core

/** Base32 (RFC 4648) as used by authenticator setup keys: case-insensitive, padding optional. */
object Base32 {
    private const val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** Service keys are often shown in lower case or split by spaces, so anything else is dropped. */
    fun normalize(text: String): String = text.uppercase().filter { it in alphabet }

    fun decode(text: String): ByteArray {
        var buffer = 0
        var bits = 0
        val out = ArrayList<Byte>()
        for (char in normalize(text)) {
            buffer = buffer shl 5 or alphabet.indexOf(char)
            bits += 5
            if (bits >= 8) {
                out.add((buffer shr (bits - 8) and 0xFF).toByte())
                bits -= 8
            }
            buffer = buffer and ((1 shl bits) - 1)
        }
        return out.toByteArray()
    }

    fun isValid(text: String): Boolean = decode(text).isNotEmpty()
}
