package dc.marcin0816.chatInfoCommand;

import dc.marcin0816.chatInfoCommand.commands.ChatInfoCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class Main extends JavaPlugin {

    private static final String PREFIX = "chatinfo";
    private final Map<String, Command> registered = new HashMap<>();
    private final CommandLimits limits = new CommandLimits(System::nanoTime);
    private FileConfiguration config;
    private Language language = Language.EN;
    private ConfigManager configManager;
    private MessageEditorGUI editorManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();
        configManager = new ConfigManager(this);
        editorManager = new MessageEditorGUI(this);

        register(new ChatInfoCommand(this));
        registerCommandsFromConfig();
        getServer().getScheduler().runTaskTimer(this, limits::prune, 1200L, 1200L);

        getLogger().info(language.text("log.enabled"));
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().info(language.text("log.papi"));
        }
    }

    @Override
    public void onDisable() {
        if (editorManager != null) editorManager.closeAll();
        for (String name : new ArrayList<>(registered.keySet())) unregister(name);
        getLogger().info(language.text("log.disabled"));
    }

    @Override
    public @NotNull FileConfiguration getConfig() {
        if (config == null) reloadConfig();
        return config;
    }

    @Override
    public void reloadConfig() {
        // Validate first. A failed reload must not replace permission rules or restore bundled examples.
        YamlConfiguration next = new YamlConfiguration();
        Language selected = language;
        try {
            next.load(new File(getDataFolder(), "config.yml"));
            selected = Language.select(next.getString("language", "en"), getLogger());
            ConfigManager.validate(next, selected);
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException(selected.text("log.load-error", e.getMessage()), e);
        }
        config = next;
        language = selected;
    }

    public Language lang() {
        return language;
    }

    public boolean allowRequest(CommandSender sender) {
        return !(sender instanceof Player player)
                || limits.allow(player.getUniqueId(), getConfig().getInt("max-commands-per-second", 10));
    }

    int takeCooldown(Player player, String name) {
        return limits.takeCooldown(player.getUniqueId(), name, configManager.getCommandCooldown(name));
    }

    public boolean canCreate(String name) {
        return ConfigManager.validName(name) && !getConfig().contains("commands." + name) && available(name);
    }

    private boolean available(String name) {
        CommandMap map = getServer().getCommandMap();
        return map.getCommand(name) == null && map.getCommand(PREFIX + ":" + name) == null;
    }

    private void registerCommandsFromConfig() {
        for (String name : configManager.getAllCommands()) register(new DynamicCommand(this, name));
    }

    private void register(Command command) {
        String name = command.getName();
        CommandMap map = getServer().getCommandMap();
        // Never allow Bukkit to replace another plugin's alias or a built-in command.
        String label = map.getCommand(name) == null ? name : PREFIX + ":" + name;
        if (!available(label)) {
            getLogger().warning(language.text("log.conflict", name));
            return;
        }
        command.setLabel(label);
        command.permissionMessage(configManager.getNoPermissionMessage());
        command.setAliases(command.getAliases().stream()
                .filter(alias -> !getConfig().contains("commands." + alias) && available(alias))
                .toList());
        map.register(label, PREFIX, command);
        if (!label.equals(name)) {
            // register() always creates a fallback. Avoid exposing /chatinfo:chatinfo:name.
            removeOwned(map.getKnownCommands(), PREFIX + ":" + label, command);
            getLogger().info(language.text("log.fallback", name, label));
        }
        registered.put(name, command);
    }

    public Command getRegisteredCommand(String name) {
        return registered.get(name);
    }

    void registerSingleCommand(String commandName) {
        register(new DynamicCommand(this, commandName));
        syncCommands();
    }

    public void refreshPermission(String name) {
        Command command = registered.get(name);
        if (command == null) return;
        String permission = configManager.getCommandPermission(name);
        command.setPermission(permission == null || permission.isEmpty() ? null : permission);
        syncCommands();
    }

    public void unregisterSingleCommand(String commandName) {
        unregister(commandName);
        syncCommands();
    }

    private void unregister(String name) {
        Command command = registered.remove(name);
        if (command == null) return;
        CommandMap map = getServer().getCommandMap();
        Map<String, Command> known = map.getKnownCommands();
        var labels = new ArrayList<>(command.getAliases());
        labels.add(name);
        for (String label : labels) {
            removeOwned(known, label, command);
            removeOwned(known, PREFIX + ":" + label, command);
        }
        command.unregister(map);
    }

    private static void removeOwned(Map<String, Command> known, String label, Command command) {
        if (known.get(label) == command) known.remove(label);
    }

    public void reloadChatInfo(CommandSender sender) {
        try {
            reloadConfig();
        } catch (IllegalStateException e) {
            getLogger().warning(e.getMessage());
            sender.sendMessage(language.message("command.reload-failed"));
            return;
        }
        for (String name : new ArrayList<>(registered.keySet())) {
            if (!name.equals(PREFIX)) unregister(name);
        }
        Command admin = registered.get(PREFIX);
        if (admin != null) {
            admin.setDescription(language.text("command.description"));
            admin.permissionMessage(configManager.getNoPermissionMessage());
        }
        registerCommandsFromConfig();
        syncCommands();
        sender.sendMessage(Utils.colorize(language.setting(config, "reload-message")));
    }

    private void syncCommands() {
        try {
            Bukkit.getServer().getClass().getMethod("syncCommands").invoke(Bukkit.getServer());
        } catch (Exception e) {
            Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageEditorGUI getEditorManager() {
        return editorManager;
    }
}
