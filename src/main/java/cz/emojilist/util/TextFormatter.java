package cz.emojilist.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;

import java.lang.reflect.Method;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextFormatter {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final Pattern AMPERSAND_HEX_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern NEXO_TOKEN_PATTERN = Pattern.compile("\\{nexo:([a-zA-Z0-9_:-]+)}");

    private static final LegacyComponentSerializer LEGACY_HEX = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private TextFormatter() {
    }

    public static Component parse(String rawLine, boolean nexoAvailable) {
        if (rawLine == null || rawLine.isEmpty()) {
            return Component.empty();
        }

        String line = resolveNexoTokens(rawLine, nexoAvailable);
        line = normalizeHex(line);

        // Pokud řádek obsahuje MiniMessage tagy, převedeme legacy & části na MiniMessage tagy,
        // aby šlo kombinovat obojí bez rozbití <click:...> a <gradient:...>.
        if (containsMiniMessageTags(line)) {
            Component legacyNormalized = LEGACY_HEX.deserialize(line);
            String miniReady = MINI_MESSAGE.serialize(legacyNormalized)
                    .replace("\\<", "<")
                    .replace("\\>", ">");
            // Bezpečnější cesta: převedeme jen &barvy na hex/minimessage přes jednoduchý před-krok
            line = convertLegacyColorsToMiniMessage(line);
            return MINI_MESSAGE.deserialize(line);
        }

        return LEGACY_HEX.deserialize(line);
    }

    private static String resolveNexoTokens(String input, boolean nexoAvailable) {
        if (!nexoAvailable || !input.contains("{nexo:")) {
            return input;
        }

        Matcher matcher = NEXO_TOKEN_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String glyphId = matcher.group(1);
            String glyphChar = lookupNexoGlyph(glyphId);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(glyphChar != null ? glyphChar : matcher.group(0)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String lookupNexoGlyph(String glyphId) {
        if (Bukkit.getPluginManager().getPlugin("Nexo") == null) {
            return null;
        }
        try {
            Class<?> glyphsClass = Class.forName("com.nexomc.nexo.api.NexoGlyphs");
            Method getGlyphMethod = glyphsClass.getMethod("glyph", String.class);
            Object glyphObj = getGlyphMethod.invoke(null, glyphId);
            if (glyphObj == null) {
                return null;
            }
            if (glyphObj instanceof String s) {
                return s;
            }
            Method charMethod = glyphObj.getClass().getMethod("getChar");
            Object result = charMethod.invoke(glyphObj);
            return result != null ? result.toString() : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static String normalizeHex(String input) {
        Matcher matcher = AMPERSAND_HEX_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            matcher.appendReplacement(sb, "<#" + hex + ">");
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static boolean containsMiniMessageTags(String line) {
        return line.contains("<") && line.contains(">");
    }

    private static String convertLegacyColorsToMiniMessage(String text) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '&' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                String tag = switch (code) {
                    case '0' -> "<black>";
                    case '1' -> "<dark_blue>";
                    case '2' -> "<dark_green>";
                    case '3' -> "<dark_aqua>";
                    case '4' -> "<dark_red>";
                    case '5' -> "<dark_purple>";
                    case '6' -> "<gold>";
                    case '7' -> "<gray>";
                    case '8' -> "<dark_gray>";
                    case '9' -> "<blue>";
                    case 'a' -> "<green>";
                    case 'b' -> "<aqua>";
                    case 'c' -> "<red>";
                    case 'd' -> "<light_purple>";
                    case 'e' -> "<yellow>";
                    case 'f' -> "<white>";
                    case 'k' -> "<obfuscated>";
                    case 'l' -> "<bold>";
                    case 'm' -> "<strikethrough>";
                    case 'n' -> "<underlined>";
                    case 'o' -> "<italic>";
                    case 'r' -> "<reset>";
                    default -> null;
                };
                if (tag != null) {
                    out.append(tag);
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }
}
