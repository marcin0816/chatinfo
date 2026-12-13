package dc.marcin0816.chatInfoCommand;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ChatInfoTest {
    private ServerMock server;
    private Main plugin;
    private PlayerMock admin;
    private PlayerMock player;

    @BeforeEach
    void start() {
        server = MockBukkit.mock();
        // Paper registers ChatInfo's commands at runtime, not via a Bukkit plugin.yml.
        plugin = MockBukkit.loadWith(Main.class, new PluginDescriptionFile("ChatInfo", "test", Main.class.getName()));
        admin = server.addPlayer("Admin");
        admin.setOp(true);
        player = server.addPlayer("Player");
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    private Command command(String name) {
        return server.getCommandMap().getCommand(name);
    }

    private void manage(CommandSender sender, String... args) {
        command("chatinfo").execute(sender, "chatinfo", args);
    }

    private void use(PlayerMock sender, String label) {
        command(label).execute(sender, label, new String[0]);
    }

    private String next(PlayerMock sender) {
        return PlainTextComponentSerializer.plainText().serialize(sender.nextComponentMessage());
    }

    private void click(PlayerMock sender, int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(sender.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    private void click(PlayerMock sender, int slot) {
        click(sender, slot, ClickType.LEFT);
        server.getScheduler().performOneTick();
    }

    private boolean chat(PlayerMock sender, String message) {
        var text = Component.text(message);
        var event = new AsyncChatEvent(true, sender, Set.of(), ChatRenderer.defaultRenderer(), text, text,
                SignedMessage.system(message, text));
        CompletableFuture.runAsync(() -> plugin.getEditorManager().onChat(event)).join();
        return event.isCancelled();
    }

    @Test
    void nonAdminCannotModifyConfigOrSeeAdminSuggestions() {
        String before = plugin.getConfig().saveToString();
        manage(player, "setperm", "vip", "private.vip");
        manage(player, "delete", "rules");
        manage(player, "create", "guide");
        manage(player, "edit", "rules");
        manage(player, "reload");
        assertEquals(before, plugin.getConfig().saveToString());
        assertTrue(command("chatinfo").tabComplete(player, "chatinfo", new String[]{""}).isEmpty());
        assertNotNull(command("rules"));
    }

    @Test
    void permissionsApplyToPrimaryAliasAndNamespaceAndCanBeCleared() {
        manage(admin, "setperm", "rules", "private.rules");
        for (String name : List.of("rules", "rule", "chatinfo:zasady")) {
            use(player, name);
            assertTrue(next(player).contains("permission"));
        }
        manage(admin, "setperm", "rules");
        use(player, "zasady");
        assertTrue(next(player).contains("RULES"));
    }

    @Test
    void commandsShareBurstLimitButNotBetweenPlayers() {
        plugin.getConfig().set("max-commands-per-second", 2);
        plugin.getConfig().set("commands.info.messages", List.of("one"));
        plugin.getConfig().set("commands.rules.messages", List.of("two"));
        use(player, "info");
        use(player, "rule");
        use(player, "chatinfo:info");
        assertEquals("one", next(player));
        assertEquals("two", next(player));
        player.assertNoMoreSaid();
        use(admin, "info");
        assertEquals("one", next(admin));
    }

    @Test
    void aliasAndReloadDoNotResetActiveCooldown() {
        plugin.getConfig().set("commands.rules.messages", List.of("manual"));
        plugin.saveConfig();
        use(player, "rules");
        assertEquals("manual", next(player));
        manage(admin, "reload");
        use(player, "chatinfo:rule");
        assertTrue(next(player).contains("wait"));
    }

    @Test
    void invalidReloadKeepsCurrentPermissionAndRegistry() throws IOException {
        manage(admin, "setperm", "vip", "private.vip");
        Command before = command("vip");
        var file = plugin.getDataFolder().toPath().resolve("config.yml");
        for (String text : List.of("commands: [", "commands:\n  vip:\n    messages: [x]\n    permission: []")) {
            Files.writeString(file, text);
            manage(admin, "reload");
            assertSame(before, command("vip"));
            use(player, "vip");
            assertTrue(next(player).contains("permission"));
        }
    }

    @Test
    void deletingACommandNeverDeletesMappingsNowOwnedByOthers() {
        Command other = new Command("other") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                return true;
            }
        };
        Map<String, Command> known = server.getCommandMap().getKnownCommands();
        known.put("rules", other);
        known.put("rule", other);
        manage(admin, "delete", "rules");
        assertSame(other, command("rules"));
        assertSame(other, command("rule"));
        assertNull(command("zasady"));
        assertNull(command("chatinfo:rules"));
    }

    @Test
    void occupiedAliasKeepsItsOwnerAndConfiguredCommandGetsOnlyOneNamespace() {
        Command other = new Command("foreign") {
            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                return true;
            }
        };
        other.setAliases(List.of("manual"));
        server.getCommandMap().register("other", other);
        plugin.getConfig().set("commands.manual.messages", List.of("help text"));
        plugin.saveConfig();
        manage(admin, "reload");
        assertSame(other, command("manual"));
        assertNull(command("chatinfo:chatinfo:manual"));
        use(player, "chatinfo:manual");
        assertEquals("help text", next(player));
        manage(admin, "delete", "manual");
        assertSame(other, command("manual"));
        assertNull(command("chatinfo:manual"));
    }

    @Test
    void aliasesCannotReplaceAdminOrPrimaryCommands() {
        Command manager = command("chatinfo");
        plugin.getConfig().set("commands.info.aliases", List.of("chatinfo", "vip", "legacy", "LEGACY", "bad.name"));
        plugin.saveConfig();
        manage(admin, "reload");
        assertSame(manager, command("chatinfo"));
        assertSame(command("info"), command("legacy"));
        assertNotSame(command("info"), command("vip"));
        assertNull(command("bad.name"));
        manage(admin, "delete", "info");
        assertSame(manager, command("chatinfo"));
        assertNotNull(command("vip"));
        assertNull(command("legacy"));
    }

    @Test
    void createRejectsReservedInvalidAndOccupiedNames() {
        for (String name : List.of("ChatInfo", "guide.page", "chatinfo:info", "rule", "a".repeat(65))) {
            manage(admin, "create", name);
            assertFalse(next(admin).contains("Opened editor"));
        }
        manage(admin, "create", "poradnik-2");
        assertTrue(next(admin).contains("Opened editor"));
    }

    @Test
    void reloadRetiresDeletedCommandsAndAllTheirAliases() {
        assertNotNull(command("rules"));
        assertNotNull(command("zasady"));
        plugin.getConfig().set("commands.rules", null);
        plugin.saveConfig();
        manage(admin, "reload");
        for (String name : new String[]{"rules", "rule", "zasady", "chatinfo:rules", "chatinfo:zasady"}) {
            assertNull(command(name), name);
        }
    }

    @Test
    void doubleClickAppliesOnlyOneDeletionAndRetainsPermissions() {
        manage(admin, "setperm", "vip", "private.vip");
        plugin.getConfig().set("commands.vip.messages", List.of("one", "two", "three"));
        manage(admin, "edit", "vip");
        click(admin, 9, ClickType.RIGHT);
        click(admin, 9, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        click(admin, 7);
        assertEquals(List.of("two", "three"), plugin.getConfigManager().getRawCommandMessages("vip"));
        assertEquals("private.vip", plugin.getConfigManager().getCommandPermission("vip"));
    }

    @Test
    void paginationAndLastLineMoveDoNotLoseEditsOrDeleteTheLastLine() {
        List<String> lines = IntStream.rangeClosed(1, 28).mapToObj(Integer::toString).toList();
        plugin.getConfig().set("commands.info.messages", lines);
        manage(admin, "edit", "info");
        click(admin, 8);
        click(admin, 9, ClickType.SHIFT_RIGHT);
        server.getScheduler().performOneTick();
        click(admin, 9);
        assertTrue(chat(admin, "last"));
        server.getScheduler().performOneTick();
        click(admin, 7);
        List<String> result = plugin.getConfigManager().getRawCommandMessages("info");
        assertEquals(28, result.size());
        assertEquals("last", result.getLast());
    }

    @Test
    void dragAndHotbarSwapsCannotModifyTheMenu() {
        manage(admin, "edit", "info");
        var view = admin.getOpenInventory();
        var item = new ItemStack(Material.STONE);
        var drag = new InventoryDragEvent(view, null, item, false, Map.of(2, item));
        server.getPluginManager().callEvent(drag);
        assertTrue(drag.isCancelled());
        click(admin, 7, ClickType.NUMBER_KEY);
        server.getScheduler().performOneTick();
        assertSame(view.getTopInventory(), admin.getOpenInventory().getTopInventory());
    }

    @Test
    void permissionRevokedBeforeDeferredSavePreventsWriting() {
        var original = plugin.getConfigManager().getRawCommandMessages("vip");
        manage(admin, "edit", "vip");
        click(admin, 9, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        click(admin, 7, ClickType.LEFT);
        admin.setOp(false);
        server.getScheduler().performOneTick();
        assertEquals(original, plugin.getConfigManager().getRawCommandMessages("vip"));
    }

    @Test
    void staleDraftCannotOverwriteAnotherAdminsChanges() {
        player.setOp(true);
        plugin.getConfig().set("commands.info.messages", List.of("a", "b", "c"));
        manage(admin, "edit", "info");
        manage(player, "edit", "info");
        click(admin, 9, ClickType.RIGHT);
        click(player, 10, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        click(admin, 7);
        click(player, 7);
        assertEquals(List.of("b", "c"), plugin.getConfigManager().getRawCommandMessages("info"));
    }

    @Test
    void deletedCommandCannotBeRestoredByOldEditor() {
        manage(admin, "edit", "rules");
        manage(server.getConsoleSender(), "delete", "rules");
        click(admin, 7);
        assertNull(command("rules"));
        assertFalse(plugin.getConfig().contains("commands.rules"));
    }

    @Test
    void onlyOneChatResponseGoesIntoNewCommand() {
        manage(admin, "create", "manual");
        click(admin, 1);
        assertTrue(chat(admin, "first"));
        assertTrue(chat(admin, "second"));
        server.getScheduler().performOneTick();
        click(admin, 7);
        use(player, "manual");
        assertEquals("first", next(player));
        player.assertNoMoreSaid();
        assertFalse(chat(admin, "back to chat"));
    }

    @Test
    void newEditorSupersedesQueuedInputFromPreviousOne() {
        manage(admin, "create", "manual");
        click(admin, 1);
        assertTrue(chat(admin, "old"));
        manage(admin, "edit", "vip");
        var current = admin.getOpenInventory().getTopInventory();
        server.getScheduler().performOneTick();
        assertSame(current, admin.getOpenInventory().getTopInventory());
        assertNull(command("manual"));
    }

    @Test
    void concurrentCreateDoesNotClearAPermissionSetByAnotherAdmin() {
        player.setOp(true);
        for (PlayerMock editor : List.of(admin, player)) {
            manage(editor, "create", "guide");
            click(editor, 1);
            assertTrue(chat(editor, editor.getName()));
            server.getScheduler().performOneTick();
        }
        click(admin, 7);
        manage(admin, "setperm", "guide", "group.guide");
        click(player, 7);
        assertEquals("group.guide", plugin.getConfigManager().getCommandPermission("guide"));
        assertEquals(List.of(admin.getName()), plugin.getConfigManager().getRawCommandMessages("guide"));
    }

    @Test
    void closingEditorBeforeTheNextTickDiscardsQueuedSave() {
        var original = plugin.getConfigManager().getRawCommandMessages("info");
        manage(admin, "edit", "info");
        click(admin, 9, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        click(admin, 7, ClickType.LEFT);
        admin.closeInventory();
        server.getScheduler().performOneTick();
        assertEquals(original, plugin.getConfigManager().getRawCommandMessages("info"));
    }

    @Test
    void cancelledInputDoesNotChangeTheExistingLine() {
        List<String> original = plugin.getConfigManager().getRawCommandMessages("vip");
        manage(admin, "edit", "vip");
        click(admin, 9);
        assertTrue(chat(admin, "cancel"));
        server.getScheduler().performOneTick();
        click(admin, 7);
        assertEquals(original, plugin.getConfigManager().getRawCommandMessages("vip"));
    }

    @Test
    void logoutClearsPendingChatAndDoesNotSaveDraft() {
        manage(admin, "create", "guide");
        click(admin, 1);
        assertTrue(admin.disconnect());
        assertFalse(chat(admin, "normal message"));
        assertNull(command("guide"));
    }

    @Test
    void inputTimesOutAndReleasesNormalChat() {
        manage(admin, "create", "manual");
        click(admin, 1);
        server.getScheduler().performTicks(2401);
        assertFalse(chat(admin, "normal message"));
        assertNull(command("manual"));
    }
}
