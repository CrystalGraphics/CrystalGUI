package com.crystalgui.style.property.visual.text;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * The values of CSS {@code text-emphasis-style} and {@code text-emphasis-position}: a mark by each character, as
 * Japanese and Chinese set emphasis.
 *
 * <pre>{@code
 * text-emphasis-style: filled sesame;      text-emphasis-position: over right;
 * text-emphasis-style: "*";                text-emphasis-position: under;
 * }</pre>
 */
public final class TextEmphasis {

    private TextEmphasis() {
    }

    /** @param mark the character drawn; empty for none */
    public record Style(String mark, String css) {

        public static final Style NONE = new Style("", "none");

        @Nullable
        public static Style parse(String raw) {
            String text = raw.trim();
            String string = TextOverflow.string(text);
            if (string != null) {
                if (string.isEmpty()) return NONE;
                // The first character of the string is the mark
                String first = string.substring(0, Character.charCount(string.codePointAt(0)));
                return new Style(first, CssStrings.write(string));
            }
            String lower = text.toLowerCase(Locale.ROOT);
            if (lower.equals("none")) return NONE;
            String shape = null, fill = null;
            for (String word : lower.split("\\s+")) {
                switch (word) {
                    case "filled", "open" -> {
                        if (fill != null) return null;
                        fill = word;
                    }
                    case "dot", "circle", "double-circle", "triangle", "sesame" -> {
                        if (shape != null) return null;
                        shape = word;
                    }
                    default -> {
                        return null;
                    }
                }
            }
            boolean open = "open".equals(fill);
            String mark = switch (shape == null ? "circle" : shape) {
                case "dot" -> open ? "\u25e6" : "\u2022";
                case "double-circle" -> open ? "\u25ce" : "\u25c9";
                case "triangle" -> open ? "\u25b3" : "\u25b2";
                case "sesame" -> open ? "\ufe46" : "\ufe45";
                default -> open ? "\u25cb" : "\u25cf";
            };
            return new Style(mark, lower);
        }

        @Override
        public String toString() {
            return css;
        }
    }

    /** {@code auto | [over | under] && [right | left]?}; the side is for vertical text, which is not drawn. */
    public record Position(boolean under, String css) {

        public static final Position INITIAL = new Position(false, "auto");

        @Nullable
        public static Position parse(String raw) {
            String text = raw.trim().toLowerCase(Locale.ROOT);
            if (text.equals("auto")) return INITIAL;
            Boolean under = null;
            boolean side = false;
            for (String word : text.split("\\s+")) {
                if ((word.equals("over") || word.equals("under")) && under == null) under = word.equals("under");
                else if ((word.equals("right") || word.equals("left")) && !side) side = true;
                else return null;
            }
            return under == null ? null : new Position(under, text);
        }

        @Override
        public String toString() {
            return css;
        }
    }
}
