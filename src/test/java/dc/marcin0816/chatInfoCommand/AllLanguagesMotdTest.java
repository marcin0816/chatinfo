package dc.marcin0816.chatInfoCommand;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies the MOTD GUI, help/version output and cancel keywords in all supported languages. */
class AllLanguagesMotdTest {

    private ServerMock server;
    private Main plugin;
    private PlayerMock admin;
    private final PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();

    @BeforeEach
    void start() {
        server = MockBukkit.mock();
        plugin = MockBukkit.loadWith(Main.class, new PluginDescriptionFile("ChatInfo", "test", Main.class.getName()));
        admin = server.addPlayer("Admin");
        admin.setOp(true);
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    private void manage(String... args) {
        server.getCommandMap().getCommand("chatinfo").execute(admin, "chatinfo", args);
    }

    private void click(int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(admin.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }

    private List<String> drainMessages() {
        List<String> lines = new ArrayList<>();
        Component c;
        while ((c = admin.nextComponentMessage()) != null) lines.add(plain.serialize(c));
        return lines;
    }

    @Test
    void allLanguagesTranslateMotdGuiVersionLegacyCommandsAndCancelKeywords() {
        String[][] cases = {
                {"en", "Frame", "MOTD frames", "cancel"},
                {"pl", "Klatka", "Klatki MOTD", "anuluj"},
                {"pt-BR", "Quadro", "Quadros do MOTD", "cancelar"}
        };
        for (String[] row : cases) {
            plugin.getConfig().set("language", row[0]);
            plugin.saveConfig();
            plugin.reloadMotdConfig();
            drainMessages();

            assertEquals(row[1], plugin.lang().text("gui.frame"));
            assertNotNull(plugin.lang().text("help.motd"));
            assertEquals(row[3], plugin.lang().text("input.keyword"));

            manage("motd");
            drainMessages();
            var card = admin.getOpenInventory().getTopInventory().getItem(9);
            assertNotNull(card);
            assertTrue(plain.serialize(card.getItemMeta().displayName()).contains(row[1]),
                    "MOTD card label should be localized for " + row[0]);

            // Localized cancel keyword must cancel input without modifying the frame.
            String original = plugin.getMotdManager().getFramesSnapshot().getFirst().line1();
            click(9, ClickType.LEFT);
            String keyword = row[3];
            var comp = Component.text(keyword);
            var event = new AsyncChatEvent(true, admin, Set.of(), ChatRenderer.defaultRenderer(), comp, comp,
                    SignedMessage.system(keyword, comp));
            CompletableFuture.runAsync(() -> plugin.getMotdEditor().onChat(event)).join();
            server.getScheduler().performOneTick();
            assertEquals(original, plugin.getMotdManager().getFramesSnapshot().getFirst().line1(),
                    "Localized cancel keyword must work in " + row[0]);
            admin.closeInventory();
            drainMessages();

            manage("version");
            List<String> versionLines = drainMessages();
            assertTrue(versionLines.stream().anyMatch(s -> s.contains(row[2])), () -> "version output for " + row[0] + ": " + versionLines);

            server.getCommandMap().getCommand("motdx").execute(admin, "motdx", new String[]{"info"});
            List<String> infoLines = drainMessages();
            assertFalse(infoLines.isEmpty());
            String framesLabel = plugin.lang().text("motd.label.frames");
            assertTrue(infoLines.stream().anyMatch(s -> s.contains(framesLabel)),
                    "motdx info labels should be localized for " + row[0] + ": " + infoLines);
        }
    }
}
