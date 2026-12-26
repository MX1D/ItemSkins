package net.mx1d.itemskins.commands

import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.mx1d.itemskins.ItemSkins
import net.mx1d.itemskins.managers.Skin
import org.bukkit.entity.Player

class ApplySkinCommand(private val plugin: ItemSkins, private val name: String, private val skins: List<Skin>) {

    fun build(): LiteralCommandNode<CommandSourceStack> = Commands.literal(name)
        .requires { source -> source.executor is Player && skins.any { it.canUse(source.sender) } }
        .executes { context ->
            apply(context.source.executor as Player)
            Command.SINGLE_SUCCESS
        }
        .build()

    private fun apply(player: Player) {
        val item = player.inventory.itemInMainHand
        val skin = skins.find { it.material == item.type }

        when {
            item.isEmpty -> plugin.messages.send(player, "no_item")
            plugin.skinManager.getSkins(item).isEmpty() -> plugin.messages.send(player, "no_skins")
            skin == null -> plugin.messages.send(player, "skin_does_not_exist")
            !skin.canUse(player) -> plugin.messages.send(player, "no_permission")
            else -> {
                plugin.skinManager.applySkin(item, skin)
                plugin.messages.send(player, "skin_applied", skin.displayName)
            }
        }
    }
}
