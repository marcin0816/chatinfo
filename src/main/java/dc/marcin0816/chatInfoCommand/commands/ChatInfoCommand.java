package dc.marcin0816.chatInfoCommand.commands;

import dc.marcin0816.chatInfoCommand.ConfigManager;
import dc.marcin0816.chatInfoCommand.Main;
import dc.marcin0816.chatInfoCommand.Utils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

public class ChatInfoCommand extends Command {

    public static final String PERMISSION = "chatinformator.admin";
    private static final List<String> ACTIONS = List.of("reload", "list", "motd", "create", "edit", "delete", "setperm", "version");
    private final Main plugin;

    public ChatInfoCommand(Main plugin) {
        super("chatinfo");
        this.plugin = plugin;
        setDescription(plugin.lang().text("command.description"));
        setUsage("/" + getName() + " [reload|list|motd|create|edit|delete|setperm|version]");
        // Permission is enforced in execute(), so the command stays visible in tab-complete.
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (plugin.isRequestDenied(sender)) return true;
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(plugin.getConfigManager().getNoPermissionMessage());
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String name = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (args.length >= 2 && !ConfigManager.validName(name)) {
            sender.sendMessage(plugin.lang().message("command.invalid-name"));
            return true;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "version" -> sendVersion(sender);
            case "reload" -> plugin.reloadChatInfo(sender);
            case "list" -> listCommands(sender);
            case "motd" -> {
                if (sender instanceof Player player) {
                    var editor = plugin.getMotdEditor();
                    if (editor == null) {
                        sender.sendMessage(plugin.lang().message("command.reload-failed"));
                    } else {
                        editor.openEditor(player);
                    }
                } else {
                    sender.sendMessage(plugin.lang().message("command.player-only"));
                }
            }
            case "create", "edit", "delete", "setperm" -> {
                boolean withPermission = action.equals("setperm") && args.length == 3 && ConfigManager.validPermission(args[2]);
                if (args.length != 2 && !withPermission) {
                    sender.sendMessage(plugin.lang().message("command.usage", syntax(action)));
                } else if (action.equals("create") && !plugin.canCreate(name)) {
                    sender.sendMessage(plugin.lang().message("command.exists", name));
                } else if (!action.equals("create") && !plugin.getConfig().isConfigurationSection("commands." + name)) {
                    sender.sendMessage(plugin.lang().message("command.missing", name));
                } else if (action.equals("delete")) {
                    deleteCommand(sender, name);
                } else if (action.equals("setperm")) {
                    setCommandPermission(sender, name, withPermission ? args[2] : "");
                } else if (sender instanceof Player player) {
                    List<String> initial = action.equals("create") ? null : plugin.getConfigManager().getRawCommandMessages(name);
                    plugin.getEditorManager().openEditor(player, name, initial);
                } else {
                    sender.sendMessage(plugin.lang().message("command.player-only"));
                }
            }
            default -> sendHelp(sender);
        }

        return true;
    }

    private String syntax(String action) {
        return "/chatinfo " + action + switch (action) {
            case "reload", "list", "motd", "version" -> "";
            case "setperm" -> " " + plugin.lang().text("help.name") + " " + plugin.lang().text("help.permission");
            default -> " " + plugin.lang().text("help.name");
        };
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Utils.colorize("<dark_gray>━━━━━━━━ <gold><bold>ChatInfo</bold></gold> ━━━━━━━━"));
        for (String action : ACTIONS) {
            sender.sendMessage(Utils.colorize("<yellow>" + syntax(action) + " <dark_gray>— <gray>"
                    + plugin.lang().text("help." + action)));
        }
        sender.sendMessage(Utils.colorize("<dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private void sendVersion(CommandSender sender) {
        sender.sendMessage(Utils.colorize("<gold><bold>ChatInfo</bold></gold> <gray>v" + plugin.getPluginMeta().getVersion()));
        var motd = plugin.getMotdManager();
        if (motd != null) {
            sender.sendMessage(Utils.colorize("<dark_gray>• <gray>" + plugin.lang().text("version.frames") + ": <yellow>" + motd.getFrameCount()
                    + " <dark_gray>• <gray>" + plugin.lang().text("version.mode") + ": <yellow>" + motd.getMode()));
        }
    }

    private void listCommands(CommandSender sender) {
        List<String> commands = plugin.getConfigManager().getAllCommands();
        var lang = plugin.lang();
        sender.sendMessage(Utils.colorize("<dark_gray>━━━━━━ <gold><bold>" + lang.text("list.title")
                + " (" + commands.size() + ")</bold></gold> ━━━━━━"));
        if (commands.isEmpty()) {
            sender.sendMessage(lang.message("list.empty"));
        } else {
            for (String cmd : commands) {
                String desc = plugin.getConfigManager().getCommandDescription(cmd);
                String perm = plugin.getConfigManager().getCommandPermission(cmd);
                Command registered = plugin.getRegisteredCommand(cmd);
                String label = registered == null ? cmd + " <red>(" + lang.text("list.unavailable") + ")" : registered.getLabel();
                List<String> aliases = registered == null ? List.of() : registered.getAliases();
                int cooldown = plugin.getConfigManager().getCommandCooldown(cmd);

                String permText = (perm == null || perm.isEmpty()) ? "<green>" + lang.text("list.public") : "<aqua>" + perm;
                String aliasText = aliases.isEmpty() ? "" : " <dark_gray>(" + String.join(", ", aliases) + ")";
                String cooldownText = cooldown > 0 ? " <dark_gray>[" + lang.text("list.cooldown", cooldown) + "]" : "";

                sender.sendMessage(Utils.colorize("<yellow>/" + label + aliasText + " <dark_gray>— <white>" + desc
                        + " <dark_gray>| " + permText + cooldownText));
            }
        }
        sender.sendMessage(Utils.colorize("<dark_gray>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    private void deleteCommand(CommandSender sender, String commandName) {
        plugin.unregisterSingleCommand(commandName);
        plugin.getConfig().set("commands." + commandName, null);
        plugin.saveConfig();
        sender.sendMessage(plugin.lang().message("command.deleted", commandName));
    }

    private void setCommandPermission(CommandSender sender, String commandName, String permission) {
        plugin.getConfig().set("commands." + commandName + ".permission", permission);
        plugin.saveConfig();
        plugin.refreshPermission();
        if (permission.isEmpty()) {
            sender.sendMessage(plugin.lang().message("command.permission-cleared", commandName));
        } else {
            sender.sendMessage(plugin.lang().message("command.permission-set", commandName, permission));
        }
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        if (!sender.hasPermission(PERMISSION)) return List.of();

        if (args.length == 1) {
            return ACTIONS.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("edit") || sub.equals("delete") || sub.equals("setperm")) {
                return plugin.getConfigManager().getAllCommands().stream()
                        .filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT)))
                        .toList();
            }
        }

        return List.of();
    }
}
