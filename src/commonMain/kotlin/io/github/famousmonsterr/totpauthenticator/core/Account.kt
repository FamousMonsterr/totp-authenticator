package io.github.famousmonsterr.totpauthenticator.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random

@Serializable
data class Account(val id: String, val name: String, val secret: String)

/** The whole account list is one JSON document inside the platform's protected storage. */
class AccountRepository(private val store: SecretStore) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): List<Account> =
        store.get()?.let { runCatching { json.decodeFromString<List<Account>>(it) }.getOrNull() } ?: emptyList()

    fun save(accounts: List<Account>) {
        if (accounts.isEmpty()) store.clear() else store.set(json.encodeToString(accounts))
    }
}

fun newAccountId(): String =
    Random.nextBytes(8).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
