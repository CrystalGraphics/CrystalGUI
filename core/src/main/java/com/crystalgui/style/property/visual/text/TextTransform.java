package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code text-transform}: how a text's letters are drawn, its string unchanged. Each character stays one
 * character, so a position in what is drawn is the same position in the string: {@code ß} keeps its case.
 */
public enum TextTransform {
    NONE, UPPERCASE, LOWERCASE, CAPITALIZE,
    /** Letters, digits and signs in the wide forms that line up with Chinese and Japanese. */
    FULL_WIDTH,
    /** Small kana drawn at full size, so they stay readable in ruby-sized text. */
    FULL_SIZE_KANA;

    private static final String SMALL_KANA = "ぁぃぅぇぉっゃゅょゎァィゥェォッャュョヮヵヶ";
    private static final String FULL_KANA = "あいうえおつやゆよわアイウエオツヤユヨワカケ";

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
                // ASCII's signs have full-width twins a block apart; the space's is the ideographic one
                case FULL_WIDTH -> c == ' ' ? '\u3000' : c > ' ' && c < 127 ? (char) (c + 0xFEE0) : c;
                case FULL_SIZE_KANA -> {
                    int small = SMALL_KANA.indexOf(c);
                    yield small < 0 ? c : FULL_KANA.charAt(small);
                }
                case NONE -> c;
            };
            wordStart = Character.isWhitespace(c) || c == '-' || wordStart && !Character.isLetterOrDigit(c);
        }
        return new String(out);
    }
}
