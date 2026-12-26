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
 * <p>A case is mapped in full, as on the web, so what is drawn can be longer than the string: {@code ß} becomes
 * {@code SS} in capitals and the ligature {@code ﬁ} becomes {@code FI}. A position in one is not a position in the
 * other.</p>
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

    /**
     * {@code text} as it is drawn. What comes of a string's start is the start of what comes of the string, so the
     * length of {@code apply(text.substring(0, i))} is where {@code i} falls.
     */
    public String apply(String text) {
        if (equals(NONE) || text.isEmpty()) return text;
        String cased = switch (letters) {
            case AS_WRITTEN -> text;
            case UPPERCASE -> text.toUpperCase(Locale.ROOT);
            case LOWERCASE -> text.toLowerCase(Locale.ROOT);
            case CAPITALIZE -> capitalized(text);
        };
        if (!fullWidth && !fullSizeKana) return cased;
        char[] out = cased.toCharArray();
        for (int i = 0; i < out.length; i++) {
            char drawn = out[i];
            if (fullSizeKana) {
                int small = SMALL_KANA.indexOf(drawn);
                if (small >= 0) drawn = FULL_KANA.charAt(small);
            }
            // ASCII's signs have full-width twins a block apart; the space's is the ideographic one
            if (fullWidth) drawn = drawn == ' ' ? '\u3000' : drawn > ' ' && drawn < 127 ? (char) (drawn + 0xFEE0) : drawn;
            out[i] = drawn;
        }
        return new String(out);
    }

    private static String capitalized(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean wordStart = true;
        for (int i = 0, c; i < text.length(); i += Character.charCount(c)) {
            c = text.codePointAt(i);
            if (wordStart) appendTitle(out, c);
            else out.appendCodePoint(c);
            wordStart = Character.isWhitespace(c) || c == '-' || wordStart && !Character.isLetterOrDigit(c);
        }
        return out.toString();
    }

    /** A letter that capitals write as several, as {@code ﬂ}, is titled {@code Fl}. */
    private static void appendTitle(StringBuilder out, int c) {
        String upper = new String(Character.toChars(c)).toUpperCase(Locale.ROOT);
        if (upper.codePointCount(0, upper.length()) == 1) {
            out.appendCodePoint(Character.toTitleCase(c));
            return;
        }
        int first = Character.charCount(upper.codePointAt(0));
        out.append(upper, 0, first).append(upper.substring(first).toLowerCase(Locale.ROOT));
    }
}
