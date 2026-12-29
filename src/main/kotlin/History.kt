package io.github.m4d1re.deletingmessages

import java.util.UUID

internal fun canDelete(groups: Iterable<String>) =
    groups.any { it == "admin" || it == "administrator" }

internal class History<T : Any>(private val limit: Int = 1024) {
    private val entries = linkedMapOf<UUID, T>()

    @Synchronized
    fun remember(value: T): UUID {
        val id = UUID.randomUUID()
        entries[id] = value
        if (entries.size > limit) entries.remove(entries.keys.first())
        return id
    }

    @Synchronized
    fun take(id: UUID): T? = entries.remove(id)
}
