package dc.marcin0816.motdX.command;

import dc.marcin0816.chatInfoCommand.Language;
import dc.marcin0816.chatInfoCommand.Main;
import dc.marcin0816.chatInfoCommand.Utils;
import dc.marcin0816.motdX.model.MotdFrame;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.stream.Stream;

/** MOTD command handler (legacy /motdx compatibility and unified settings). */
public class MotdCommand implements CommandExecutor, TabCompleter {

    private final Main plugin;

    public MotdCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        Language lang = plugin.lang();
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                if (!sender.hasPermission("motdx.reload")) { noPerms(sender); return true; }
                try {
                    plugin.reloadMotdConfig();
                } catch (RuntimeException e) {
                    sender.sendMessage(lang.message("command.reload-failed"));
                    return true;
                }
                plugin.reloadMotdModule();
                sender.sendMessage(lang.message("motd.cmd.reload",
                        plugin.getMotdManager().getFrameCount(), plugin.getIconManager().getIconCount()));
            }
            case "maintenance" -> {
                if (!sender.hasPermission("motdx.maintenance")) { noPerms(sender); return true; }
                var manager = plugin.getMotdManager();
                boolean now = !manager.isMaintenanceActive();
                manager.setMaintenanceActive(now);
                sender.sendMessage(lang.message(now ? "motd.cmd.maintenance-on" : "motd.cmd.maintenance-off"));
            }
            case "info" -> {
                if (!sender.hasPermission("motdx.info")) { noPerms(sender); return true; }
                var m = plugin.getMotdManager();
                sender.sendMessage(Utils.colorize("<gold><bold>ChatInfo<reset> <dark_gray>| <gray>" + lang.text("motd.label.info"))
                        .append(Component.newline()).append(labelLine("motd.label.frames", m.getFrameCount()))
                        .append(Component.newline()).append(labelLine("motd.label.mode", m.getMode()))
                        .append(Component.newline()).append(labelLine("motd.label.maintenance", m.isMaintenanceActive()))
                        .append(Component.newline()).append(labelLine("motd.label.icons", plugin.getIconManager().getIconCount()))
                        .append(Component.newline()).append(Utils.colorize("<dark_gray>• <gray>PlaceholderAPI: <yellow>" + plugin.hasPapi())));
            }
            case "preview" -> {
                if (!sender.hasPermission("motdx.preview")) { noPerms(sender); return true; }
                MotdFrame frame = plugin.getMotdManager().peekCurrent();
                if (frame == null) {
                    sender.sendMessage(lang.message("motd.cmd.preview-empty"));
                    return true;
                }
                int online = Bukkit.getOnlinePlayers().size();
                int max = Bukkit.getMaxPlayers();
                String line1 = frame.line1().replace("{online}", String.valueOf(online)).replace("{max}", String.valueOf(max));
                String line2 = frame.line2().replace("{online}", String.valueOf(online)).replace("{max}", String.valueOf(max));
                sender.sendMessage(Utils.colorize("<gold><bold>ChatInfo<reset> <dark_gray>| <gray>" + lang.text("motd.cmd.preview-label") + "<newline><dark_gray>┌ <reset>")
                        .append(Utils.colorize(line1)).append(Component.newline())
                        .append(Utils.colorize("<dark_gray>└ <reset>")).append(Utils.colorize(line2)));
            }
            case "set" -> {
                if (!sender.hasPermission("motdx.set")) { noPerms(sender); return true; }
                if (args.length < 2) {
                    sender.sendMessage(lang.message("motd.cmd.set-usage"));
                    return true;
                }
                String newMode = args[1].toLowerCase();
                if (!List.of("sequential", "random", "shuffle").contains(newMode)) {
                    sender.sendMessage(lang.message("motd.cmd.set-unknown"));
                    return true;
                }
                plugin.getMotdManager().setMode(newMode);
                sender.sendMessage(lang.message("motd.cmd.set-done", newMode));
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private Component labelLine(String key, Object value) {
        String label = plugin.lang().text(key) + ": <yellow>" + value;
        return Utils.colorize("<dark_gray>• <gray>" + label);
    }

    private void sendHelp(CommandSender sender) {
        Component out = Utils.colorize("<gold><bold>ChatInfo<reset> <dark_gray>| <gray>" + plugin.lang().text("motd.help.title"));
        String[][] rows = {
                {"/motdx reload", "motd.help.reload"},
                {"/motdx maintenance", "motd.help.maintenance"},
                {"/motdx preview", "motd.help.preview"},
                {"/motdx set [mode]", "motd.help.set"},
                {"/motdx info", "motd.help.info"}
        };
        for (String[] row : rows) {
            out = out.append(Component.newline()).append(Utils.colorize("<yellow>" + row[0] + " <dark_gray>- <gray>" + plugin.lang().text(row[1])));
        }
        sender.sendMessage(out);
    }

    private void noPerms(CommandSender sender) {
        sender.sendMessage(plugin.getConfigManager().getNoPermissionMessage());
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) {
            return Stream.of("reload", "maintenance", "preview", "set", "info")
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            return Stream.of("sequential", "random", "shuffle")
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
