package net.mx1d.itemskins

import net.mx1d.itemskins.gui.SkinMenu
import net.mx1d.itemskins.managers.SkinManager
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.damage.DamageSource
import org.bukkit.damage.DamageType
import org.bukkit.entity.Item
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.ItemStack
import org.mockbukkit.mockbukkit.MockBukkit
import org.mockbukkit.mockbukkit.ServerMock
import org.mockbukkit.mockbukkit.entity.PlayerMock
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemSkinsTest {
    private lateinit var server: ServerMock
    private lateinit var plugin: ItemSkins
    private lateinit var player: PlayerMock

    @BeforeTest
    fun setUp() {
        server = MockBukkit.mock()
        plugin = MockBukkit.load(ItemSkins::class.java)
        player = server.addPlayer()
        player.addAttachment(plugin, "itemskins.skin.fiery", true)
    }

    @AfterTest
    fun tearDown() {
        // a mocked view without a top inventory breaks onDisable
        player.disconnect()
        MockBukkit.unmock()
    }

    private fun openMenu(item: ItemStack): SkinMenu {
        val menu = SkinMenu(plugin, player)
        player.openInventory(menu.inventory)
        menu.inventory.setItem(SkinMenu.ITEM_SLOT, item)
        menu.draw()
        return menu
    }

    private fun click(slot: Int, type: ClickType, action: InventoryAction): InventoryClickEvent {
        val event = InventoryClickEvent(player.openInventory, InventoryType.SlotType.CONTAINER, slot, type, action)
        server.pluginManager.callEvent(event)
        return event
    }

    private fun has(material: Material) = player.inventory.contents.filterNotNull().filter { it.type == material }.sumOf { it.amount }

    private fun model(item: ItemStack?) = item?.itemMeta?.itemModel

    @Test
    fun `every skin in the default config has a model and texture in the pack`() {
        val pack = File("resourcepack/assets/itemskins")
        plugin.skinManager.skins.values.flatten().forEach {
            assertTrue(File(pack, "items/${it.model.key}.json").exists())
            assertTrue(File(pack, "models/item/${it.model.key}.json").exists())
            assertTrue(File(pack, "textures/item/${it.model.key}.png").exists())
        }
    }

    @Test
    fun `skins that share a command are kept together`() {
        val ignite = assertNotNull(plugin.skinManager.commands["ignite"])
        assertEquals(setOf(Material.DIAMOND_PICKAXE, Material.DIAMOND_SWORD), ignite.map { it.material }.toSet())
    }

    @Test
    fun `clicking a skin puts it on the item and the barrier takes it off`() {
        val menu = openMenu(ItemStack(Material.DIAMOND_PICKAXE))

        assertTrue(click(10, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled)
        assertEquals(NamespacedKey("itemskins", "fiery_pickaxe"), model(menu.inventory.getItem(SkinMenu.ITEM_SLOT)))

        click(menu.inventory.size - 5, ClickType.LEFT, InventoryAction.PICKUP_ALL)
        assertNull(model(menu.inventory.getItem(SkinMenu.ITEM_SLOT)))
    }

    @Test
    fun `a skin without permission is refused`() {
        val menu = openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        click(11, ClickType.LEFT, InventoryAction.PICKUP_ALL)
        assertNull(model(menu.inventory.getItem(SkinMenu.ITEM_SLOT)))
    }

    @Test
    fun `models from other plugins are left alone`() {
        val item = ItemStack(Material.DIAMOND_PICKAXE).apply {
            editMeta { it.itemModel = NamespacedKey("other", "drill") }
        }
        assertFalse(plugin.skinManager.removeSkin(item))
        assertEquals("drill", model(item)?.key)
    }

    @Test
    fun `shift clicking only ever fills the item slot`() {
        player.inventory.setItem(0, ItemStack(Material.DIAMOND_SWORD))
        player.inventory.setItem(1, ItemStack(Material.DIAMOND_SWORD))
        val menu = SkinMenu(plugin, player)
        val view = assertNotNull(player.openInventory(menu.inventory))

        repeat(2) {
            val event = InventoryClickEvent(
                view, InventoryType.SlotType.CONTAINER, menu.inventory.size + it, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY
            )
            server.pluginManager.callEvent(event)
            assertTrue(event.isCancelled)
        }

        assertEquals(Material.DIAMOND_SWORD, menu.inventory.getItem(SkinMenu.ITEM_SLOT)?.type)
        assertEquals(1, has(Material.DIAMOND_SWORD))
    }

    @Test
    fun `closing gives the item back`() {
        openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        player.closeInventory()
        assertEquals(1, has(Material.DIAMOND_PICKAXE))
    }

    @Test
    fun `closing with a full inventory drops the item`() {
        openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        for (slot in 0 until player.inventory.size) player.inventory.setItem(slot, ItemStack(Material.DIRT, 64))
        player.closeInventory()

        val dropped = player.world.getEntitiesByClass(Item::class.java).map { it.itemStack.type }
        assertEquals(listOf(Material.DIAMOND_PICKAXE), dropped)
    }

    // a mocked player isn't dead yet when the menu closes, so only the event is tested
    private fun die(keepInventory: Boolean) {
        val source = DamageSource.builder(DamageType.GENERIC).build()
        PlayerDeathEvent(player, source, mutableListOf(), 0, "").apply { this.keepInventory = keepInventory }.callEvent()
    }

    @Test
    fun `dying with keepInventory puts the item in the inventory`() {
        val menu = openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        die(keepInventory = false)
        assertEquals(0, has(Material.DIAMOND_PICKAXE))

        die(keepInventory = true)
        assertEquals(1, has(Material.DIAMOND_PICKAXE))
        assertNull(menu.inventory.getItem(SkinMenu.ITEM_SLOT))
    }

    @Test
    fun `a kept item that doesn't fit waits at the respawn point`() {
        val spawn = player.world.spawnLocation.clone()
        player.teleport(spawn.clone().add(50.0, -100.0, 0.0))
        openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        for (slot in 0 until player.inventory.size) player.inventory.setItem(slot, ItemStack(Material.DIRT, 64))
        die(keepInventory = true)

        val dropped = player.world.getEntitiesByClass(Item::class.java).map { it.location.toVector() }
        assertEquals(listOf(spawn.toVector()), dropped)
    }

    @Test
    fun `clicks another plugin cancelled are left alone`() {
        val menu = openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        val event = InventoryClickEvent(player.openInventory, InventoryType.SlotType.CONTAINER, 10, ClickType.LEFT, InventoryAction.PICKUP_ALL)
        event.isCancelled = true
        server.pluginManager.callEvent(event)
        assertNull(model(menu.inventory.getItem(SkinMenu.ITEM_SLOT)))
    }

    @Test
    fun `settings removed from a bundled skin stay removed`() {
        plugin.config.set("skins.diamond_pickaxe.fiery.permission", null)
        plugin.config.set("skins.diamond_pickaxe.fiery.command", null)
        plugin.saveConfig()

        val skin = SkinManager(plugin).skins[Material.DIAMOND_PICKAXE]?.first()
        assertEquals("fiery", skin?.id)
        assertNull(skin?.permission)
        assertNull(skin?.command)
    }

    @Test
    fun `disabling the plugin gives the item back`() {
        openMenu(ItemStack(Material.DIAMOND_PICKAXE))
        server.pluginManager.disablePlugin(plugin)
        assertEquals(1, has(Material.DIAMOND_PICKAXE))
    }

    @Test
    fun `more skins than slots are split over pages`() {
        val skins = plugin.config.getConfigurationSection("skins.diamond_sword")
        repeat(30) { skins?.set("extra$it.model", "itemskins:icy_sword") }
        plugin.config.set("skins.not_an_item.broken.model", "itemskins:icy_sword")
        plugin.saveConfig()
        val manager = SkinManager(plugin)
        assertEquals(33, manager.skins[Material.DIAMOND_SWORD]?.size)
        assertEquals(2, manager.skins.size)
    }
}
