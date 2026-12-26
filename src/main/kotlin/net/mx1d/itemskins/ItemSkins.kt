package net.mx1d.itemskins

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import net.mx1d.itemskins.commands.ApplySkinCommand
import net.mx1d.itemskins.commands.ItemSkinCommand
import net.mx1d.itemskins.gui.MenuConfig
import net.mx1d.itemskins.gui.SkinMenu
import net.mx1d.itemskins.gui.SkinMenuListener
import net.mx1d.itemskins.managers.SkinManager
import net.mx1d.itemskins.utils.Messages
import org.bukkit.plugin.java.JavaPlugin

// open because MockBukkit loads a subclass in the tests
open class ItemSkins : JavaPlugin() {
    lateinit var messages: Messages
        private set
    lateinit var skinManager: SkinManager
        private set
    lateinit var menuConfig: MenuConfig
        private set

    override fun onEnable() {
        saveDefaultConfig()

        messages = Messages(this)
        skinManager = SkinManager(this)
        menuConfig = MenuConfig(this)
        server.pluginManager.registerEvents(SkinMenuListener(this), this)

        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val commands = event.registrar()
            commands.register(ItemSkinCommand(this).build(), "Open the skin menu", listOf("itemskins"))
            skinManager.commands.forEach { (name, skins) ->
                commands.register(ApplySkinCommand(this, name, skins).build(), "Put a skin on the item in your hand")
            }
        }
    }

    override fun onDisable() {
        // the close event no longer reaches a disabled plugin
        server.onlinePlayers.forEach { player ->
            val menu = player.openInventory.topInventory.getHolder(false) as? SkinMenu ?: return@forEach
            menu.returnItem()
            player.closeInventory()
        }
    }
}
