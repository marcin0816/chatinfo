package dc.marcin0816.chatInfoCommand;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public class Utils {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    // Detects MiniMessage tags like <red>, <gold>, <gradient:...>, <click:...>, <#FF5500>
    private static final Pattern MINI_MESSAGE_PATTERN = Pattern.compile("<[a-zA-Z#/!][^>]*>");
    private static final Pattern PLACEHOLDER = Pattern.compile("%[\\w.-]+_[^%\\r\\n]*%");

    public static Component colorize(String text) {
        if (text == null) return Component.empty();
        if (MINI_MESSAGE_PATTERN.matcher(text).find()) {
            try {
                return MINI_MESSAGE.deserialize(convertLegacyOutsideTags(text));
            } catch (ParsingException | IllegalArgumentException ignored) {
                // A malformed line must never break the rest of the output.
                return LEGACY.deserialize(text.replace('§', '&'));
            }
        }
        return LEGACY.deserialize(text.replace('§', '&'));
    }

    /**
     * Paper's AsyncChatEvent message() is already a styled Adventure Component:
     * legacy "&4" has become dark_red style and is no longer part of plain text.
     * Serialize style back to legacy codes so colors survive config round-trips,
     * while literal MiniMessage tags typed by the user stay intact.
     */
    public static String inputText(Component message) {
        if (message == null) return "";
        return LegacyComponentSerializer.legacyAmpersand().serialize(message);
    }

    private static String convertLegacyOutsideTags(String text) {
        StringBuilder out = new StringBuilder(text.length() + 32);
        boolean inTag = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '<') inTag = true;
            else if (c == '>') inTag = false;

            if (!inTag && (c == '&' || c == '§') && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                String hex = legacyHex(code);
                if (hex != null) {
                    out.append('<').append(hex).append('>');
                    i++;
                    continue;
                }
                String tag = switch (code) {
                    case 'k' -> "obfuscated";
                    case 'l' -> "bold";
                    case 'm' -> "strikethrough";
                    case 'n' -> "underlined";
                    case 'o' -> "italic";
                    case 'r' -> "reset";
                    default -> null;
                };
                if (tag != null) {
                    out.append('<').append(tag).append('>');
                    i++;
                    continue;
                }
                if (code == '&' || code == '§') {
                    out.append('&');
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    private static String legacyHex(char c) {
        return switch (Character.toLowerCase(c)) {
            case '0' -> "#000000";
            case '1' -> "#0000AA";
            case '2' -> "#00AA00";
            case '3' -> "#00AAAA";
            case '4' -> "#AA0000";
            case '5' -> "#AA00AA";
            case '6' -> "#FFAA00";
            case '7' -> "#AAAAAA";
            case '8' -> "#555555";
            case '9' -> "#5555FF";
            case 'a' -> "#55FF55";
            case 'b' -> "#55FFFF";
            case 'c' -> "#FF5555";
            case 'd' -> "#FF55FF";
            case 'e' -> "#FFFF55";
            case 'f' -> "#FFFFFF";
            default -> null;
        };
    }

    static Component withPlaceholders(String template, UnaryOperator<String> resolve) {
        if (!template.contains("%")) return colorize(template);
        // Only the administrator's template can define interactive MiniMessage tags.
        return colorize(template).replaceText(builder -> builder.match(PLACEHOLDER)
                .replacement((match, unused) -> {
                    String token = match.group();
                    String value;
                    try {
                        value = resolve.apply(token);
                    } catch (RuntimeException failedExpansion) {
                        return Component.text(token);
                    }
                    return value == null ? Component.text(token) : LEGACY.deserialize(value.replace('§', '&'));
                }));
    }
}
