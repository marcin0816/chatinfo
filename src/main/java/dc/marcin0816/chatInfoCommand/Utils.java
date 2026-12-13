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
                return MINI_MESSAGE.deserialize(text);
            } catch (ParsingException | IllegalArgumentException ignored) {
                // A mixed legacy/MiniMessage line should not break the rest of the command.
                return Component.text(text);
            }
        }
        return LEGACY.deserialize(text.replace('§', '&'));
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
