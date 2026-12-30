package io.github.m4d1re.deletingmessages

import java.util.UUID

internal fun canDelete(groups: Iterable<String>) =
    groups.any { it == "admin" || it == "administrator" }

internal class Message(val id: UUID = UUID.randomUUID()) {
    var deleted = false
        internal set
}

internal data class Line<T>(val id: UUID, val content: T?)

internal class History<T : Any>(private val limit: Int = 50) {
    private val sessions = mutableMapOf<UUID, LinkedHashMap<Message, T?>>()

    init { require(limit > 0) }

    // Renderers may run concurrently with a deletion on the server thread.
    @Synchronized
    fun record(viewer: UUID, message: Message, content: T): Line<T> {
        val lines = sessions.getOrPut(viewer) { linkedMapOf() }
        val visible = content.takeUnless { message.deleted }
        lines[message] = visible
        if (lines.size > limit) lines.remove(lines.keys.first())
        return Line(message.id, visible)
    }

    @Synchronized
    fun delete(actor: UUID, id: UUID): Map<UUID, List<Line<T>>> {
        val target = sessions[actor]?.keys?.find { it.id == id && !it.deleted }
            ?: return emptyMap()
        target.deleted = true
        val updates = mutableMapOf<UUID, List<Line<T>>>()
        for ((viewer, lines) in sessions) {
            if (target !in lines) continue
            lines[target] = null
            updates[viewer] = lines.map { (message, content) -> Line(message.id, content) }
        }
        return updates
    }

    @Synchronized
    fun size(viewer: UUID): Int = sessions[viewer]?.size ?: 0

    @Synchronized
    fun forget(viewer: UUID) {
        sessions.remove(viewer)
    }
}
