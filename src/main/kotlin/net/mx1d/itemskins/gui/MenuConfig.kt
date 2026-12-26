package net.mx1d.itemskins.gui

import net.kyori.adventure.text.Component
import net.mx1d.itemskins.ItemSkins
import net.mx1d.itemskins.utils.ItemBuilder
import org.bukkit.Material
import org.bukkit.inventory.ItemStack

class MenuConfig(private val plugin: ItemSkins) {
    val rows = readRows()
    val title = text("title")
    val locked = text("locked")
    val selected = text("selected")

    val nextPage = button("next_page", Material.ARROW)
    val previousPage = button("previous_page", Material.ARROW)
    val unskin = button("unskin", Material.BARRIER)
    val filler = ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(Component.space()).build()

    private fun readRows(): Int {
        val rows = plugin.config.getInt("gui.rows")
        if (rows !in 1..4) plugin.logger.warning("gui.rows has to be between 1 and 4, not $rows")
        return rows.coerceIn(1, 4)
    }

    private fun text(key: String) = plugin.messages.parse(plugin.config.getString("gui.$key").orEmpty())

    private fun button(key: String, fallback: Material): ItemStack {
        val name = plugin.config.getString("gui.$key.material").orEmpty()
        val material = Material.matchMaterial(name)?.takeIf { it.isItem && !it.isAir }
        if (material == null) plugin.logger.warning("gui.$key.material: there is no item called '$name'")

        return ItemBuilder(material ?: fallback)
            .name(text("$key.display_name"))
            .lore(plugin.config.getStringList("gui.$key.lore").map { plugin.messages.parse(it) })
            .build()
    }
}
