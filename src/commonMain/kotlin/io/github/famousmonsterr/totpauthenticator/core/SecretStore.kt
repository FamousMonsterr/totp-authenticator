package io.github.famousmonsterr.totpauthenticator.core

/** A single opaque string kept in the protected storage the operating system provides. */
interface SecretStore {
    fun get(): String?

    fun set(value: String)

    fun clear()
}
