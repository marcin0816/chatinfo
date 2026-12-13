package dc.marcin0816.chatInfoCommand;

import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

public enum Language {
    EN("en"), PL("pl"), PT_BR("pt-BR");

    private final YamlConfiguration strings;

    Language(String code) {
        strings = load("/lang/" + code + ".yml");
    }

    static {
        // The bundled config is the source of the original English messages on older servers.
        EN.strings.setDefaults(load("/config.yml"));
        PL.strings.setDefaults(EN.strings);
        PT_BR.strings.setDefaults(EN.strings);
    }

    private static YamlConfiguration load(String resource) {
        var stream = Language.class.getResourceAsStream(resource);
        if (stream == null) throw new IllegalStateException("Missing ChatInfo resource: " + resource);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var yaml = new YamlConfiguration();
            yaml.load(reader);
            return yaml;
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("Cannot read " + resource, e);
        }
    }

    static Language select(String code, Logger logger) {
        return switch (code.strip().replace('_', '-').toLowerCase(Locale.ROOT)) {
            case "pl", "pl-pl" -> PL;
            case "pt", "pt-br" -> PT_BR;
            case "en", "en-us", "en-gb" -> EN;
            default -> {
                logger.warning("Unsupported language: " + code + ". Using en. Options: en, pl, pt-BR.");
                yield EN;
            }
        };
    }

    public String text(String key, Object... args) {
        String template = strings.getString(key);
        if (template == null) throw new IllegalArgumentException("Missing ChatInfo translation: " + key);
        return args.length == 0 ? template : String.format(Locale.ROOT, template, args);
    }

    public Component message(String key, Object... args) {
        return Utils.colorize(text(key, args));
    }

    String setting(ConfigurationSection config, String path) {
        String custom = config.getString(path);
        return custom == null || custom.equals(EN.strings.getString(path)) ? text(path) : custom;
    }

    String description(ConfigurationSection config, String path) {
        String value = config.getString(path);
        if (value == null || value.equals(EN.text("command.default-description"))) {
            return text("command.default-description");
        }
        return setting(config, path);
    }

    List<String> commandLines(ConfigurationSection config, String path) {
        List<String> lines = config.getStringList(path);
        // Never mix translations into a customized command or write them back on reload.
        if (this != EN && !lines.isEmpty() && lines.equals(EN.strings.getStringList(path))) {
            return strings.getStringList(path);
        }
        return lines;
    }
}
