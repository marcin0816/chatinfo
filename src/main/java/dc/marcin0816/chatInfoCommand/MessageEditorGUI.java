package dc.marcin0816.chatInfoCommand;

import dc.marcin0816.chatInfoCommand.commands.ChatInfoCommand;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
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

public class MessageEditorGUI implements Listener {

    private static final int MSGS_PER_PAGE = 27; // 3 rows × 9
    private static final int INV_SIZE = 36;       // 4 rows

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
        player.sendMessage(Utils.colorize("<green>Opened editor for <yellow>/" + commandName + "<green>."));
    }

    private void renderGUI(Player player, GUISession session) {
        int totalPages = totalPages(session);
        var holder = new EditorHolder(session);
        Inventory inv = Bukkit.createInventory(holder, INV_SIZE,
                Utils.colorize("<gold>/" + session.commandName
                        + " <dark_gray>| <gray>" + session.messages.size()
                        + " msg <dark_gray>| <gray>pg " + (session.page + 1) + "/" + totalPages));
        holder.setInventory(inv);

        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, " ");

        // Row 0 controls
        inv.setItem(0, session.page > 0
                ? item(Material.ARROW, "§e◀ Previous page", "§7Page " + session.page + "/" + totalPages)
                : filler);
        inv.setItem(1, item(Material.LIME_DYE, "§a✚ Add message", "§7Type in chat to add a new line"));
        inv.setItem(2, filler);
        inv.setItem(3, filler);
        inv.setItem(4, item(Material.BOOKSHELF,
                "§6/" + session.commandName,
                "§7Messages: §e" + session.messages.size(),
                "§7Page: §e" + (session.page + 1) + " §8/ §e" + totalPages));
        inv.setItem(5, filler);
        inv.setItem(6, filler);
        inv.setItem(7, item(Material.LIME_STAINED_GLASS_PANE, "§a✔ Save & Close", "§7Saves all changes"));
        inv.setItem(8, hasNextPage(session)
                ? item(Material.ARROW, "§eNext page ▶", "§7Page " + (session.page + 2) + "/" + totalPages)
                : item(Material.RED_STAINED_GLASS_PANE, "§c✗ Cancel", "§7Discards all changes"));

        // Rows 1-3: messages
        int start = session.page * MSGS_PER_PAGE;
        int end = Math.min(start + MSGS_PER_PAGE, session.messages.size());
        for (int i = start; i < end; i++) {
            inv.setItem(9 + (i - start), messageItem(i, session.messages.get(i)));
        }

        player.openInventory(inv);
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
        if (slot < 9 && click != ClickType.LEFT) return;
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
            handleClick(player, holder.session, slot, click);
        });
    }

    private void handleClick(Player player, GUISession session, int slot, ClickType click) {
        switch (slot) {
            case 0 -> {
                if (session.page > 0) {
                    session.page--;
                    renderGUI(player, session);
                }
            }
            case 1 -> startChatInput(player, session, -1);
            case 7 -> {
                player.closeInventory();
                saveChanges(player, session);
            }
            case 8 -> {
                if (hasNextPage(session)) {
                    session.page++;
                    renderGUI(player, session);
                } else {
                    player.closeInventory();
                    player.sendMessage(Utils.colorize("<red>Editing cancelled."));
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
                    session.page = Math.min(session.page, totalPages(session) - 1);
                } else {
                    int target = click == ClickType.SHIFT_LEFT ? idx - 1 : idx + 1;
                    if (target < 0 || target >= session.messages.size()) return;
                    Collections.swap(session.messages, idx, target);
                    session.page = target / MSGS_PER_PAGE;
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

        String text = PlainTextComponentSerializer.plainText().serialize(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!chatPending.remove(id, chat)) return;
            chat.timeout.cancel();
            if (!player.isOnline() || !player.hasPermission(ChatInfoCommand.PERMISSION)) return;
            GUISession session = chat.session;
            if (text.equalsIgnoreCase("cancel")) {
                player.sendMessage(Utils.colorize("<gray>Input cancelled."));
            } else {
                if (chat.editingIndex >= 0) session.messages.set(chat.editingIndex, text);
                else session.messages.add(text);
                int index = chat.editingIndex >= 0 ? chat.editingIndex : session.messages.size() - 1;
                session.page = index / MSGS_PER_PAGE;
                player.sendMessage(Utils.colorize("<green>✔ Message set."));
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
        ChatSession chat = new ChatSession(session, editingIndex);
        chat.timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (chatPending.remove(session.owner, chat)) {
                player.sendMessage(Utils.colorize("<gray>Editor timed out. Changes discarded."));
            }
        }, 2400L);
        chatPending.put(session.owner, chat);
        player.closeInventory();

        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
        if (editingIndex >= 0) {
            player.sendMessage(Utils.colorize("<yellow>Editing message #" + (editingIndex + 1) + ":"));
            player.sendMessage(Component.text(session.messages.get(editingIndex)));
        } else {
            player.sendMessage(Utils.colorize("<green>Type the new message:"));
        }
        player.sendMessage(Utils.colorize("<gray>Supports <white>&codes</white> and <white><MiniMessage></white> tags."));
        player.sendMessage(Utils.colorize("<gray>Type <red>cancel</red> to abort."));
        player.sendMessage(Utils.colorize("<gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private void saveChanges(Player player, GUISession session) {
        if (!player.hasPermission(ChatInfoCommand.PERMISSION)) return;
        if (session.messages.isEmpty()) {
            player.sendMessage(Utils.colorize("<red>✘ A command needs at least one message. Changes discarded."));
            return;
        }
        String cmd = session.commandName;
        boolean creating = session.original == null;
        boolean current = creating ? plugin.canCreate(cmd)
                : plugin.getConfig().isConfigurationSection("commands." + cmd)
                && session.original.equals(plugin.getConfigManager().getRawCommandMessages(cmd));
        if (!current) {
            player.sendMessage(Utils.colorize("<red>Command changed or is no longer available. Reopen the editor."));
            return;
        }
        plugin.getConfig().set("commands." + cmd + ".messages", session.messages);
        if (creating) {
            plugin.getConfig().set("commands." + cmd + ".description", "Informational command");
            plugin.getConfig().set("commands." + cmd + ".aliases", List.of());
            plugin.getConfig().set("commands." + cmd + ".cooldown", 0);
            plugin.getConfig().set("commands." + cmd + ".permission", "");
        }
        plugin.saveConfig();
        if (creating) {
            plugin.registerSingleCommand(cmd);
            player.sendMessage(Utils.colorize("<green>✔ Created command <yellow>/" + cmd + "<green>!"));
        } else {
            player.sendMessage(Utils.colorize("<green>✔ Updated command <yellow>/" + cmd + "<green>!"));
        }
    }

    private int totalPages(GUISession s) {
        return Math.max(1, (int) Math.ceil(s.messages.size() / (double) MSGS_PER_PAGE));
    }

    private boolean hasNextPage(GUISession s) {
        return (s.page + 1) * MSGS_PER_PAGE < s.messages.size();
    }

    private ItemStack item(Material mat, String name, String... lore) {
        ItemStack is = new ItemStack(mat);
        ItemMeta meta = is.getItemMeta();
        meta.displayName(Utils.colorize(name));
        if (lore.length > 0)
            meta.lore(Arrays.stream(lore).map(Utils::colorize).toList());
        is.setItemMeta(meta);
        return is;
    }

    private ItemStack messageItem(int idx, String raw) {
        String preview = raw.length() > 42 ? raw.substring(0, 39) + "..." : raw;
        ItemStack is = new ItemStack(Material.PAPER, Math.min(idx + 1, 64));
        ItemMeta meta = is.getItemMeta();
        meta.displayName(Component.text("#" + (idx + 1) + " " + preview, NamedTextColor.WHITE));
        meta.lore(List.of(
                Component.text(raw, NamedTextColor.DARK_GRAY),
                Utils.colorize(""),
                Utils.colorize("§7Left-click §fto edit"),
                Utils.colorize("§7Right-click §cto delete"),
                Utils.colorize("§7Shift+Left §fmove up  §7Shift+Right §fmove down")
        ));
        is.setItemMeta(meta);
        return is;
    }

    private static final class GUISession {
        final UUID owner;
        final String commandName;
        final List<String> original;
        final List<String> messages;
        int page;

        GUISession(UUID owner, String name, List<String> initial) {
            this.owner = owner;
            commandName = name;
            original = initial == null ? null : List.copyOf(initial);
            messages = initial == null ? new ArrayList<>() : new ArrayList<>(initial);
        }
    }

    private static final class ChatSession {
        final GUISession session;
        final int editingIndex;
        final AtomicBoolean claimed = new AtomicBoolean();
        BukkitTask timeout;

        ChatSession(GUISession session, int editingIndex) {
            this.session = session;
            this.editingIndex = editingIndex;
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
