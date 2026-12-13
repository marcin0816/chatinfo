package dc.marcin0816.chatInfoCommand;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public class ConfigManager {

    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_-]{1,64}");
    private static final Pattern PERMISSION = Pattern.compile("[\\p{L}\\p{N}_.*:-]{1,128}");
    private final Main plugin;

    public ConfigManager(Main plugin) {
        this.plugin = plugin;
    }

    public static boolean validName(String name) {
        return NAME.matcher(name).matches() && name.equals(name.toLowerCase(Locale.ROOT)) && !name.equals("chatinfo");
    }

    public static boolean validPermission(String permission) {
        return permission.isEmpty() || PERMISSION.matcher(permission).matches();
    }

    static void validate(ConfigurationSection config, Language lang) throws InvalidConfigurationException {
        if (!config.contains("commands")) return;
        ConfigurationSection commands = config.getConfigurationSection("commands");
        if (commands == null) throw new InvalidConfigurationException(lang.text("log.commands-section"));
        for (String name : commands.getKeys(false)) {
            ConfigurationSection section = commands.getConfigurationSection(name);
            if (!validName(name) || section == null || !section.isList("messages")) {
                throw new InvalidConfigurationException(lang.text("log.invalid-command", name));
            }
            if (section.contains("permission") && (!section.isString("permission")
                    || !validPermission(section.getString("permission", "")))) {
                throw new InvalidConfigurationException(lang.text("log.invalid-permission", name));
            }
        }
    }

    public List<String> getRawCommandMessages(String command) {
        return plugin.lang().commandLines(plugin.getConfig(), "commands." + command + ".messages");
    }

    public List<Component> renderMessages(CommandSender viewer, List<String> lines) {
        if (!(viewer instanceof Player player)) {
            return lines.stream().map(Utils::colorize).toList();
        }
        boolean papi = plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI");
        UnaryOperator<String> resolve = token -> {
            if (papi) {
                String resolved = PAPIHook.setPlaceholders(player, token);
                if (resolved != null && !resolved.equals(token)) return resolved;
            }
            return switch (token.toLowerCase(Locale.ROOT)) {
                case "%player_name%" -> player.getName();
                case "%server_online%" -> String.valueOf(plugin.getServer().getOnlinePlayers().size());
                default -> token;
            };
        };
        return lines.stream().map(line -> Utils.withPlaceholders(line, resolve)).toList();
    }

    public String getCommandPermission(String command) {
        return plugin.getConfig().getString("commands." + command + ".permission", null);
    }

    public String getCommandDescription(String command) {
        return plugin.lang().description(plugin.getConfig(), "commands." + command + ".description");
    }

    public List<String> getCommandAliases(String command) {
        return plugin.getConfig().getStringList("commands." + command + ".aliases").stream()
                .map(alias -> alias.toLowerCase(Locale.ROOT))
                .filter(ConfigManager::validName)
                .distinct()
                .toList();
    }

    public int getCommandCooldown(String command) {
        return plugin.getConfig().getInt("commands." + command + ".cooldown", 0);
    }

    public List<String> getAllCommands() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("commands");
        if (section == null) return List.of();
        return new ArrayList<>(section.getKeys(false));
    }

    public Component getNoPermissionMessage() {
        return Utils.colorize(plugin.lang().setting(plugin.getConfig(), "no-permission-message"));
    }

    public Component getCooldownMessage(int remainingSeconds) {
        String template = plugin.lang().setting(plugin.getConfig(), "cooldown-message");
        return Utils.colorize(template.replace("{time}", String.valueOf(remainingSeconds)));
    }
}
