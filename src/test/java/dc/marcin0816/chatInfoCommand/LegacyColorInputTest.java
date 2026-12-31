package dc.marcin0816.chatInfoCommand;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentIteratorType;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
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

/** Simulates Paper's AsyncChatEvent where &4 was already converted into a colored Component. */
class LegacyColorInputTest {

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

    private void click(int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(admin.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }

    private static boolean hasColor(Component root, TextColor expected) {
        for (Component part : root.iterable(ComponentIteratorType.DEPTH_FIRST)) {
            if (expected.equals(part.color())) return true;
        }
        return false;
    }

    private void sendCommandInput(Component paperMessage) {
        String raw = PlainTextComponentSerializer.plainText().serialize(paperMessage);
        var event = new AsyncChatEvent(true, admin, Set.of(), ChatRenderer.defaultRenderer(), paperMessage, paperMessage,
                SignedMessage.system(raw, paperMessage));
        CompletableFuture.runAsync(() -> plugin.getEditorManager().onChat(event)).join();
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }

    @Test
    void createPreservesLegacyColorThatPaperAlreadyParsedIntoComponentStyle() {
        server.getCommandMap().getCommand("chatinfo").execute(admin, "chatinfo", new String[]{"create", "kolortest"});
        click(1, ClickType.LEFT);
        sendCommandInput(Component.text(" czerwony tekst", NamedTextColor.DARK_RED));
        click(7, ClickType.LEFT);

        List<String> saved = plugin.getConfig().getStringList("commands.kolortest.messages");
        assertEquals(1, saved.size());
        assertTrue(saved.getFirst().contains("&4") || saved.getFirst().contains("<"), "Color code must survive in config: " + saved);

        server.getCommandMap().getCommand("kolortest").execute(player, "kolortest", new String[0]);
        Component output = player.nextComponentMessage();
        assertNotNull(output);
        String plain = PlainTextComponentSerializer.plainText().serialize(output);
        assertTrue(plain.contains("czerwony tekst"));
        assertFalse(plain.contains("&4"));
        assertTrue(hasColor(output, NamedTextColor.DARK_RED), "Rendered command line must be dark red, got: " + output);
    }

    @Test
    void motdGuiAlsoPreservesColorParsedByPaper() {
        server.getCommandMap().getCommand("chatinfo").execute(admin, "chatinfo", new String[]{"motd"});
        click(9, ClickType.LEFT);
        String raw = " czerwony motd";
        var comp = Component.text(raw, NamedTextColor.DARK_RED);
        var event = new AsyncChatEvent(true, admin, Set.of(), ChatRenderer.defaultRenderer(), comp, comp,
                SignedMessage.system(raw, comp));
        CompletableFuture.runAsync(() -> plugin.getMotdEditor().onChat(event)).join();
        server.getScheduler().performOneTick();
        click(7, ClickType.LEFT);

        var rendered = Utils.colorize(plugin.getMotdManager().getFramesSnapshot().getFirst().line1());
        assertTrue(hasColor(rendered, NamedTextColor.DARK_RED), "MOTD line must retain dark red: " + rendered);
        assertFalse(PlainTextComponentSerializer.plainText().serialize(rendered).contains("&4"));
    }

    @Test
    void mixedLegacyAndMiniMessageSupportsBothCodes() {
        Component mixed = Utils.colorize("&4Red <gold>gold");
        assertEquals("Red gold", PlainTextComponentSerializer.plainText().serialize(mixed));
        assertTrue(hasColor(mixed, NamedTextColor.DARK_RED));
        assertTrue(hasColor(mixed, NamedTextColor.GOLD));
    }
}
