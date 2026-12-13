package dc.marcin0816.chatInfoCommand;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentIteratorType;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FormattingTest {
    private final PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();

    @Test
    void placeholderResultsAreTextNotNewMiniMessageTags() {
        String display = "<click:open_url:'https://example.org'>Name</click>";
        Component line = Utils.withPlaceholders("<gold>Hello %player_name%</gold>", token -> display);
        assertEquals("Hello " + display, plain.serialize(line));
        for (Component part : line.iterable(ComponentIteratorType.DEPTH_FIRST)) {
            assertNull(part.clickEvent());
        }
    }

    @Test
    void templateFormattingAndMultiplePlaceholdersStillWork() {
        Component line = Utils.withPlaceholders("<click:open_url:'https://example.org'>%player_name%</click> & %server_online%",
                token -> token.equals("%player_name%") ? "§bAlex" : "&a3");
        assertEquals("Alex & 3", plain.serialize(line));
        boolean hasLink = false;
        for (Component part : line.iterable(ComponentIteratorType.DEPTH_FIRST)) {
            if (ClickEvent.openUrl("https://example.org").equals(part.clickEvent())) hasLink = true;
        }
        assertTrue(hasLink);
        assertEquals("Welcome", plain.serialize(Utils.colorize("&6Welcome")));
    }

    @Test
    void mixedLegacyAndMiniMessageDoesNotInterruptRendering() {
        assertTrue(plain.serialize(Utils.colorize("§8<gold>Welcome")).contains("Welcome"));
    }

    @Test
    void failedExpansionDoesNotBreakOtherPlaceholders() {
        Component line = Utils.withPlaceholders("%first_value% %second_value%", token -> {
            if (token.equals("%first_value%")) throw new IllegalStateException("Unavailable");
            return "OK";
        });
        assertEquals("%first_value% OK", plain.serialize(line));
    }
}
