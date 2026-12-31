package dc.marcin0816.motdX.hook;

import dc.marcin0816.chatInfoCommand.Main;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * PlaceholderAPI expansion for the MOTD module.
 * Registered twice: as "chatinfo" (primary) and "motdx" (legacy alias).
 */
public class MotdExpansion extends PlaceholderExpansion {

    private final Main plugin;
    private final String identifier;

    public MotdExpansion(Main plugin, String identifier) {
        this.plugin = plugin;
        this.identifier = identifier;
    }

    @Override
    public @NotNull String getIdentifier() {
        return identifier;
    }

    @Override
    public @NotNull String getAuthor() {
        return "marcin0816";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        var m = plugin.getMotdManager();
        if (m == null) return null;
        return switch (params.toLowerCase()) {
            case "maintenance" -> String.valueOf(m.isMaintenanceActive());
            case "mode" -> m.getMode();
            case "frames" -> String.valueOf(m.getFrameCount());
            case "icons" -> String.valueOf(plugin.getIconManager() == null ? 0 : plugin.getIconManager().getIconCount());
            case "line1" -> legacyLine(frameLine(1));
            case "line2" -> legacyLine(frameLine(2));
            default -> null;
        };
    }

    private String frameLine(int which) {
        var frame = plugin.getMotdManager().peekCurrent();
        if (frame == null) return "";
        String text = which == 1 ? frame.line1() : frame.line2();
        return text.replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("{max}", String.valueOf(Bukkit.getMaxPlayers()));
    }

    // ChatInfo renders PlaceholderAPI values as legacy text, so convert
    // MiniMessage MOTD lines to &-codes to keep colors/formatting there.
    private String legacyLine(String text) {
        if (text == null || text.isEmpty()) return "";
        try {
            var component = MiniMessage.miniMessage().deserialize(text);
            return LegacyComponentSerializer.legacySection().serialize(component).replace('§', '&');
        } catch (RuntimeException e) {
            return text;
        }
    }
}
