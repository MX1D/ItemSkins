package net.mx1d.itemskins.managers

import net.kyori.adventure.text.Component
import net.mx1d.itemskins.ItemSkins
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.inventory.ItemStack
import org.bukkit.permissions.Permissible
import org.bukkit.persistence.PersistentDataType

data class Skin(
    val id: String,
    val material: Material,
    val model: NamespacedKey,
    val permission: String?,
    val displayName: Component,
    val lore: List<Component>,
    val command: String?
) {
    fun canUse(player: Permissible) = permission == null || player.hasPermission(permission)
}

class SkinManager(private val plugin: ItemSkins) {
    private val skinKey = NamespacedKey(plugin, "skin")

    val skins: Map<Material, List<Skin>> = loadSkins().groupBy { it.material }

    // skins for different items can share a command
    val commands: Map<String, List<Skin>> = buildMap<String, MutableList<Skin>> {
        skins.values.flatten().forEach { skin ->
            val sharing = getOrPut(skin.command ?: return@forEach) { mutableListOf() }
            if (sharing.any { it.material == skin.material }) {
                plugin.logger.warning("/${skin.command} already belongs to another skin for ${skin.material.key.key}, ${skin.id} won't get it")
            } else {
                sharing.add(skin)
            }
        }
    }

    private fun loadSkins(): List<Skin> {
        // plugin.config falls back to the skins in the jar, so removed settings would come back
        val config = YamlConfiguration.loadConfiguration(plugin.dataFolder.resolve("config.yml"))
        val section = config.getConfigurationSection("skins") ?: return emptyList()

        return section.getKeys(false).flatMap { materialName ->
            val material = Material.matchMaterial(materialName)?.takeIf { it.isItem && !it.isAir }
            if (material == null) {
                plugin.logger.warning("Skipping the skins for '$materialName', there is no such item")
                return@flatMap emptyList()
            }

            val itemSection = section.getConfigurationSection(materialName) ?: return@flatMap emptyList()
            itemSection.getKeys(false).mapNotNull { id ->
                itemSection.getConfigurationSection(id)?.let { loadSkin(id, material, it) }
            }
        }
    }

    private fun loadSkin(id: String, material: Material, section: ConfigurationSection): Skin? {
        val model = section.getString("model")?.let { NamespacedKey.fromString(it.lowercase()) }
        if (model == null) {
            plugin.logger.warning("Skipping ${section.currentPath}, it needs a model like \"itemskins:fiery_pickaxe\"")
            return null
        }

        var command = section.getString("command")?.removePrefix("/")?.lowercase()
        if (command != null && !command.matches(Regex("[a-z0-9_-]+"))) {
            plugin.logger.warning("Ignoring the command '$command' of ${section.currentPath}")
            command = null
        }

        return Skin(
            id = id,
            material = material,
            model = model,
            permission = section.getString("permission")?.ifBlank { null },
            displayName = plugin.messages.parse(section.getString("display_name") ?: id),
            lore = section.getStringList("lore").map { plugin.messages.parse(it) },
            command = command
        )
    }

    fun getSkins(item: ItemStack?): List<Skin> = item?.let { skins[it.type] } ?: emptyList()

    fun getSkin(item: ItemStack): Skin? {
        val id = item.persistentDataContainer.get(skinKey, PersistentDataType.STRING) ?: return null
        return getSkins(item).find { it.id == id }
    }

    fun applySkin(item: ItemStack, skin: Skin) {
        item.editMeta {
            it.itemModel = skin.model
            it.persistentDataContainer.set(skinKey, PersistentDataType.STRING, skin.id)
        }
    }

    // leaves items alone that never had a skin. also works when the skin is no longer in the config
    fun removeSkin(item: ItemStack): Boolean {
        if (!item.persistentDataContainer.has(skinKey)) return false
        item.editMeta {
            it.itemModel = null
            it.persistentDataContainer.remove(skinKey)
        }
        return true
    }
}
