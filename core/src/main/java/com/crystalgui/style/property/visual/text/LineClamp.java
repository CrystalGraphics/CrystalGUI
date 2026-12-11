package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * CSS {@code line-clamp: none | <integer> [ellipsis | no-ellipsis | <string>]?}.
 *
 * <pre>{@code
 * line-clamp: 3;                   three lines, ending in an ellipsis
 * line-clamp: 3 "… more";          ending in your words
 * line-clamp: 3 no-ellipsis;       simply cut
 * }</pre>
 *
 * @param lines  0 for {@code none}
 * @param marker what ends the last line; null for the ellipsis, empty for nothing
 */
public record LineClamp(int lines, @Nullable String marker) {

    public static final LineClamp NONE = new LineClamp(0, null);

    @Nullable
    public static LineClamp parse(String raw) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(raw.trim());
        if (words.size() == 1 && words.get(0).equalsIgnoreCase("none")) return NONE;
        if (words.isEmpty() || words.size() > 2) return null;
        int number = words.get(0).matches("[0-9]{1,6}") ? 0 : 1;
        if (number >= words.size() || !words.get(number).matches("[0-9]{1,6}")) return null;
        int lines = Integer.parseInt(words.get(number));
        if (lines <= 0) return null;
        if (words.size() == 1) return new LineClamp(lines, null);
        String second = words.get(1 - number);
        return switch (second.toLowerCase(Locale.ROOT)) {
            case "auto", "ellipsis" -> new LineClamp(lines, null);
            case "no-ellipsis" -> new LineClamp(lines, "");
            default -> {
                String text = TextOverflow.string(second);
                yield text == null ? null : new LineClamp(lines, text);
            }
        };
    }

    @Override
    public String toString() {
        if (lines == 0) return "none";
        if (marker == null) return String.valueOf(lines);
        return lines + " " + (marker.isEmpty() ? "no-ellipsis" : CssStrings.write(marker));
    }
}
