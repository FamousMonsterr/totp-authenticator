package io.github.famousmonsterr.totpauthenticator

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Runs against the real OS storage of the machine it executes on, which is why CI runs it on all three desktops. */
class SecretStoreTest {
    private val store = createSecretStore()

    @AfterTest
    fun cleanUp() = store.clear()

    @Test
    fun roundTrip() {
        val value = "test-${System.nanoTime()}"
        store.set(value)
        assertEquals(value, store.get())
    }

    @Test
    fun latestWriteWins() {
        store.set("first")
        store.set("second")
        assertEquals("second", store.get())
    }

    @Test
    fun clearedStoreReadsAsNull() {
        store.set("something")
        store.clear()
        assertNull(store.get())
    }
}
