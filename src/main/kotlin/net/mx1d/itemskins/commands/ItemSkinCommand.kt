package net.mx1d.itemskins.commands

import com.mojang.brigadier.Command
import com.mojang.brigadier.tree.LiteralCommandNode
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands
import net.mx1d.itemskins.ItemSkins
import net.mx1d.itemskins.gui.SkinMenu
import org.bukkit.entity.Player

class ItemSkinCommand(private val plugin: ItemSkins) {

    fun build(): LiteralCommandNode<CommandSourceStack> = Commands.literal("itemskin")
        .requires { it.executor is Player && it.sender.hasPermission("itemskins.use") }
        .executes { context ->
            val player = context.source.executor as Player
            player.openInventory(SkinMenu(plugin, player).inventory)
            Command.SINGLE_SUCCESS
        }
        .build()
}
