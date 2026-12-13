package dc.marcin0816.chatInfoCommand;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class DynamicCommand extends Command {

    private final Main plugin;
    private final String commandName;

    public DynamicCommand(Main plugin, String commandName) {
        super(commandName);
        this.plugin = plugin;
        this.commandName = commandName;

        setDescription(plugin.getConfigManager().getCommandDescription(commandName));
        setUsage("/" + commandName);
        setAliases(plugin.getConfigManager().getCommandAliases(commandName));

        String permission = plugin.getConfigManager().getCommandPermission(commandName);
        if (permission != null && !permission.isEmpty()) {
            setPermission(permission);
        }
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!plugin.allowRequest(sender)) return true;
        String permission = plugin.getConfigManager().getCommandPermission(commandName);
        if (permission != null && !permission.isEmpty() && !sender.hasPermission(permission)) {
            sender.sendMessage(plugin.getConfigManager().getNoPermissionMessage());
            return true;
        }

        if (sender instanceof Player player) {
            int remaining = plugin.takeCooldown(player, commandName);
            if (remaining > 0) {
                sender.sendMessage(plugin.getConfigManager().getCooldownMessage(remaining));
                return true;
            }
        }

        boolean papiEnabled = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");

        if (papiEnabled && sender instanceof Player player) {
            for (String raw : plugin.getConfigManager().getRawCommandMessages(commandName)) {
                sender.sendMessage(Utils.withPlaceholders(raw, token -> PAPIHook.setPlaceholders(player, token)));
            }
        } else {
            plugin.getConfigManager().getCommandMessages(commandName).forEach(sender::sendMessage);
        }

        return true;
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        return List.of(); // Informational commands take no arguments.
    }
}
