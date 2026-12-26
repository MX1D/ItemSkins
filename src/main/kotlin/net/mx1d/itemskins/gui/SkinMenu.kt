package net.mx1d.itemskins.gui

import net.mx1d.itemskins.ItemSkins
import net.mx1d.itemskins.managers.Skin
import net.mx1d.itemskins.utils.ItemBuilder
import org.bukkit.entity.Player
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class SkinMenu(private val plugin: ItemSkins, private val player: Player) : InventoryHolder {
    private val config = plugin.menuConfig
    private val size = (config.rows + 2) * 9
    private val nextPageSlot = size - 1
    private val previousPageSlot = size - 9
    private val unskinSlot = size - 5
    private val skinSlots = (9 until size - 9).filter { it % 9 != 0 && it % 9 != 8 }

    private var page = 0

    private val inventory = plugin.server.createInventory(this, size, config.title)

    init {
        draw()
    }

    override fun getInventory(): Inventory = inventory

    fun draw() {
        val item = inventory.getItem(ITEM_SLOT)
        val skins = plugin.skinManager.getSkins(item)
        val lastPage = maxOf(0, (skins.size - 1) / skinSlots.size)
        page = page.coerceIn(0, lastPage)

        for (i in 0 until size) {
            if (i == ITEM_SLOT) continue
            inventory.setItem(i, if (i in skinSlots) null else config.filler)
        }

        if (page > 0) inventory.setItem(previousPageSlot, config.previousPage)
        if (page < lastPage) inventory.setItem(nextPageSlot, config.nextPage)
        inventory.setItem(unskinSlot, config.unskin)

        val selected = item?.let { plugin.skinManager.getSkin(it) }
        skins.drop(page * skinSlots.size).zip(skinSlots).forEach { (skin, slot) ->
            inventory.setItem(slot, preview(skin, skin == selected))
        }
    }

    private fun preview(skin: Skin, selected: Boolean): ItemStack {
        val status = when {
            selected -> config.selected
            !skin.canUse(player) -> config.locked
            else -> null
        }
        return ItemBuilder(skin.material)
            .name(skin.displayName)
            .lore(skin.lore + listOfNotNull(status))
            .model(skin.model)
            .glint(selected)
            .build()
    }

    fun click(slot: Int) {
        val item = inventory.getItem(ITEM_SLOT) ?: return

        when (slot) {
            nextPageSlot -> page++
            previousPageSlot -> page--
            unskinSlot -> if (plugin.skinManager.removeSkin(item)) plugin.messages.send(player, "skin_removed")
            in skinSlots -> {
                val skin = plugin.skinManager.getSkins(item).getOrNull(page * skinSlots.size + skinSlots.indexOf(slot)) ?: return
                if (!skin.canUse(player)) {
                    plugin.messages.send(player, "no_permission")
                    return
                }
                plugin.skinManager.applySkin(item, skin)
                plugin.messages.send(player, "skin_applied", skin.displayName)
            }
        }

        inventory.setItem(ITEM_SLOT, item)
        draw()
    }

    private fun takeItem(): ItemStack? {
        val item = inventory.getItem(ITEM_SLOT)
        inventory.setItem(ITEM_SLOT, null)
        return item
    }

    fun returnItem() {
        val item = takeItem() ?: return
        // a dead player's inventory is about to be cleared
        val left = if (player.isDead) listOf(item) else player.inventory.addItem(item).values
        left.forEach { player.world.dropItem(player.location, it) }
    }

    // for players who died but keep their inventory
    fun keepItem() {
        val item = takeItem() ?: return
        // the void or lava would destroy what doesn't fit, so it waits where they respawn
        val respawn = player.respawnLocation ?: plugin.server.worlds.first().spawnLocation
        player.inventory.addItem(item).values.forEach { respawn.world.dropItem(respawn, it) }
    }

    companion object {
        const val ITEM_SLOT = 4
    }
}
