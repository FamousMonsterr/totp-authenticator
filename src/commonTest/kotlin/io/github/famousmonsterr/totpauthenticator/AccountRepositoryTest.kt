package io.github.famousmonsterr.totpauthenticator

import io.github.famousmonsterr.totpauthenticator.core.Account
import io.github.famousmonsterr.totpauthenticator.core.AccountRepository
import io.github.famousmonsterr.totpauthenticator.core.SecretStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AccountRepositoryTest {
    private class MemoryStore : SecretStore {
        var value: String? = null

        override fun get(): String? = value

        override fun set(value: String) {
            this.value = value
        }

        override fun clear() {
            value = null
        }
    }

    @Test
    fun savesAndLoadsAccounts() {
        val repository = AccountRepository(MemoryStore())
        val accounts = listOf(Account("1", "GitHub", "JBSWY3DPEHPK3PXP"), Account("2", "Work", "GEZDGNBVGY3TQOJQ"))

        repository.save(accounts)

        assertEquals(accounts, repository.load())
    }

    @Test
    fun anEmptyListClearsTheStore() {
        val store = MemoryStore()
        val repository = AccountRepository(store)
        repository.save(listOf(Account("1", "GitHub", "JBSWY3DPEHPK3PXP")))

        repository.save(emptyList())

        assertNull(store.value)
        assertEquals(emptyList(), repository.load())
    }
}
