package com.crystalgui.style.variable;

import java.util.Locale;
import java.util.regex.Pattern;

import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgui.style.CssLength;

/**
 * Whether a value's text is of a CSS syntax definition, as {@code @function}'s parameter and return types and
 * {@code @property}'s {@code syntax} write it.
 *
 * <pre>{@code
 * TypedValue.matches("<length>", "12px");                         // true
 * TypedValue.matches("<length> | <percentage>", "50%");           // true
 * TypedValue.matches("auto | <number>+", "1 2 3");                // true
 * TypedValue.matches("*", "anything at all");                     // true
 * }</pre>
 *
 * <ul>
 *   <li>Data types: {@code <length>}, {@code <number>}, {@code <integer>}, {@code <percentage>},
 *       {@code <length-percentage>}, {@code <color>}, {@code <angle>}, {@code <time>}, {@code <string>},
 *       {@code <custom-ident>}, {@code <url>}, {@code <image>}, {@code <transform-function>}. Any other word is a
 *       keyword that must be the text.</li>
 *   <li>{@code |} chooses, a trailing {@code +} takes a space-separated list and {@code #} a comma-separated one.</li>
 *   <li>A data type it does not know is not refused: it matches, as a registered property's syntax is not checked.</li>
 * </ul>
 */
public final class TypedValue {

    private static final String NUMBER = "[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?";
    private static final Pattern NUMBER_ONLY = Pattern.compile(NUMBER);
    private static final Pattern INTEGER = Pattern.compile("[+-]?\\d+");
    private static final Pattern PERCENTAGE = Pattern.compile(NUMBER + "%");
    private static final Pattern ANGLE = Pattern.compile(NUMBER + "(deg|rad|grad|turn)");
    private static final Pattern TIME = Pattern.compile(NUMBER + "(s|ms)");
    private static final Pattern IDENT = Pattern.compile("-?[A-Za-z_][\\w-]*");

    private TypedValue() {
    }

    /** Whether {@code text} is a value of {@code syntax}; {@code *} and an empty syntax take anything. */
    public static boolean matches(String syntax, String text) {
        String s = syntax.trim();
        if (s.isEmpty() || s.equals("*")) return true;
        for (String alternative : s.split("\\|")) {
            if (alternativeMatches(alternative.trim(), text.trim())) return true;
        }
        return false;
    }

    private static boolean alternativeMatches(String alternative, String text) {
        if (alternative.endsWith("+") || alternative.endsWith("#")) {
            boolean commas = alternative.endsWith("#");
            String one = alternative.substring(0, alternative.length() - 1).trim();
            String[] items = commas ? text.split("\\s*,\\s*") : text.split("\\s+");
            if (text.isEmpty()) return false;
            for (String item : items) {
                if (!single(one, item)) return false;
            }
            return true;
        }
        return single(alternative, text);
    }

    private static boolean single(String type, String t) {
        if (t.isEmpty()) return false;
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "<number>" -> NUMBER_ONLY.matcher(t).matches();
            case "<integer>" -> INTEGER.matcher(t).matches();
            case "<percentage>" -> PERCENTAGE.matcher(t).matches();
            case "<length>" -> t.equals("0") || isLength(t);
            case "<length-percentage>" -> t.equals("0") || isLength(t) || PERCENTAGE.matcher(t).matches();
            case "<color>" -> CgCssColors.parse(t) != null;
            case "<angle>" -> ANGLE.matcher(t).matches() || t.equals("0");
            case "<time>" -> TIME.matcher(t).matches();
            case "<string>" -> t.length() >= 2 && (t.startsWith("\"") && t.endsWith("\"") || t.startsWith("'") && t.endsWith("'"));
            case "<custom-ident>" -> IDENT.matcher(t).matches();
            case "<url>" -> t.regionMatches(true, 0, "url(", 0, 4) && t.endsWith(")");
            case "<image>" -> t.regionMatches(true, 0, "url(", 0, 4) || t.contains("gradient(") || t.contains("image(")
                    || t.regionMatches(true, 0, "material(", 0, 9) || CgCssColors.parse(t) != null;
            case "<transform-function>" -> t.matches("[a-zA-Z0-9]+\\(.*\\)");
            default -> type.startsWith("<") && type.endsWith(">") || type.equalsIgnoreCase(t);
        };
    }

    private static boolean isLength(String t) {
        CssLength length = CssLength.parse(t);
        return length != null && length.unit() != CssLength.Unit.PERCENT;
    }
}
