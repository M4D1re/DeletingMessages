package io.github.m4d1re.deletingmessages

import java.util.UUID

internal fun canDelete(groups: Iterable<String>) =
    groups.any { it == "admin" || it == "administrator" }

internal fun canTrack(stripsSignatures: Boolean, hasSignature: Boolean) =
    !stripsSignatures && hasSignature

// Keep signatures only. A single deletion packet works at any client history depth.
internal class History<T : Any>(private val limit: Int = 16384) {
    private val entries = linkedMapOf<UUID, T>()

    init { require(limit > 0) }

    @Synchronized
    fun remember(signature: T): UUID {
        val id = UUID.randomUUID()
        entries[id] = signature
        if (entries.size > limit) entries.remove(entries.keys.first())
        return id
    }

    @Synchronized
    fun take(id: UUID): T? = entries.remove(id)
}
