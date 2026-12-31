package dc.marcin0816.chatInfoCommand;

import dc.marcin0816.motdX.command.MotdCommand;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Adapter exposing MotdX's CommandExecutor/TabCompleter through Bukkit's Command API,
 * required on Paper plugins where JavaPlugin#getCommand() and paper-plugin.yml commands
 * are unsupported.
 */
public class MotdBridgeCommand extends Command {

    private static final String USE_PERMISSION = "motdx.use";
    private final MotdCommand delegate;

    public MotdBridgeCommand(Main plugin) {
        super("motdx");
        this.delegate = new MotdCommand(plugin);
        setDescription("MOTD module commands (formerly MotdX)");
        setUsage("/motdx [reload|maintenance|preview|set|info]");
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String @NotNull [] args) {
        if (!sender.hasPermission(USE_PERMISSION)) {
            sender.sendMessage(MiniMessage.miniMessage().deserialize("<red>You don't have permission!"));
            return true;
        }
        return delegate.onCommand(sender, this, commandLabel, args);
    }

    @Override
    public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
        if (!sender.hasPermission(USE_PERMISSION)) return List.of();
        return delegate.onTabComplete(sender, this, alias, args);
    }
}
