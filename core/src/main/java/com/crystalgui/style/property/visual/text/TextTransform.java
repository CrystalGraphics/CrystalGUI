package com.crystalgui.style.property.visual.text;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.StringJoiner;

/**
 * CSS {@code text-transform}: how a text's letters are drawn, its string unchanged.
 *
 * <pre>{@code
 * label.getStyle().getGeneralGroup().textTransform(TextTransform.UPPERCASE);
 * text-transform: uppercase full-width;        // a case, then either or both of the wide forms
 * }</pre>
 *
 * <p>Each character stays one character, so a position in what is drawn is the same position in the string:
 * {@code ß} keeps its case.</p>
 *
 * @param letters      the case letters are drawn in
 * @param fullWidth    letters, digits and signs in the wide forms that line up with Chinese and Japanese
 * @param fullSizeKana small kana drawn at full size, so they stay readable in small text
 */
public record TextTransform(Letters letters, boolean fullWidth, boolean fullSizeKana) {

    public enum Letters { AS_WRITTEN, UPPERCASE, LOWERCASE, CAPITALIZE }

    public static final TextTransform NONE = new TextTransform(Letters.AS_WRITTEN, false, false);
    public static final TextTransform UPPERCASE = new TextTransform(Letters.UPPERCASE, false, false);
    public static final TextTransform LOWERCASE = new TextTransform(Letters.LOWERCASE, false, false);
    public static final TextTransform CAPITALIZE = new TextTransform(Letters.CAPITALIZE, false, false);
    public static final TextTransform FULL_WIDTH = new TextTransform(Letters.AS_WRITTEN, true, false);
    public static final TextTransform FULL_SIZE_KANA = new TextTransform(Letters.AS_WRITTEN, false, true);

    private static final String SMALL_KANA = "ぁぃぅぇぉっゃゅょゎァィゥェォッャュョヮヵヶ";
    private static final String FULL_KANA = "あいうえおつやゆよわアイウエオツヤユヨワカケ";

    /** {@code none}, or a case and the wide forms in any order, each once. Null otherwise. */
    @Nullable
    public static TextTransform parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("none")) return NONE;
        Letters letters = Letters.AS_WRITTEN;
        boolean wide = false, kana = false;
        for (String word : text.split("\\s+")) {
            switch (word) {
                case "uppercase", "lowercase", "capitalize" -> {
                    if (letters != Letters.AS_WRITTEN) return null;
                    letters = Letters.valueOf(word.toUpperCase(Locale.ROOT));
                }
                case "full-width" -> {
                    if (wide) return null;
                    wide = true;
                }
                case "full-size-kana" -> {
                    if (kana) return null;
                    kana = true;
                }
                default -> {
                    return null;
                }
            }
        }
        return new TextTransform(letters, wide, kana);
    }

    public String css() {
        if (equals(NONE)) return "none";
        StringJoiner out = new StringJoiner(" ");
        if (letters != Letters.AS_WRITTEN) out.add(letters.name().toLowerCase(Locale.ROOT));
        if (fullWidth) out.add("full-width");
        if (fullSizeKana) out.add("full-size-kana");
        return out.toString();
    }

    /** {@code text} as it is drawn, of the same length. */
    public String apply(String text) {
        if (equals(NONE) || text.isEmpty()) return text;
        char[] out = text.toCharArray();
        boolean wordStart = true;
        for (int i = 0; i < out.length; i++) {
            char c = out[i];
            char drawn = switch (letters) {
                case AS_WRITTEN -> c;
                case UPPERCASE -> Character.toUpperCase(c);
                case LOWERCASE -> Character.toLowerCase(c);
                case CAPITALIZE -> wordStart ? Character.toTitleCase(c) : c;
            };
            if (fullSizeKana) {
                int small = SMALL_KANA.indexOf(drawn);
                if (small >= 0) drawn = FULL_KANA.charAt(small);
            }
            // ASCII's signs have full-width twins a block apart; the space's is the ideographic one
            if (fullWidth) drawn = drawn == ' ' ? '\u3000' : drawn > ' ' && drawn < 127 ? (char) (drawn + 0xFEE0) : drawn;
            out[i] = drawn;
            wordStart = Character.isWhitespace(c) || c == '-' || wordStart && !Character.isLetterOrDigit(c);
        }
        return new String(out);
    }
}
