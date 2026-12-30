package io.github.m4d1re.deletingmessages

import kotlin.test.*

class HistoryTest {
    @Test fun allowedGroups() {
        assertTrue(canDelete(listOf("default", "admin")))
        assertTrue(canDelete(listOf("administrator")))
        assertFalse(canDelete(listOf("default", "superadmin", "op")))
        assertFalse(canDelete(emptyList()))
    }

    private val history = History<String>(2)
    private val admin = java.util.UUID.randomUUID()
    private val viewer = java.util.UUID.randomUUID()
    private val first = Message()
    private val second = Message()

    @Test fun replayRespectsRecipientsAndFormatting() {
        history.record(admin, first, "admin only")
        history.record(admin, second, "same")
        history.record(viewer, second, "same")
        assertTrue(history.delete(viewer, first.id).isEmpty())
        val result = history.delete(admin, first.id)
        assertEquals(setOf(admin), result.keys)
        assertEquals(listOf(null, "same"), result.getValue(admin).map { it.content })
        assertTrue(history.delete(admin, first.id).isEmpty())
        assertNull(history.record(viewer, first, "late").content)
    }

    @Test fun duplicateTextAndRepeatedRefresh() {
        for (player in listOf(admin, viewer)) {
            history.record(player, first, "hello")
            history.record(player, second, "hello")
        }
        assertEquals(listOf(null, "hello"), history.delete(admin, first.id)[viewer]?.map { it.content })
        assertEquals(listOf(null, null), history.delete(admin, second.id)[viewer]?.map { it.content })
    }

    @Test fun statusCountsOnlyCurrentSession() {
        assertEquals(0, history.size(viewer))
        history.record(admin, first, "private")
        assertEquals(0, history.size(viewer))
        history.record(viewer, second, "public")
        assertEquals(1, history.size(viewer))
        history.forget(viewer)
        assertEquals(0, history.size(viewer))
    }

    @Test fun expiryAndDisconnect() {
        history.record(admin, first, "old")
        history.record(admin, second, "new")
        history.record(admin, Message(), "latest")
        assertTrue(history.delete(admin, first.id).isEmpty())
        history.record(viewer, second, "new")
        history.forget(viewer)
        assertEquals(setOf(admin), history.delete(admin, second.id).keys)
    }
}
