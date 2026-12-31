package dc.marcin0816.chatInfoCommand;

import dc.marcin0816.chatInfoCommand.commands.ChatInfoCommand;
import dc.marcin0816.motdX.command.MotdCommand;
import dc.marcin0816.motdX.gui.MotdEditorGUI;
import dc.marcin0816.motdX.hook.MotdExpansion;
import dc.marcin0816.motdX.listener.MotdListener;
import dc.marcin0816.motdX.listener.PremiumCheckListener;
import dc.marcin0816.motdX.manager.ActionBarManager;
import dc.marcin0816.motdX.manager.IconManager;
import dc.marcin0816.motdX.manager.MotdManager;
import dc.marcin0816.motdX.util.PremiumDataStore;
import dc.marcin0816.motdX.util.UpdateChecker;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class Main extends JavaPlugin {

    private static final String PREFIX = "chatinfo";
    private final Map<String, Command> registered = new HashMap<>();
    private final CommandLimits limits = new CommandLimits(System::nanoTime);
    private FileConfiguration config;
    private Language language = Language.EN;
    private ConfigManager configManager;
    private MessageEditorGUI editorManager;
    private MotdManager motdManager;
    private ActionBarManager actionBarManager;
    private IconManager iconManager;
    private MotdEditorGUI motdEditor;
    private boolean motdPapiEnabled;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();
        configManager = new ConfigManager(this);
        editorManager = new MessageEditorGUI(this);

        register(new ChatInfoCommand(this));
        registerCommandsFromConfig();
        getServer().getScheduler().runTaskTimer(this, limits::prune, 1200L, 1200L);
        initMotdModule();

        getLogger().info(language.text("log.enabled"));
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().info(language.text("log.papi"));
        }
    }

    @Override
    public void onDisable() {
        if (actionBarManager != null) actionBarManager.stop();
        if (motdEditor != null) motdEditor.closeAll();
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

    public boolean isRequestDenied(CommandSender sender) {
        return sender instanceof Player player
                && !limits.allow(player.getUniqueId(), getConfig().getInt("max-commands-per-second", 10));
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

    public void refreshPermission() {
        // Permissions are enforced inside the commands, so only the command tree needs resyncing.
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
        reloadMotdModule();
        for (String name : new ArrayList<>(registered.keySet())) {
            if (!name.equals(PREFIX) && !name.equals("motdx")) unregister(name);
        }
        Command admin = registered.get(PREFIX);
        if (admin != null) {
            admin.setDescription(language.text("command.description"));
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

    // ----- MOTD module (formerly the standalone MotdX plugin, merged in 2.0) -----

    /** MOTD settings live in the same config.yml as ChatInfo commands. */
    public FileConfiguration getMotdConfig() {
        return getConfig();
    }

    public void reloadMotdConfig() {
        reloadConfig();
    }

    public boolean hasPapi() {
        return Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    public void reloadMotdModule() {
        if (motdManager != null) motdManager.reload();
        if (actionBarManager != null) actionBarManager.reload();
        if (iconManager != null) iconManager.reload();
    }

    public MotdManager getMotdManager() {
        return motdManager;
    }

    public IconManager getIconManager() {
        return iconManager;
    }

    public ActionBarManager getActionBarManager() {
        return actionBarManager;
    }

    public MotdEditorGUI getMotdEditor() {
        return motdEditor;
    }

    private void initMotdModule() {
        try {
            migrateLegacyMotdConfig();
            copyLegacyMotdData();

            motdManager = new MotdManager(this);
            motdManager.reload();

            actionBarManager = new ActionBarManager(this);
            actionBarManager.reload();

            iconManager = new IconManager(this);
            iconManager.reload();
            motdEditor = new MotdEditorGUI(this);

            getServer().getPluginManager().registerEvents(new MotdListener(this), this);

            if (getMotdConfig().getBoolean("premium-check.enabled", false)) {
                var authMe = getServer().getPluginManager().getPlugin("AuthMe");
                if (authMe == null) {
                    getLogger().warning("Premium check disabled — AuthMe not found!");
                } else {
                    var authMeCfg = YamlConfiguration.loadConfiguration(new File(authMe.getDataFolder(), "config.yml"));
                    if (!authMeCfg.getBoolean("settings.enablePremium", false)) {
                        getLogger().info("Premium check disabled — set settings.enablePremium: true in AuthMe config.");
                    } else {
                        getServer().getPluginManager().registerEvents(new PremiumCheckListener(this, new PremiumDataStore(this)), this);
                        getLogger().info("Premium check enabled (AuthMe hooked).");
                    }
                }
            }

            // Paper plugins do not use YAML command declarations or JavaPlugin#getCommand.
            register(new MotdBridgeCommand(this));

            if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
                motdPapiEnabled = true;
                new MotdExpansion(this, "chatinfo").register();
                new MotdExpansion(this, "motdx").register();
                getLogger().info("PlaceholderAPI hooked for MOTD!");
            }

            if (getMotdConfig().getBoolean("update-checker.enabled", true)) {
                new UpdateChecker(this).check();
            }

            getLogger().info("MOTD module enabled! Frames: " + motdManager.getFrameCount()
                    + ", Mode: " + motdManager.getMode() + ", Icons: " + iconManager.getIconCount());
        } catch (RuntimeException e) {
            getLogger().log(Level.SEVERE, "MOTD module disabled: " + e.getMessage(), e);
        }
    }

    private void migrateLegacyMotdConfig() {
        try {
            var cfg = getConfig();
            if (cfg.contains("motds")) return;
            File parent = getDataFolder().getParentFile();
            if (parent == null) return;
            File legacy = new File(parent, "MotdX/config.yml");
            if (!legacy.isFile()) return;
            YamlConfiguration old = YamlConfiguration.loadConfiguration(legacy);
            for (String key : java.util.List.of("animation", "motds", "icons", "actionbar", "schedules", "conditions", "premium-check", "update-checker")) {
                if (old.contains(key)) cfg.set(key, old.get(key));
            }
            cfg.set("update-checker.github-owner", "marcin0816");
            cfg.set("update-checker.github-repo", "chatinfo");
            saveConfig();
            getLogger().info("Migrated legacy MotdX settings into ChatInfo config.yml.");
        } catch (RuntimeException e) {
            getLogger().warning("Could not migrate legacy MotdX config: " + e.getMessage());
        }
    }

    private void copyLegacyMotdData() {
        File parent = getDataFolder().getParentFile();
        if (parent == null) return;
        File legacyDir = new File(parent, "MotdX");
        try {
            File premium = new File(legacyDir, "premium-used.txt");
            File targetPremium = new File(getDataFolder(), "premium-used.txt");
            if (premium.isFile() && !targetPremium.exists()) {
                Files.copy(premium.toPath(), targetPremium.toPath());
            }
            File legacyIcons = new File(legacyDir, "icons");
            File icons = new File(getDataFolder(), "icons");
            if (legacyIcons.isDirectory() && !icons.exists()) {
                Files.createDirectories(icons.toPath());
                try (var stream = Files.list(legacyIcons.toPath())) {
                    for (Path p : (Iterable<Path>) stream::iterator) {
                        if (Files.isRegularFile(p)) Files.copy(p, icons.toPath().resolve(p.getFileName()));
                    }
                }
            }
        } catch (IOException e) {
            getLogger().warning("Could not migrate legacy MotdX data: " + e.getMessage());
        }
    }
}
