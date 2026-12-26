package net.mx1d.itemskins.utils

import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.ParsingException
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import net.mx1d.itemskins.ItemSkins

class Messages(private val plugin: ItemSkins) {

    fun parse(text: String, vararg placeholders: TagResolver): Component = try {
        MiniMessage.miniMessage().deserialize(text, *placeholders)
    } catch (e: ParsingException) {
        plugin.logger.warning("'$text' in config.yml is not valid MiniMessage: ${e.message}")
        Component.text(text)
    }

    fun send(audience: Audience, key: String, skin: Component = Component.empty()) {
        val message = parse(plugin.config.getString("messages.$key").orEmpty(), Placeholder.component("skin", skin))
        if (message != Component.empty()) audience.sendMessage(message)
    }
}
