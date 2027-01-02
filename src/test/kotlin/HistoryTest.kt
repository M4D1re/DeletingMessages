package io.github.m4d1re.deletingmessages

import kotlin.test.*

class HistoryTest {
    @Test fun allowedGroups() {
        assertTrue(canDelete(listOf("default", "admin")))
        assertTrue(canDelete(listOf("administrator")))
        assertFalse(canDelete(listOf("default", "superadmin", "op")))
        assertFalse(canDelete(emptyList()))
    }

    @Test fun onlyDeliveredSignaturesAreUsable() {
        assertTrue(canTrack(false, true))
        assertFalse(canTrack(false, false))
        assertFalse(canTrack(true, true))
        assertFalse(canTrack(true, false))
    }

    @Test fun extendedHistoryKeepsOldMessageAndDeletesOnlyOnce() {
        val history = History<Int>()
        val first = history.remember(1)
        repeat(16382) { history.remember(it + 2) }
        val last = history.remember(16384)
        assertEquals(1, history.take(first))
        assertNull(history.take(first))
        assertEquals(16384, history.take(last))
    }

    @Test fun expiryDoesNotDeleteOtherMessages() {
        val history = History<String>(2)
        val old = history.remember("old")
        val kept = history.remember("kept")
        history.remember("new")
        assertNull(history.take(old))
        assertEquals("kept", history.take(kept))
    }
}
