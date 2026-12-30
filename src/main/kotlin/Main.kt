package io.github.m4d1re.deletingmessages

import io.papermc.paper.event.player.AsyncChatEvent
import org.bukkit.event.player.PlayerQuitEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.luckperms.api.LuckPermsProvider
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID

class DeletingMessages : JavaPlugin(), Listener {
    private val history = History<Component>()
    private val marker = Component.text("<сообщение удалено>", NamedTextColor.RED)

    override fun onEnable() {
        server.pluginManager.registerEvents(this, this)
    }

    private fun isAdmin(player: Player): Boolean {
        val user = LuckPermsProvider.get().userManager.getUser(player.uniqueId) ?: return false
        return canDelete(user.getInheritedGroups(user.queryOptions).map { it.name })
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onChat(event: AsyncChatEvent) {
        val message = Message()
        val original = event.renderer()
        event.renderer { source, name, body, viewer ->
            val rendered = original.render(source, name, body, viewer)
            if (viewer !is Player || !viewer.isOnline) rendered
            else format(history.record(viewer.uniqueId, message, rendered), isAdmin(viewer))
        }
    }

    private fun format(line: Line<Component>, admin: Boolean): Component {
        val content = line.content ?: return marker
        if (!admin) return content
        val button = Component.text("✖", NamedTextColor.RED)
            .hoverEvent(Component.text("Удалить сообщение у всех"))
            .clickEvent(ClickEvent.runCommand("/deletingmessages:dmdelete ${line.id}"))
        return Component.empty().append(button).appendSpace().append(content)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        history.forget(event.player.uniqueId)
    }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (sender is Player && args.singleOrNull() == "status") {
            val access = if (isAdmin(sender)) "есть" else "нет"
            sender.sendMessage("Доступ к удалению: $access. Строк в истории: ${history.size(sender.uniqueId)}.")
            return true
        }
        if (sender !is Player || !isAdmin(sender)) {
            sender.sendMessage("Нет прав на удаление сообщений.")
            return true
        }
        val id = args.singleOrNull()?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        val updates = id?.let { history.delete(sender.uniqueId, it) }.orEmpty()
        if (updates.isEmpty()) {
            sender.sendMessage("Сообщение уже удалено или недоступно.")
            return true
        }
        for ((recipient, lines) in updates) {
            val player = server.getPlayer(recipient) ?: continue
            val admin = isAdmin(player)
            // Separate packets evict entries from the vanilla 100-message buffer.
            repeat(100 - lines.size) { player.sendMessage(Component.space()) }
            lines.forEach { player.sendMessage(format(it, admin)) }
        }
        logger.info("${sender.name} удалил сообщение $id")
        return true
    }
}
