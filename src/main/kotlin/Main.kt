package io.github.m4d1re.deletingmessages

import io.papermc.paper.event.player.AsyncChatEvent
import net.kyori.adventure.chat.SignedMessage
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
    private val history = History<SignedMessage.Signature>()

    override fun onEnable() {
        server.pluginManager.registerEvents(this, this)
    }

    private fun isAdmin(player: Player): Boolean {
        val user = LuckPermsProvider.get().userManager.getUser(player.uniqueId) ?: return false
        return canDelete(user.getInheritedGroups(user.queryOptions).map { it.name })
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onChat(event: AsyncChatEvent) {
        val signature = event.signedMessage().signature() ?: return
        val id = history.remember(signature)
        val button = Component.text("✖", NamedTextColor.RED)
            .hoverEvent(Component.text("Удалить сообщение у всех"))
            .clickEvent(ClickEvent.runCommand("/deletingmessages:dmdelete $id"))
        val original = event.renderer()
        event.renderer { source, name, message, viewer ->
            val line = original.render(source, name, message, viewer)
            if (viewer is Player && isAdmin(viewer)) {
                Component.empty().append(button).appendSpace().append(line)
            } else line
        }
    }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (sender !is Player || !isAdmin(sender)) {
            sender.sendMessage("Нет прав на удаление сообщений.")
            return true
        }
        val id = args.singleOrNull()?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        val signature = id?.let(history::take)
        if (signature == null) {
            sender.sendMessage("Сообщение уже удалено или недоступно.")
        } else {
            server.onlinePlayers.forEach { it.deleteMessage(signature) }
            logger.info("${sender.name} удалил сообщение $id")
        }
        return true
    }
}
