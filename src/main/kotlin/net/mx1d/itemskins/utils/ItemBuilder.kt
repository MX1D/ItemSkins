package net.mx1d.itemskins.utils

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack

class ItemBuilder(material: Material) {
    private val itemStack = ItemStack(material)
    private val itemMeta = itemStack.itemMeta

    fun name(name: Component): ItemBuilder {
        itemMeta.displayName(upright(name))
        return this
    }

    fun lore(lore: List<Component>): ItemBuilder {
        itemMeta.lore(lore.map { upright(it) })
        return this
    }

    fun model(model: NamespacedKey): ItemBuilder {
        itemMeta.itemModel = model
        return this
    }

    fun glint(glint: Boolean): ItemBuilder {
        itemMeta.setEnchantmentGlintOverride(if (glint) true else null)
        return this
    }

    fun build(): ItemStack {
        itemStack.itemMeta = itemMeta
        return itemStack
    }

    // names and lore are italic unless told otherwise
    private fun upright(text: Component) = text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE)
}
