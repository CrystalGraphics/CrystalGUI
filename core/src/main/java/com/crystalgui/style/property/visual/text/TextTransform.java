package com.crystalgui.style.property.visual.text;

import javax.annotation.Nullable;
import java.text.Normalizer;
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
 * <p>The text's language changes a case where the web does: Turkish and Azeri keep the dot of an {@code i},
 * Lithuanian keeps it under an accent, and Greek capitals are written without their accents.</p>
 *
 * <pre>{@code
 * TextTransform.UPPERCASE.apply("istanbul", "tr");     // İSTANBUL
 * TextTransform.UPPERCASE.apply("θεϊκό", "el");        // ΘΕΪΚΟ
 * }</pre>
 *
 * <p>{@code math-auto} is taken and changes nothing: there is no maths layout.</p>
 *
 * @param letters      the case letters are drawn in
 * @param fullWidth    letters, digits and signs in the wide forms that line up with Chinese and Japanese
 * @param fullSizeKana small kana drawn at full size, so they stay readable in small text
 */
public record TextTransform(Letters letters, boolean fullWidth, boolean fullSizeKana) {

    public enum Letters { AS_WRITTEN, UPPERCASE, LOWERCASE, CAPITALIZE, MATH_AUTO }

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
        if (text.equals("math-auto")) return new TextTransform(Letters.MATH_AUTO, false, false);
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
        if (letters != Letters.AS_WRITTEN) out.add(letters.name().toLowerCase(Locale.ROOT).replace('_', '-'));
        if (fullWidth) out.add("full-width");
        if (fullSizeKana) out.add("full-size-kana");
        return out.toString();
    }

    /**
     * {@code text} as it is drawn. What comes of a string's start is the start of what comes of the string, so the
     * length of {@code apply(text.substring(0, i))} is where {@code i} falls.
     */
    public String apply(String text) {
        return apply(text, "");
    }

    /** {@link #apply(String)} for text in {@code language}, a BCP 47 tag; empty for none stated. */
    public String apply(String text, String language) {
        if (equals(NONE) || text.isEmpty()) return text;
        Locale locale = casing(language);
        String cased = switch (letters) {
            case AS_WRITTEN, MATH_AUTO -> text;
            case UPPERCASE -> isGreek(language) ? greekCapitals(text) : text.toUpperCase(locale);
            case LOWERCASE -> text.toLowerCase(locale);
            case CAPITALIZE -> capitalized(text, locale);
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

    /** The locale whose case rules are not everyone's, and root for every other language. */
    private static Locale casing(String language) {
        if (language.isEmpty()) return Locale.ROOT;
        Locale locale = Locale.forLanguageTag(language);
        return switch (locale.getLanguage()) {
            case "tr", "az", "lt" -> locale;
            default -> Locale.ROOT;
        };
    }

    private static boolean isGreek(String language) {
        return !language.isEmpty() && Locale.forLanguageTag(language).getLanguage().equals("el");
    }

    /**
     * Greek in capitals, as ICU and so Chrome write it: accents and breathings go, a diaeresis stays, an accent that
     * kept two vowels apart becomes one, and the word {@code ή} keeps its accent to stay "or".
     */
    private static String greekCapitals(String text) {
        StringBuilder out = new StringBuilder(text.length());
        boolean accented = false;
        for (int i = 0, c; i < text.length(); i += Character.charCount(c)) {
            c = text.codePointAt(i);
            if (isAccent(c) && out.length() > 0 && isGreekLetter(out.charAt(out.length() - 1))) {
                accented = true;
                continue;
            }
            if (!isGreekLetter(c)) {
                out.append(new String(Character.toChars(c)).toUpperCase(Locale.ROOT));
                accented = false;
                continue;
            }
            if ((c == '\u03ae' || c == '\u1f75') && alone(text, i)) {
                out.append('\u0389');
                accented = false;
                continue;
            }
            String parts = Normalizer.normalize(String.valueOf((char) c), Normalizer.Form.NFD);
            StringBuilder kept = new StringBuilder(parts.length());
            boolean marked = false, diaeresis = false;
            for (int k = 0; k < parts.length(); k++) {
                char part = parts.charAt(k);
                if (isAccent(part)) marked = true;
                else {
                    diaeresis |= part == '\u0308';
                    kept.append(part);
                }
            }
            char base = Character.toLowerCase(kept.charAt(0));
            if (accented && !marked && !diaeresis && (base == '\u03b9' || base == '\u03c5')) kept.insert(1, '\u0308');
            out.append(Normalizer.normalize(kept, Normalizer.Form.NFC).toUpperCase(Locale.ROOT));
            accented = marked;
        }
        return out.toString();
    }

    /** Tonos, grave, perispomeni and the breathings. */
    private static boolean isAccent(int c) {
        return c == 0x0300 || c == 0x0301 || c == 0x0342 || c == 0x0313 || c == 0x0314;
    }

    private static boolean isGreekLetter(int c) {
        return (c >= 0x0370 && c <= 0x03FF || c >= 0x1F00 && c <= 0x1FFF) && Character.isLetter(c);
    }

    private static boolean alone(String text, int at) {
        return (at == 0 || !Character.isLetter(text.charAt(at - 1)))
                && (at + 1 >= text.length() || !Character.isLetter(text.charAt(at + 1)));
    }

    private static String capitalized(String text, Locale locale) {
        StringBuilder out = new StringBuilder(text.length());
        boolean wordStart = true;
        for (int i = 0, c; i < text.length(); i += Character.charCount(c)) {
            c = text.codePointAt(i);
            if (wordStart) appendTitle(out, c, locale);
            else out.appendCodePoint(c);
            wordStart = Character.isWhitespace(c) || c == '-' || wordStart && !Character.isLetterOrDigit(c);
        }
        return out.toString();
    }

    /** A letter that capitals write as several, as {@code ﬂ}, is titled {@code Fl}. */
    private static void appendTitle(StringBuilder out, int c, Locale locale) {
        String upper = new String(Character.toChars(c)).toUpperCase(locale);
        if (upper.codePointCount(0, upper.length()) == 1) {
            // Turkish i and its capital are no pair to title case
            out.appendCodePoint(c == 'i' ? upper.codePointAt(0) : Character.toTitleCase(c));
            return;
        }
        int first = Character.charCount(upper.codePointAt(0));
        out.append(upper, 0, first).append(upper.substring(first).toLowerCase(locale));
    }
}
