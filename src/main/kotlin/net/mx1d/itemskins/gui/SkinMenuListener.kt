package net.mx1d.itemskins.gui

import net.mx1d.itemskins.ItemSkins
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.Inventory

class SkinMenuListener(private val plugin: ItemSkins) : Listener {

    // locked or protected items of other plugins stay where they are
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onInventoryClick(event: InventoryClickEvent) {
        val menu = getMenu(event.view.topInventory) ?: return

        if (event.action == InventoryAction.COLLECT_TO_CURSOR) {
            // would pull the previews out of the menu
            event.isCancelled = true
        } else if (event.clickedInventory == menu.inventory) {
            if (event.slot == SkinMenu.ITEM_SLOT) {
                drawNextTick(menu)
            } else {
                event.isCancelled = true
                menu.click(event.slot)
            }
        } else if (event.isShiftClick) {
            // would land in the first empty skin slot
            event.isCancelled = true
            if (menu.inventory.getItem(SkinMenu.ITEM_SLOT) != null) return
            menu.inventory.setItem(SkinMenu.ITEM_SLOT, event.currentItem)
            event.currentItem = null
            menu.draw()
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onInventoryDrag(event: InventoryDragEvent) {
        val menu = getMenu(event.view.topInventory) ?: return
        val menuSlots = event.rawSlots.filter { it < menu.inventory.size }

        if (menuSlots.any { it != SkinMenu.ITEM_SLOT }) {
            event.isCancelled = true
        } else if (menuSlots.isNotEmpty()) {
            drawNextTick(menu)
        }
    }

    @EventHandler
    fun onInventoryClose(event: InventoryCloseEvent) {
        getMenu(event.inventory)?.returnItem()
    }

    // runs before the close event, which doesn't know if the inventory is kept
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onDeath(event: PlayerDeathEvent) {
        if (event.keepInventory) getMenu(event.player.openInventory.topInventory)?.keepItem()
    }

    private fun getMenu(inventory: Inventory) = inventory.getHolder(false) as? SkinMenu

    // the item only changes after the event
    private fun drawNextTick(menu: SkinMenu) {
        plugin.server.scheduler.runTask(plugin, Runnable { menu.draw() })
    }
}
