package dc.marcin0816.motdX.gui;

import dc.marcin0816.chatInfoCommand.Language;
import dc.marcin0816.chatInfoCommand.Main;
import dc.marcin0816.chatInfoCommand.Utils;
import dc.marcin0816.chatInfoCommand.commands.ChatInfoCommand;
import dc.marcin0816.motdX.model.MotdFrame;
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

/**
 * In-game editor for MOTD frames (/chatinfo motd).
 * Left-click edits line 1, right-click edits line 2, Shift-click moves,
 * Q deletes, feather adds a frame. Saves into the shared config.yml.
 */
@SuppressWarnings("DuplicatedCode") // Inventory layout mirrors MessageEditorGUI intentionally.
public class MotdEditorGUI implements Listener {

    private static final int FRAMES_PER_PAGE = 27;
    private static final int INV_SIZE = 36;
    private static final int PREVIEW_SLOT = 6;

    private final Main plugin;
    private final Map<UUID, ChatSession> chatPending = new ConcurrentHashMap<>();

    public MotdEditorGUI(Main plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void openEditor(Player player) {
        if (!player.hasPermission(ChatInfoCommand.PERMISSION)) return;
        if (plugin.getMotdManager() == null) return;
        endChat(player.getUniqueId());
        GUISession session = new GUISession(player.getUniqueId(), plugin.getMotdManager().getFramesSnapshot());
        renderGUI(player, session);
        player.sendMessage(plugin.lang().message("editor.opened", "motd"));
    }

    private void renderGUI(Player player, GUISession session) {
        int totalPages = totalPages(session);
        Language lang = plugin.lang();
        var holder = new EditorHolder(session);
        String title = "<#09566B><bold>/motd</bold> <#67737D>• <#343D4A>"
                + lang.text("gui.frames") + ": " + session.frames.size();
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
        inv.setItem(4, item(Material.NAME_TAG, "§b§l/motd",
                "§7" + lang.text("gui.frames") + "  §f" + session.frames.size(),
                "§7" + lang.text("gui.page") + "  §f" + (session.page + 1) + " §7/ §f" + totalPages));
        inv.setItem(5, filler);
        inv.setItem(PREVIEW_SLOT, previewItem(player, session));
        inv.setItem(7, item(Material.EMERALD, "§a§l" + lang.text("gui.save"), "§7" + lang.text("gui.save-hint")));
        inv.setItem(8, hasNextPage(session)
                ? item(Material.ARROW, "§e§l" + lang.text("gui.next") + " ▶", "§7" + lang.text("gui.page") + " " + (session.page + 2) + "/" + totalPages)
                : item(Material.BARRIER, "§c§l" + lang.text("gui.cancel"), "§7" + lang.text("gui.cancel-hint")));

        renderFrames(player, holder);
        player.openInventory(inv);
    }

    private void renderFrames(Player player, EditorHolder holder) {
        GUISession session = holder.session;
        Inventory inv = holder.getInventory();
        int start = session.page * FRAMES_PER_PAGE;
        int end = Math.min(start + FRAMES_PER_PAGE, session.frames.size());
        for (int i = start; i < end; i++) {
            inv.setItem(9 + (i - start), frameItem(player, i, session.frames.get(i)));
        }
        inv.setItem(PREVIEW_SLOT, previewItem(player, session));
    }

    private ItemStack previewItem(Player player, GUISession session) {
        Language lang = plugin.lang();
        String title = "§b§l" + lang.text("gui.preview");
        if (session.frames.isEmpty()) {
            return item(Material.SPYGLASS, title, "§7" + lang.text("gui.preview-empty-frame"));
        }
        int idx = Math.floorMod(session.previewIndex, session.frames.size());
        List<Component> lore = new ArrayList<>(renderLines(player, session.frames.get(idx)));
        lore.add(Component.empty());
        lore.add(Utils.colorize("§7" + lang.text("gui.frame") + " §f" + (idx + 1) + " §7/ §f" + session.frames.size()));
        lore.add(lang.message("gui.cycle"));
        return item(Material.SPYGLASS, title + " §7" + (idx + 1) + "/" + session.frames.size(), lore);
    }

    private ItemStack frameItem(Player player, int idx, MotdFrame frame) {
        Language lang = plugin.lang();
        List<Component> lines = renderLines(player, frame);
        List<Component> lore = new ArrayList<>();
        lore.add(Utils.colorize("§7" + lang.text("gui.line1") + ":"));
        lore.add(lines.get(0));
        lore.add(Utils.colorize("§7" + lang.text("gui.line2") + ":"));
        lore.add(lines.get(1));
        lore.add(Component.empty());
        lore.add(Utils.colorize("§a" + lang.text("gui.motd-left")));
        lore.add(Utils.colorize("§e" + lang.text("gui.motd-right")));
        lore.add(Utils.colorize("§e" + lang.text("gui.motd-move")));
        lore.add(Utils.colorize("§c" + lang.text("gui.motd-delete")));
        ItemStack card = item(Material.PAPER, "§b§l" + lang.text("gui.frame") + " §f#" + (idx + 1), lore);
        card.setAmount(Math.min(idx + 1, 64));
        return card;
    }

    private List<Component> renderLines(Player player, MotdFrame frame) {
        return plugin.getConfigManager().renderMessages(player, List.of(
                applyCounts(frame.line1()), applyCounts(frame.line2())));
    }

    private String applyCounts(String text) {
        return text.replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()));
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
                && click != ClickType.SHIFT_LEFT && click != ClickType.SHIFT_RIGHT
                && click != ClickType.DROP) return;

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
                    session.focusFrame((session.page - 1) * FRAMES_PER_PAGE);
                    renderGUI(player, session);
                }
            }
            case 1 -> startNewFrame(player, session);
            case PREVIEW_SLOT -> {
                if (session.frames.isEmpty()) return;
                int step = click == ClickType.RIGHT ? -1 : 1;
                session.previewIndex = Math.floorMod(session.previewIndex + step, session.frames.size());
                renderFrames(player, holder);
            }
            case 7 -> {
                player.closeInventory();
                saveChanges(player, session);
            }
            case 8 -> {
                if (hasNextPage(session)) {
                    session.focusFrame((session.page + 1) * FRAMES_PER_PAGE);
                    renderGUI(player, session);
                } else {
                    player.closeInventory();
                    player.sendMessage(plugin.lang().message("editor.cancelled"));
                }
            }
            default -> {
                if (slot < 9) return;
                int idx = session.page * FRAMES_PER_PAGE + (slot - 9);
                if (idx < 0 || idx >= session.frames.size()) return;
                if (click == ClickType.LEFT) {
                    startEdit(player, session, idx, 1);
                    return;
                }
                if (click == ClickType.RIGHT) {
                    startEdit(player, session, idx, 2);
                    return;
                }
                if (click == ClickType.DROP) {
                    session.frames.remove(idx);
                    session.focusFrame(Math.min(idx, session.frames.size() - 1));
                    renderGUI(player, session);
                    return;
                }
                int target = click == ClickType.SHIFT_LEFT ? idx - 1 : idx + 1;
                if (target < 0 || target >= session.frames.size()) return;
                Collections.swap(session.frames, idx, target);
                session.focusFrame(target);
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
            if (chat.timeout != null) chat.timeout.cancel();
            if (!player.isOnline() || !player.hasPermission(ChatInfoCommand.PERMISSION)) return;
            GUISession session = chat.session;
            if (text.equalsIgnoreCase("cancel") || text.equalsIgnoreCase(chat.cancelKeyword)) {
                player.sendMessage(plugin.lang().message("input.cancelled"));
                renderGUI(player, session);
                return;
            }
            if (chat.frameIndex >= 0) {
                if (chat.frameIndex >= session.frames.size()) return;
                MotdFrame old = session.frames.get(chat.frameIndex);
                session.frames.set(chat.frameIndex, chat.line == 1
                        ? new MotdFrame(text, old.line2(), old.playersOnline(), old.playersMax())
                        : new MotdFrame(old.line1(), text, old.playersOnline(), old.playersMax()));
                player.sendMessage(plugin.lang().message("input.changed"));
                renderGUI(player, session);
                return;
            }
            if (chat.line == 1) {
                // New frame: ask for line 2 next, keep the same chat session.
                chat.pendingLine1 = text;
                chat.line = 2;
                chat.claimed.set(false);
                scheduleTimeout(player, chat);
                chatPending.put(id, chat);
                sendPrompt(player, plugin.lang().message("input.line2"), chat.cancelKeyword);
                return;
            }
            session.frames.add(new MotdFrame(chat.pendingLine1 == null ? "" : chat.pendingLine1, text, null, null));
            session.focusFrame(session.frames.size() - 1);
            player.sendMessage(plugin.lang().message("input.changed"));
            renderGUI(player, session);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        endChat(event.getPlayer().getUniqueId());
    }

    private void endChat(UUID id) {
        ChatSession chat = chatPending.remove(id);
        if (chat != null && chat.timeout != null) chat.timeout.cancel();
    }

    @SuppressWarnings("ConstantValue") // MockBukkit returns null here during plugin shutdown despite @NotNull in API.
    private EditorHolder currentEditor(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof EditorHolder holder ? holder : null;
    }

    public void closeAll() {
        for (ChatSession chat : chatPending.values()) {
            if (chat.timeout != null) chat.timeout.cancel();
        }
        chatPending.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (currentEditor(player) != null) player.closeInventory();
        }
    }

    private void scheduleTimeout(Player player, ChatSession chat) {
        chat.timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (chatPending.remove(chat.session.owner, chat)) {
                player.sendMessage(plugin.lang().message("editor.timeout"));
            }
        }, 2400L);
    }

    private void sendPrompt(Player player, Component firstLine, String cancelKeyword) {
        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
        player.sendMessage(firstLine);
        player.sendMessage(plugin.lang().message("input.format"));
        player.sendMessage(plugin.lang().message("input.abort", cancelKeyword));
        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private void startEdit(Player player, GUISession session, int idx, int line) {
        ChatSession chat = new ChatSession(session, idx, line, plugin.lang().text("input.keyword"));
        scheduleTimeout(player, chat);
        chatPending.put(session.owner, chat);
        player.closeInventory();

        MotdFrame frame = session.frames.get(idx);
        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
        player.sendMessage(plugin.lang().message("input.edit", idx + 1));
        player.sendMessage(plugin.lang().message(line == 1 ? "gui.line1" : "gui.line2"));
        player.sendMessage(Component.text(line == 1 ? frame.line1() : frame.line2()));
        player.sendMessage(plugin.lang().message("input.format"));
        player.sendMessage(plugin.lang().message("input.abort", chat.cancelKeyword));
        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private void startNewFrame(Player player, GUISession session) {
        ChatSession chat = new ChatSession(session, -1, 1, plugin.lang().text("input.keyword"));
        scheduleTimeout(player, chat);
        chatPending.put(session.owner, chat);
        player.closeInventory();
        sendPrompt(player, plugin.lang().message("input.line1"), chat.cancelKeyword);
    }

    private void saveChanges(Player player, GUISession session) {
        if (!player.hasPermission(ChatInfoCommand.PERMISSION)) return;
        var manager = plugin.getMotdManager();
        if (manager == null) return;
        if (!session.original.equals(manager.getFramesSnapshot())) {
            player.sendMessage(plugin.lang().message("editor.stale"));
            return;
        }
        if (session.frames.equals(session.original)) {
            player.sendMessage(plugin.lang().message("editor.unchanged"));
            return;
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (MotdFrame frame : session.frames) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("line1", frame.line1());
            map.put("line2", frame.line2());
            if (frame.playersOnline() != null) map.put("players-online", frame.playersOnline());
            if (frame.playersMax() != null) map.put("players-max", frame.playersMax());
            list.add(map);
        }
        plugin.getConfig().set("motds", list);
        plugin.saveConfig();
        try {
            plugin.reloadMotdConfig();
            plugin.getMotdManager().reload();
            plugin.getIconManager().reload();
        } catch (RuntimeException e) {
            player.sendMessage(plugin.lang().message("command.reload-failed"));
            return;
        }
        player.sendMessage(plugin.lang().message("editor.updated", "motd"));
    }

    private int totalPages(GUISession s) {
        return Math.max(1, (int) Math.ceil(s.frames.size() / (double) FRAMES_PER_PAGE));
    }

    private boolean hasNextPage(GUISession s) {
        return (s.page + 1) * FRAMES_PER_PAGE < s.frames.size();
    }

    private ItemStack item(Material mat, String name, String... lore) {
        return item(mat, name, Arrays.stream(lore).map(Utils::colorize).toList());
    }

    private ItemStack item(Material mat, String name, List<Component> lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(tooltipText(Utils.colorize(name)));
        meta.lore(lore.stream().map(MotdEditorGUI::tooltipText).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private static Component tooltipText(Component text) {
        return text.colorIfAbsent(NamedTextColor.WHITE)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static final class GUISession {
        final UUID owner;
        final List<MotdFrame> original;
        final List<MotdFrame> frames;
        int page;
        int previewIndex;

        GUISession(UUID owner, List<MotdFrame> initial) {
            this.owner = owner;
            original = List.copyOf(initial);
            frames = new ArrayList<>(initial);
        }

        void focusFrame(int index) {
            if (frames.isEmpty()) {
                page = 0;
                previewIndex = 0;
                return;
            }
            int clamped = Math.clamp(index, 0, frames.size() - 1);
            page = clamped / FRAMES_PER_PAGE;
            previewIndex = clamped;
        }
    }

    private static final class ChatSession {
        final GUISession session;
        final int frameIndex; // -1 = new frame
        int line; // 1 or 2
        final String cancelKeyword;
        final AtomicBoolean claimed = new AtomicBoolean();
        String pendingLine1;
        BukkitTask timeout;

        ChatSession(GUISession session, int frameIndex, int line, String cancelKeyword) {
            this.session = session;
            this.frameIndex = frameIndex;
            this.line = line;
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
