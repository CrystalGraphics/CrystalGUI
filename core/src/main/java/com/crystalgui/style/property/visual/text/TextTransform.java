package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code text-transform}: how a text's letters are drawn, its string unchanged. Each character stays one
 * character, so a position in what is drawn is the same position in the string: {@code ß} keeps its case.
 */
public enum TextTransform {
    NONE, UPPERCASE, LOWERCASE, CAPITALIZE;

    /** {@code text} as it is drawn, of the same length. */
    public String apply(String text) {
        if (this == NONE || text.isEmpty()) return text;
        char[] out = text.toCharArray();
        boolean wordStart = true;
        for (int i = 0; i < out.length; i++) {
            char c = out[i];
            out[i] = switch (this) {
                case UPPERCASE -> Character.toUpperCase(c);
                case LOWERCASE -> Character.toLowerCase(c);
                case CAPITALIZE -> wordStart ? Character.toTitleCase(c) : c;
                case NONE -> c;
            };
            wordStart = Character.isWhitespace(c) || c == '-' || wordStart && !Character.isLetterOrDigit(c);
        }
        return new String(out);
    }
}
