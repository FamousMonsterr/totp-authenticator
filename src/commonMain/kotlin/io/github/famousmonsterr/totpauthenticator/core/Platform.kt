package io.github.famousmonsterr.totpauthenticator.core

expect fun hmacSha1(key: ByteArray, data: ByteArray): ByteArray

expect fun currentTimeSeconds(): Long
