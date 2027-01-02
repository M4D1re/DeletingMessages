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
    private var stripsSignatures = false
    @Volatile private var lastChat = "сообщений пока нет"

    override fun onEnable() {
        val ncr = server.pluginManager.getPlugin("NoChatReports")
        stripsSignatures = ncr != null && ncr.isEnabled &&
            ncr.config.getBoolean("strip-server-chat-signatures", true)
        if (stripsSignatures) {
            logger.warning("NoChatReports убирает подписи. Точечное удаление недоступно, чат не будет перерисован.")
        }
        server.pluginManager.registerEvents(this, this)
    }

    private fun isAdmin(player: Player): Boolean {
        val user = LuckPermsProvider.get().userManager.getUser(player.uniqueId) ?: return false
        return canDelete(user.getInheritedGroups(user.queryOptions).map { it.name })
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onChat(event: AsyncChatEvent) {
        val signature = event.signedMessage().signature()
        lastChat = when {
            stripsSignatures -> "NoChatReports удаляет подписи"
            signature == null -> "сообщение без подписи"
            else -> "сообщение подписано"
        }
        if (!canTrack(stripsSignatures, signature != null)) return
        val id = history.remember(requireNotNull(signature))
        val original = event.renderer()
        val button = Component.text("✖", NamedTextColor.RED)
            .hoverEvent(Component.text("Удалить сообщение у всех"))
            .clickEvent(ClickEvent.runCommand("/deletingmessages:dmdelete $id"))
        event.renderer { source, name, body, viewer ->
            val rendered = original.render(source, name, body, viewer)
            if (viewer is Player && isAdmin(viewer)) {
                Component.empty().append(button).appendSpace().append(rendered)
            } else rendered
        }
    }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (sender is Player && args.singleOrNull() == "status") {
            val access = if (isAdmin(sender)) "есть" else "нет"
            sender.sendMessage("Доступ к удалению: $access. Чат: $lastChat.")
            return true
        }
        if (sender !is Player || !isAdmin(sender)) {
            sender.sendMessage("Нет прав на удаление сообщений.")
            return true
        }
        val id = args.singleOrNull()?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        val signature = id?.let(history::take)
        if (signature == null) {
            sender.sendMessage("Сообщение уже удалено или недоступно.")
            return true
        }
        server.onlinePlayers.forEach { it.deleteMessage(signature) }
        logger.info("${sender.name} удалил сообщение $id")
        return true
    }
}
