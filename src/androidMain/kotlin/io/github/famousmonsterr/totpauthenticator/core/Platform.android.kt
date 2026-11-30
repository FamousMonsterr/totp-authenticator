package io.github.famousmonsterr.totpauthenticator.core

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

actual fun hmacSha1(key: ByteArray, data: ByteArray): ByteArray =
    Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec(key, "HmacSHA1")) }.doFinal(data)

actual fun currentTimeSeconds(): Long = System.currentTimeMillis() / 1000
