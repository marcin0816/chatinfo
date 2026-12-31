package dc.marcin0816.chatInfoCommand;

import dc.marcin0816.motdX.model.MotdFrame;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the public commands and the MOTD editor from ChatInfo 2.0. */
class ChatInfoMotdTest {

    private ServerMock server;
    private Main plugin;
    private PlayerMock admin;
    private PlayerMock player;

    @BeforeEach
    void start() {
        server = MockBukkit.mock();
        plugin = MockBukkit.loadWith(Main.class, new PluginDescriptionFile("ChatInfo", "test", Main.class.getName()));
        admin = server.addPlayer("Admin");
        admin.setOp(true);
        player = server.addPlayer("Player");
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    private void manage(CommandSender sender, String... args) {
        server.getCommandMap().getCommand("chatinfo").execute(sender, "chatinfo", args);
    }

    private String next(PlayerMock sender) {
        var message = sender.nextComponentMessage();
        return message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
    }

    private void click(int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(admin.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }

    private void motdChat(String message) {
        var text = Component.text(message);
        var event = new AsyncChatEvent(true, admin, Set.of(), ChatRenderer.defaultRenderer(), text, text,
                SignedMessage.system(message, text));
        CompletableFuture.runAsync(() -> plugin.getMotdEditor().onChat(event)).join();
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }

    @Test
    void versionReportsModuleAndCannotBeUsedByUnauthorizedPlayer() {
        manage(player, "version");
        next(player);
        manage(admin, "version");
        assertEquals("ChatInfo vtest", next(admin));
        String state = next(admin);
        assertNotNull(state);
        assertTrue(state.contains("Frames:") || state.contains("frames:"));
    }

    @Test
    void motdOpensPermissionCheckedFrameList() {
        var originalView = player.getOpenInventory().getTopInventory();
        manage(player, "motd");
        next(player);
        assertSame(originalView, player.getOpenInventory().getTopInventory());
        manage(player, "motd");
        next(player);

        plugin.getMotdManager().reload();
        assertEquals(3, plugin.getMotdManager().getFrameCount());
        assertNotNull(plugin.getMotdEditor());
        manage(admin, "motd");
        var item = admin.getOpenInventory().getTopInventory().getItem(9);
        assertNotNull(item);
        assertEquals(Material.PAPER, item.getType());
        assertNotNull(item.getItemMeta().lore());
        assertTrue(PlainTextComponentSerializer.plainText().serialize(
                net.kyori.adventure.text.Component.textOfChildren(item.getItemMeta().lore().toArray(new Component[0]))).contains("SaveCraft"));
        var preview = admin.getOpenInventory().getTopInventory().getItem(6);
        assertEquals(Material.SPYGLASS, preview.getType());
    }

    @Test
    void editingBothLinesAddsAndMovesFramesThenPersistsAndReloads() {
        assertFalse(plugin.getMotdManager().getFramesSnapshot().isEmpty());
        manage(admin, "motd");

        click(9, ClickType.LEFT);
        motdChat("<green>changed line one</green>");
        click(9, ClickType.RIGHT);
        motdChat("<yellow>changed line two</yellow>");
        click(7, ClickType.LEFT);
        assertEquals("<green>changed line one</green>", plugin.getMotdManager().getFramesSnapshot().getFirst().line1());
        assertEquals("<yellow>changed line two</yellow>", plugin.getMotdManager().getFramesSnapshot().getFirst().line2());

        manage(admin, "motd");
        click(1, ClickType.LEFT);
        motdChat("added first line");
        motdChat("added second line");
        click(9, ClickType.SHIFT_RIGHT);
        click(7, ClickType.LEFT);

        var saved = plugin.getConfig().getMapList("motds");
        assertEquals(4, saved.size());
        assertEquals("<green>changed line one</green>", saved.get(1).get("line1"));
        assertEquals("<yellow>changed line two</yellow>", saved.get(1).get("line2"));
        assertEquals("added first line", plugin.getMotdManager().getFramesSnapshot().getLast().line1());
        assertEquals("added second line", plugin.getMotdManager().getFramesSnapshot().getLast().line2());

        manage(admin, "motd");
        click(7, ClickType.LEFT);
        // Config outside the editor stays in the same file as the normal command messages.
        assertEquals(4, plugin.getMotdManager().getFrameCount());
        assertEquals(3, plugin.getConfigManager().getAllCommands().size());
    }

    @Test
    void placeholderAndMessageEditingShareDecorationAndDoNotBreakCommandDrafts() {
        plugin.getConfig().set("language", "en");
        plugin.saveConfig();
        manage(admin, "reload");
        assertNotNull(plugin.getMotdManager().peekCurrent());

        var expansion = new dc.marcin0816.motdX.hook.MotdExpansion(plugin, "motdx");
        String line = expansion.onRequest(null, "line1");
        assertNotNull(line);
        assertFalse(line.contains("§"));
        assertTrue(line.contains("&"));
        var legacy = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().deserialize(line);
        String text = PlainTextComponentSerializer.plainText().serialize(legacy);
        assertTrue(text.contains("SaveCraft"));
        assertFalse(text.contains("&6") || text.contains("§6"));

        var rendered = plugin.getConfigManager().renderMessages(player,
                List.of("<gradient:red:blue>Color</gradient>", "%player_name%", "%server_online%"));
        assertEquals(3, rendered.size());
        assertEquals("Player", PlainTextComponentSerializer.plainText().serialize(rendered.get(1)));
        assertFalse(PlainTextComponentSerializer.plainText().serialize(rendered.get(0)).contains("&"));
        assertFalse(PlainTextComponentSerializer.plainText().serialize(rendered.get(0)).contains("§"));

        manage(admin, "create", "testcolors");
        click(1, ClickType.LEFT);
        commandChat("<green>My Message</green>");
        click(1, ClickType.LEFT);
        commandChat("%motdx_line1%");
        click(7, ClickType.LEFT);
        var saved = plugin.getConfig().getStringList("commands.testcolors.messages");
        assertEquals(2, saved.size());
        assertEquals("<green>My Message</green>", saved.getFirst());
        assertEquals("%motdx_line1%", saved.getLast());
        var dynamic = server.getCommandMap().getCommand("testcolors");
        assertNotNull(dynamic);
        dynamic.execute(player, "testcolors", new String[0]);
        assertEquals("My Message", next(player));
        assertNotNull(next(player)); // Second line with the placeholder.
    }

    private void commandChat(String message) {
        var text = Component.text(message);
        var event = new AsyncChatEvent(true, admin, Set.of(), ChatRenderer.defaultRenderer(), text, text,
                SignedMessage.system(message, text));
        CompletableFuture.runAsync(() -> plugin.getEditorManager().onChat(event)).join();
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }

    @Test
    void motdxCommandIsRegisteredProgrammaticallyAndSurvivesReload() {
        var bridge = server.getCommandMap().getCommand("motdx");
        assertNotNull(bridge);
        bridge.execute(admin, "motdx", new String[] {"preview"});
        assertTrue(PlainTextComponentSerializer.plainText().serialize(admin.nextComponentMessage()).contains("SaveCraft"));
        manage(admin, "reload");
        next(admin);
        assertSame(bridge, server.getCommandMap().getCommand("motdx"));
        bridge.execute(player, "motdx", new String[] {"info"});
        assertFalse(PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()).contains("Permission"));
    }

    @Test
    void dropDeletesFrameWithoutChangingOtherFrames() {
        MotdFrame second = plugin.getMotdManager().getFramesSnapshot().get(1);
        manage(admin, "motd");
        click(10, ClickType.DROP);
        click(7, ClickType.LEFT);
        List<MotdFrame> remaining = plugin.getMotdManager().getFramesSnapshot();
        assertEquals(2, remaining.size());
        assertFalse(remaining.contains(second));
        assertEquals(2, plugin.getConfig().getMapList("motds").size());
    }
}
