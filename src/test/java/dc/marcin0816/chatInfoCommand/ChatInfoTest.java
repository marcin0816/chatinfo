package dc.marcin0816.chatInfoCommand;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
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
import java.nio.file.StandardCopyOption;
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

    private List<Component> preview() {
        var item = admin.getOpenInventory().getTopInventory().getItem(6);
        assertNotNull(item);
        assertEquals(Material.SPYGLASS, item.getType());
        var lore = item.getItemMeta().lore();
        assertNotNull(lore);
        return lore;
    }

    private String previewLine(int index) {
        return PlainTextComponentSerializer.plainText().serialize(preview().get(index));
    }

    private void reloadLanguage(String language) {
        plugin.getConfig().set("language", language);
        plugin.saveConfig();
        manage(admin, "reload");
    }

    private String itemName(int slot) {
        var item = admin.getOpenInventory().getTopInventory().getItem(slot);
        return PlainTextComponentSerializer.plainText().serialize(item.getItemMeta().displayName());
    }

    @Test
    void switchingLanguagesTranslatesStockCommandsAndEditorWithoutWritingTranslations() throws IOException {
        var file = plugin.getDataFolder().toPath().resolve("config.yml");
        var english = plugin.getConfig().getStringList("commands.info.messages");
        reloadLanguage("PL");
        assertTrue(next(admin).contains("Przeładowano konfigurację"));
        assertEquals("Informacje o serwerze", command("info").getDescription());
        assertTrue(command("chatinfo").getDescription().contains("Zarządzanie"));
        manage(admin, "setperm");
        assertEquals("Użycie: /chatinfo setperm <nazwa> [uprawnienie]", next(admin));
        byte[] before = Files.readAllBytes(file);
        manage(admin, "edit", "info");
        assertTrue(next(admin).contains("Otwarto edytor"));
        assertEquals("Podgląd", itemName(6));
        assertEquals("Zapisz i zamknij", itemName(7));
        assertEquals("Wiadomość #1 / 5", itemName(9));
        use(player, "chatinfo:info");
        assertEquals(previewLine(0), next(player));
        assertEquals("Witaj na serwerze! Miłej zabawy!", next(player).strip());
        click(admin, 7);
        assertTrue(next(admin).contains("Brak zmian"));
        assertArrayEquals(before, Files.readAllBytes(file));
        reloadLanguage("pt-BR");
        assertTrue(next(admin).contains("Configuração recarregada"));
        assertEquals("Informações do servidor", command("info").getDescription());
        manage(admin, "edit", "info");
        assertEquals("Prévia", itemName(6));
        assertEquals("Salvar e fechar", itemName(7));
        assertTrue(previewLine(1).contains("Boas-vindas"));
        assertEquals(english, plugin.getConfig().getStringList("commands.info.messages"));
        reloadLanguage("en");
        assertEquals(english, plugin.getConfigManager().getRawCommandMessages("info"));
    }

    @Test
    void polishHelpAndPlayerFeedbackUseTheReloadedLanguage() {
        reloadLanguage("pl");
        next(admin);
        manage(admin);
        next(admin);
        assertTrue(next(admin).contains("Przeładuj konfigurację"));
        manage(player, "list");
        assertTrue(next(player).contains("Nie masz uprawnień"));
        assertTrue(PlainTextComponentSerializer.plainText().serialize(command("chatinfo").permissionMessage())
                .contains("Nie masz uprawnień"));
        use(player, "zasady");
        assertTrue(next(player).contains("REGULAMIN"));
        for (int i = 0; i < 5; i++) next(player);
        use(player, "rules");
        assertTrue(next(player).matches("✘ Odczekaj \\d+ s .*"));
    }

    @Test
    void localizedChatCancellationRespectsThePromptAcrossReloads() {
        reloadLanguage("pl");
        manage(admin, "create", "guide");
        click(admin, 1);
        reloadLanguage("pt_BR");
        assertTrue(chat(admin, "ANULUJ"));
        server.getScheduler().performOneTick();
        assertEquals("Prévia", itemName(6));
        assertTrue(previewLine(0).contains("Adicione uma mensagem"));
        for (String cancel : List.of("cancelar", "cancel")) {
            click(admin, 1);
            assertTrue(chat(admin, cancel));
            server.getScheduler().performOneTick();
            assertTrue(previewLine(0).contains("Adicione uma mensagem"));
        }
        assertNull(command("guide"));
    }

    @Test
    void customMessagesAndDescriptionsSurviveLanguageSwitches() {
        var cfg = plugin.getConfig();
        cfg.set("reload-message", "&aOK");
        cfg.set("no-permission-message", "&cVIP only");
        cfg.set("cooldown-message", "&e{time} sec");
        cfg.set("commands.info.description", "Our community");
        var mixed = cfg.getStringList("commands.info.messages");
        mixed.set(2, "<green>Our Discord: <aqua>example.org");
        cfg.set("commands.info.messages", mixed);
        cfg.set("commands.vip.permission", "private.vip");
        for (String code : List.of("pl", "pt-BR")) {
            reloadLanguage(code);
            assertEquals("OK", next(admin));
            assertEquals("Our community", command("info").getDescription());
            assertEquals(mixed, plugin.getConfigManager().getRawCommandMessages("info"));
            use(player, "vip");
            assertEquals("VIP only", next(player));
            assertEquals("3 sec", PlainTextComponentSerializer.plainText()
                    .serialize(plugin.getConfigManager().getCooldownMessage(3)));
        }
    }

    @Test
    void invalidReloadKeepsActiveLanguageAndOldOrUnknownSettingsUseEnglish() throws IOException {
        reloadLanguage("pt-BR");
        next(admin);
        Files.writeString(plugin.getDataFolder().toPath().resolve("config.yml"), "language: pl\ncommands: []\n");
        manage(admin, "reload");
        assertTrue(next(admin).contains("configuração anterior"));
        assertEquals("Regras do servidor", command("rules").getDescription());
        reloadLanguage(null);
        assertTrue(next(admin).contains("Configuration reloaded"));
        reloadLanguage("unsupported");
        assertEquals("Server rules", command("rules").getDescription());
    }

    @Test
    void discordCardShowsFormattedLinkInsteadOfTemplateAndSeparateShortcuts() {
        manage(admin, "edit", "info");
        var plain = PlainTextComponentSerializer.plainText();
        var card = admin.getOpenInventory().getTopInventory().getItem(11).getItemMeta();
        assertEquals("Message #3 / 5", plain.serialize(card.displayName()));
        assertEquals(TextDecoration.State.FALSE, card.displayName().decoration(TextDecoration.ITALIC));
        var lore = card.lore();
        assertEquals("Discord: dc.yourserver.com", plain.serialize(lore.getFirst()).strip());
        assertEquals(preview().get(2), lore.getFirst());
        String colored = LegacyComponentSerializer.legacySection().serialize(lore.getFirst());
        assertTrue(colored.contains("§a"));
        assertTrue(colored.contains("§bdc.yourserver.com"));
        for (Component text : lore) {
            assertEquals(TextDecoration.State.FALSE, text.decoration(TextDecoration.ITALIC));
        }
        assertTrue(plain.serialize(lore.get(4)).endsWith("Move up"));
        assertTrue(plain.serialize(lore.get(5)).endsWith("Move down"));
    }

    @Test
    void cardsPreserveExplicitItalicsAndHideUnavailableActions() {
        plugin.getConfig().set("commands.info.messages", List.of("<italic>Hi %player_name%</italic>"));
        manage(admin, "edit", "info");
        var card = admin.getOpenInventory().getTopInventory().getItem(9).getItemMeta();
        var colored = LegacyComponentSerializer.legacySection().serialize(card.lore().getFirst());
        assertTrue(colored.contains("§o"));
        assertTrue(colored.contains("Admin"));
        assertTrue(card.lore().stream().map(PlainTextComponentSerializer.plainText()::serialize)
                .noneMatch(line -> line.contains("Shift")));
    }

    @Test
    void draftPreviewShowsColorsAndLiveValuesWithoutSavingOrRegistering() throws IOException {
        var file = plugin.getDataFolder().toPath().resolve("config.yml");
        byte[] before = Files.readAllBytes(file);
        manage(admin, "create", "guide");
        assertTrue(previewLine(0).contains("Add a message"));
        for (String line : List.of("<gold>Olá, %player_name%!</gold>", "&aOnline: %server_online%")) {
            click(admin, 1);
            assertTrue(chat(admin, line));
            server.getScheduler().performOneTick();
        }
        assertEquals("Olá, Admin!", previewLine(0));
        assertEquals("Online: 2", previewLine(1));
        var legacy = LegacyComponentSerializer.legacySection();
        assertTrue(legacy.serialize(preview().get(0)).contains("§6"));
        assertTrue(legacy.serialize(preview().get(1)).contains("§a"));
        server.addPlayer("Visitor");
        click(admin, 6);
        assertEquals("Online: 3", previewLine(1));
        assertEquals(preview().get(1), admin.getOpenInventory().getTopInventory().getItem(10).getItemMeta().lore().getFirst());
        click(admin, 8);
        assertNull(command("guide"));
        assertFalse(plugin.getConfig().contains("commands.guide"));
        assertArrayEquals(before, Files.readAllBytes(file));
        assertNull(player.nextComponentMessage());
    }

    @Test
    void previewOfEditedCommandLeavesLiveMessagesAndCooldownAlone() {
        plugin.getConfig().set("commands.rules.messages", List.of("Old"));
        manage(admin, "edit", "rules");
        click(admin, 9);
        assertTrue(chat(admin, "Hello %player_name% %unknown_value%"));
        server.getScheduler().performOneTick();
        click(admin, 6);
        assertEquals("Hello Admin %unknown_value%", previewLine(0));
        assertEquals(List.of("Old"), plugin.getConfigManager().getRawCommandMessages("rules"));
        assertEquals(0, plugin.takeCooldown(admin, "rules"));
        use(player, "rules");
        assertEquals("Old", next(player));
        click(admin, 7);
        use(player, "rules");
        assertTrue(next(player).contains("wait"));
        PlayerMock visitor = server.addPlayer("Visitor");
        use(visitor, "rules");
        assertEquals("Hello Visitor %unknown_value%", next(visitor));
    }

    @Test
    void previewPagesAreIndependentAndFollowTheLastEditedLine() {
        var lines = IntStream.rangeClosed(1, 28).mapToObj(Integer::toString).toList();
        plugin.getConfig().set("commands.info.messages", lines);
        manage(admin, "edit", "info");
        assertEquals("1", previewLine(0));
        assertEquals("9", previewLine(8));
        click(admin, 6);
        assertEquals("10", previewLine(0));
        click(admin, 6, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        assertEquals("1", previewLine(0));
        click(admin, 6, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        assertEquals("28", previewLine(0));
        click(admin, 9);
        assertTrue(chat(admin, "first"));
        server.getScheduler().performOneTick();
        assertEquals("first", previewLine(0));
        click(admin, 8);
        assertEquals("28", previewLine(0));
        click(admin, 9, ClickType.RIGHT);
        server.getScheduler().performOneTick();
        assertEquals("27", previewLine(8));
        assertEquals(lines, plugin.getConfigManager().getRawCommandMessages("info"));
    }

    @Test
    void brazilianExampleLoadsAndRespectsAliasesPermissionsAndCooldowns() throws IOException {
        try (var example = Main.class.getResourceAsStream("/examples/config-pt-BR.yml")) {
            assertNotNull(example);
            Files.copy(example, plugin.getDataFolder().toPath().resolve("config.yml"), StandardCopyOption.REPLACE_EXISTING);
        }
        manage(admin, "reload");
        assertTrue(next(admin).contains("Configuração recarregada"));
        manage(admin, "edit", "servidor");
        assertEquals("Prévia", itemName(6));
        assertEquals("Nossa comunidade", previewLine(0));
        assertEquals("Jogadores online: 2", previewLine(2));
        use(player, "comunidade");
        assertEquals("Nossa comunidade", next(player));
        assertTrue(next(player).contains("Olá, Player!"));
        assertEquals("Jogadores online: 2", next(player));
        assertTrue(next(player).contains("/regras"));
        assertTrue(next(player).contains("Discord"));
        use(player, "beneficios");
        assertTrue(next(player).contains("permissão"));
        use(player, "regulamento");
        for (int i = 0; i < 5; i++) next(player);
        use(player, "regras");
        assertTrue(next(player).matches("Aguarde \\d+s .*"));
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
        assertNull(player.nextComponentMessage());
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
        assertNull(player.nextComponentMessage());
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
