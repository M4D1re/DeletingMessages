package io.github.m4d1re.deletingmessages

import kotlin.test.*

class HistoryTest {
    @Test fun allowedGroups() {
        assertTrue(canDelete(listOf("default", "admin")))
        assertTrue(canDelete(listOf("administrator")))
        assertFalse(canDelete(listOf("default", "superadmin", "op")))
        assertFalse(canDelete(emptyList()))
    }

    @Test fun identicalMessagesHaveIndependentSingleUseIds() {
        val history = History<String>()
        val first = history.remember("hello")
        val second = history.remember("hello")
        assertEquals("hello", history.take(first))
        assertNull(history.take(first))
        assertEquals("hello", history.take(second))
    }

    @Test fun oldestEntryExpiresFirst() {
        val history = History<Int>(2)
        val ids = (1..3).map(history::remember)
        assertEquals(listOf(null, 2, 3), ids.map(history::take))
    }
}
