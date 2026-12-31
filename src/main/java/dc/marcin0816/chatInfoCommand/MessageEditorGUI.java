package dc.marcin0816.chatInfoCommand;

import dc.marcin0816.chatInfoCommand.commands.ChatInfoCommand;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@SuppressWarnings("DuplicatedCode") // Inventory layout shared intentionally with the MOTD editor.
public class MessageEditorGUI implements Listener {

    private static final int MSGS_PER_PAGE = 27; // 3 rows × 9
    private static final int INV_SIZE = 36;       // 4 rows
    private static final int PREVIEW_SLOT = 6;
    private static final int PREVIEW_LINES = 9;

    private final Main plugin;
    private final Map<UUID, ChatSession> chatPending = new ConcurrentHashMap<>();

    public MessageEditorGUI(Main plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void openEditor(Player player, String commandName, List<String> initial) {
        if (!player.hasPermission(ChatInfoCommand.PERMISSION) || !ConfigManager.validName(commandName)) return;
        endChat(player.getUniqueId());
        GUISession session = new GUISession(player.getUniqueId(), commandName, initial);
        renderGUI(player, session);
        player.sendMessage(plugin.lang().message("editor.opened", commandName));
    }

    private void renderGUI(Player player, GUISession session) {
        int totalPages = totalPages(session);
        Language lang = plugin.lang();
        var holder = new EditorHolder(session);
        // Use darker colors on the light inventory header than on item tooltips.
        String title = "<#09566B><bold>/" + session.commandName + "</bold> <#67737D>• <#343D4A>"
                + lang.text("gui.lines", session.messages.size());
        if (totalPages > 1) title += " <#67737D>• <#343D4A>" + (session.page + 1) + "/" + totalPages;
        Inventory inv = Bukkit.createInventory(holder, INV_SIZE, Utils.colorize(title));
        holder.setInventory(inv);

        ItemStack filler = new ItemStack(Material.CYAN_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.setHideTooltip(true);
        filler.setItemMeta(fillerMeta);
        inv.setItem(0, session.page > 0
                ? item(Material.ARROW, "§e§l◀ " + lang.text("gui.previous"), "§7" + lang.text("gui.page") + " " + session.page + "/" + totalPages)
                : filler);
        inv.setItem(1, item(Material.FEATHER, "§a§l+ " + lang.text("gui.add"), "§7" + lang.text("gui.add-hint")));
        inv.setItem(2, filler);
        inv.setItem(3, filler);
        inv.setItem(4, item(Material.NAME_TAG, "§b§l/" + session.commandName,
                "§7" + lang.text("gui.messages") + "  §f" + session.messages.size(),
                "§7" + lang.text("gui.page") + "  §f" + (session.page + 1) + " §7/ §f" + totalPages));
        inv.setItem(5, filler);
        inv.setItem(7, item(Material.EMERALD, "§a§l" + lang.text("gui.save"), "§7" + lang.text("gui.save-hint")));
        inv.setItem(8, hasNextPage(session)
                ? item(Material.ARROW, "§e§l" + lang.text("gui.next") + " ▶", "§7" + lang.text("gui.page") + " " + (session.page + 2) + "/" + totalPages)
                : item(Material.BARRIER, "§c§l" + lang.text("gui.cancel"), "§7" + lang.text("gui.cancel-hint")));

        renderMessages(player, holder);
        player.openInventory(inv);
    }

    private void renderMessages(Player player, EditorHolder holder) {
        GUISession session = holder.session;
        Inventory inv = holder.getInventory();
        int start = session.page * MSGS_PER_PAGE;
        int end = Math.min(start + MSGS_PER_PAGE, session.messages.size());
        ConfigManager config = plugin.getConfigManager();
        List<Component> lines = config.renderMessages(player, session.messages.subList(start, end));
        for (int i = start; i < end; i++) {
            inv.setItem(9 + (i - start), messageItem(i, session.messages.size(), lines.get(i - start)));
        }

        // Reuse the same placeholder values for the cards and the spyglass.
        int from = session.previewPage * PREVIEW_LINES;
        int to = Math.min(from + PREVIEW_LINES, session.messages.size());
        List<Component> preview = from >= start && to <= end
                ? lines.subList(from - start, to - start)
                : config.renderMessages(player, session.messages.subList(from, to));
        inv.setItem(PREVIEW_SLOT, previewItem(session, preview));
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof EditorHolder) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof EditorHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || !holder.session.owner.equals(player.getUniqueId())) return;
        int slot = event.getRawSlot();
        ClickType click = event.getClick();
        if (holder.queued || slot < 0 || slot >= INV_SIZE) return;
        if (slot < 9 && click != ClickType.LEFT && !(slot == PREVIEW_SLOT && click == ClickType.RIGHT)) return;
        if (click != ClickType.LEFT && click != ClickType.RIGHT
                && click != ClickType.SHIFT_LEFT && click != ClickType.SHIFT_RIGHT) return;

        // Never open/close a view inside its click event. Ignore queued clicks from obsolete views.
        holder.queued = true;
        Bukkit.getScheduler().runTask(plugin, () -> {
            holder.queued = false;
            if (!player.isOnline() || currentEditor(player) != holder) return;
            if (!player.hasPermission(ChatInfoCommand.PERMISSION)) {
                player.closeInventory();
                player.sendMessage(plugin.getConfigManager().getNoPermissionMessage());
                return;
            }
            handleClick(player, holder, slot, click);
        });
    }

    private void handleClick(Player player, EditorHolder holder, int slot, ClickType click) {
        GUISession session = holder.session;
        switch (slot) {
            case 0 -> {
                if (session.page > 0) {
                    session.focusLine((session.page - 1) * MSGS_PER_PAGE);
                    renderGUI(player, session);
                }
            }
            case 1 -> startChatInput(player, session, -1);
            case PREVIEW_SLOT -> {
                if (session.messages.isEmpty()) return;
                int step = click == ClickType.RIGHT ? -1 : 1;
                session.previewPage = Math.floorMod(session.previewPage + step, session.previewPages());
                renderMessages(player, holder);
            }
            case 7 -> {
                player.closeInventory();
                saveChanges(player, session);
            }
            case 8 -> {
                if (hasNextPage(session)) {
                    session.focusLine((session.page + 1) * MSGS_PER_PAGE);
                    renderGUI(player, session);
                } else {
                    player.closeInventory();
                    player.sendMessage(plugin.lang().message("editor.cancelled"));
                }
            }
            default -> {
                if (slot < 9) return;
                int idx = session.page * MSGS_PER_PAGE + (slot - 9);
                if (idx >= session.messages.size()) return;
                if (click == ClickType.LEFT) {
                    startChatInput(player, session, idx);
                    return;
                }
                if (click == ClickType.RIGHT) {
                    session.messages.remove(idx);
                    session.focusLine(Math.min(idx, session.messages.size() - 1));
                } else {
                    int target = click == ClickType.SHIFT_LEFT ? idx - 1 : idx + 1;
                    if (target < 0 || target >= session.messages.size()) return;
                    Collections.swap(session.messages, idx, target);
                    session.focusLine(target);
                }
                renderGUI(player, session);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        ChatSession chat = chatPending.get(id);
        if (chat == null) return;
        event.setCancelled(true);
        if (!chat.claimed.compareAndSet(false, true)) return;

        String text = Utils.inputText(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!chatPending.remove(id, chat)) return;
            chat.timeout.cancel();
            if (!player.isOnline() || !player.hasPermission(ChatInfoCommand.PERMISSION)) return;
            GUISession session = chat.session;
            // Honor the keyword shown in the prompt even if another admin has since changed the language.
            if (text.equalsIgnoreCase("cancel") || text.equalsIgnoreCase(chat.cancelKeyword)) {
                player.sendMessage(plugin.lang().message("input.cancelled"));
            } else {
                if (chat.editingIndex >= 0) session.messages.set(chat.editingIndex, text);
                else session.messages.add(text);
                int index = chat.editingIndex >= 0 ? chat.editingIndex : session.messages.size() - 1;
                session.focusLine(index);
                player.sendMessage(plugin.lang().message("input.changed"));
            }
            renderGUI(player, session);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        endChat(event.getPlayer().getUniqueId());
    }

    private void endChat(UUID id) {
        ChatSession chat = chatPending.remove(id);
        if (chat != null) chat.timeout.cancel();
    }

    @SuppressWarnings("ConstantValue") // MockBukkit returns null here during plugin shutdown despite @NotNull in API.
    private EditorHolder currentEditor(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof EditorHolder holder ? holder : null;
    }

    void closeAll() {
        chatPending.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (currentEditor(player) != null) player.closeInventory();
        }
    }

    private void startChatInput(Player player, GUISession session, int editingIndex) {
        Language lang = plugin.lang();
        ChatSession chat = new ChatSession(session, editingIndex, lang.text("input.keyword"));
        chat.timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (chatPending.remove(session.owner, chat)) {
                player.sendMessage(plugin.lang().message("editor.timeout"));
            }
        }, 2400L);
        chatPending.put(session.owner, chat);
        player.closeInventory();

        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
        if (editingIndex >= 0) {
            player.sendMessage(lang.message("input.edit", editingIndex + 1));
            player.sendMessage(Component.text(session.messages.get(editingIndex)));
        } else {
            player.sendMessage(lang.message("input.new"));
        }
        player.sendMessage(lang.message("input.format"));
        player.sendMessage(lang.message("input.abort", chat.cancelKeyword));
        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private void saveChanges(Player player, GUISession session) {
        if (!player.hasPermission(ChatInfoCommand.PERMISSION)) return;
        if (session.messages.isEmpty()) {
            player.sendMessage(plugin.lang().message("editor.empty"));
            return;
        }
        String cmd = session.commandName;
        boolean creating = session.original == null;
        boolean current = creating ? plugin.canCreate(cmd)
                : plugin.getConfig().isConfigurationSection("commands." + cmd)
                && session.original.equals(plugin.getConfigManager().getRawCommandMessages(cmd));
        if (!current) {
            player.sendMessage(plugin.lang().message("editor.stale"));
            return;
        }
        if (session.messages.equals(session.original)) {
            player.sendMessage(plugin.lang().message("editor.unchanged"));
            return;
        }
        plugin.getConfig().set("commands." + cmd + ".messages", session.messages);
        if (creating) {
            plugin.getConfig().set("commands." + cmd + ".aliases", List.of());
            plugin.getConfig().set("commands." + cmd + ".cooldown", 0);
            plugin.getConfig().set("commands." + cmd + ".permission", "");
        }
        plugin.saveConfig();
        if (creating) {
            plugin.registerSingleCommand(cmd);
            player.sendMessage(plugin.lang().message("editor.created", cmd));
        } else {
            player.sendMessage(plugin.lang().message("editor.updated", cmd));
        }
    }

    private int totalPages(GUISession s) {
        return Math.max(1, (int) Math.ceil(s.messages.size() / (double) MSGS_PER_PAGE));
    }

    private boolean hasNextPage(GUISession s) {
        return (s.page + 1) * MSGS_PER_PAGE < s.messages.size();
    }

    private ItemStack previewItem(GUISession session, List<Component> lines) {
        Language lang = plugin.lang();
        String title = "§b§l" + lang.text("gui.preview");
        if (lines.isEmpty()) {
            return item(Material.SPYGLASS, title, "§7" + lang.text("gui.preview-empty"));
        }

        int pages = session.previewPages();
        List<Component> lore = new ArrayList<>(lines);
        lore.add(Component.empty());
        if (pages == 1) {
            lore.add(lang.message("gui.refresh"));
        } else {
            lore.add(Utils.colorize("§b" + lang.text("gui.left") + "  §7" + lang.text("gui.next")));
            lore.add(Utils.colorize("§b" + lang.text("gui.right") + "  §7" + lang.text("gui.previous")));
        }
        String page = pages == 1 ? "" : " §7" + (session.previewPage + 1) + "/" + pages;
        return item(Material.SPYGLASS, title + page, lore);
    }

    private ItemStack messageItem(int idx, int count, Component line) {
        Language lang = plugin.lang();
        List<Component> lore = new ArrayList<>();
        lore.add(line);
        lore.add(Component.empty());
        lore.add(Utils.colorize("§a" + lang.text("gui.left") + "  §8›  §f" + lang.text("gui.edit")));
        lore.add(Utils.colorize("§c" + lang.text("gui.right") + "  §8›  §f" + lang.text("gui.delete")));
        if (idx > 0) lore.add(Utils.colorize("§eShift + " + lang.text("gui.shift-left") + "  §8›  §f" + lang.text("gui.up")));
        if (idx + 1 < count) lore.add(Utils.colorize("§eShift + " + lang.text("gui.shift-right") + "  §8›  §f" + lang.text("gui.down")));

        ItemStack card = item(Material.PAPER, "§b§l" + lang.text("gui.message") + " §f#" + (idx + 1) + " §7/ " + count, lore);
        card.setAmount(Math.min(idx + 1, 64));
        return card;
    }

    private ItemStack item(Material mat, String name, String... lore) {
        return item(mat, name, Arrays.stream(lore).map(Utils::colorize).toList());
    }

    private ItemStack item(Material mat, String name, List<Component> lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(tooltipText(Utils.colorize(name)));
        meta.lore(lore.stream().map(MessageEditorGUI::tooltipText).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private static Component tooltipText(Component text) {
        // Override vanilla's purple/italic defaults, but respect explicit formatting.
        return text.colorIfAbsent(NamedTextColor.WHITE)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static final class GUISession {
        final UUID owner;
        final String commandName;
        final List<String> original;
        final List<String> messages;
        int page;
        int previewPage;

        GUISession(UUID owner, String name, List<String> initial) {
            this.owner = owner;
            commandName = name;
            original = initial == null ? null : List.copyOf(initial);
            messages = initial == null ? new ArrayList<>() : new ArrayList<>(initial);
        }

        void focusLine(int index) {
            int line = Math.max(0, index);
            page = line / MSGS_PER_PAGE;
            previewPage = line / PREVIEW_LINES;
        }

        int previewPages() {
            return Math.max(1, Math.ceilDiv(messages.size(), PREVIEW_LINES));
        }
    }

    private static final class ChatSession {
        final GUISession session;
        final int editingIndex;
        final String cancelKeyword;
        final AtomicBoolean claimed = new AtomicBoolean();
        BukkitTask timeout;

        ChatSession(GUISession session, int editingIndex, String cancelKeyword) {
            this.session = session;
            this.editingIndex = editingIndex;
            this.cancelKeyword = cancelKeyword;
        }
    }

    private static final class EditorHolder implements InventoryHolder {
        final GUISession session;
        boolean queued;
        private Inventory inventory;

        EditorHolder(GUISession session) { this.session = session; }
        void setInventory(Inventory inv) { this.inventory = inv; }
        @Override public @org.jetbrains.annotations.NotNull Inventory getInventory() { return inventory; }
    }
}
