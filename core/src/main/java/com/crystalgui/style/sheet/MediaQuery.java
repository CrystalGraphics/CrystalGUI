package com.crystalgui.style.sheet;

import java.util.Set;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssParsingUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An {@code @media} condition, answered against a document's size.
 *
 * <pre>{@code
 * @media (max-width: 400px) { .panel { flex-direction: column; } }
 * @media (min-width: 600px) and (orientation: landscape), (min-height: 500px) { ... }
 * }</pre>
 *
 * <p>Ranges read too ({@code (400px <= width < 800px)}), as do {@code not}, {@code and}, {@code or}, brackets and a
 * comma list. It knows {@code width}, {@code height} ({@code inline-size} and {@code block-size} for a container),
 * {@code aspect-ratio}, {@code orientation}, {@code resolution}, {@code prefers-color-scheme}, and the answers every
 * game screen gives: a mouse that hovers, motion and contrast as written. Anything else is false, as CSS has it.</p>
 */
public final class MediaQuery {

    private static final Pattern RESOLUTION = Pattern.compile("(\\d+(?:\\.\\d+)?|\\.\\d+)(x|dppx|dpi|dpcm)");

    private static final Pattern RANGE_OPERATOR = Pattern.compile("<=|>=|<|>|=");

    /** What a feature with one fixed answer is: the first is what a bare {@code (name)} asks about. */
    private static final Map<String, String> FIXED = Map.ofEntries(
            Map.entry("hover", "hover"), Map.entry("any-hover", "hover"),
            Map.entry("pointer", "fine"), Map.entry("any-pointer", "fine"),
            Map.entry("update", "fast"), Map.entry("overflow-block", "scroll"), Map.entry("overflow-inline", "scroll"),
            Map.entry("scripting", "enabled"), Map.entry("color-gamut", "srgb"), Map.entry("dynamic-range", "standard"),
            Map.entry("prefers-reduced-motion", "no-preference"), Map.entry("prefers-reduced-transparency", "no-preference"),
            Map.entry("prefers-reduced-data", "no-preference"), Map.entry("prefers-contrast", "no-preference"),
            Map.entry("forced-colors", "none"), Map.entry("inverted-colors", "none"),
            Map.entry("scan", "progressive"), Map.entry("video-dynamic-range", "standard"),
            Map.entry("display-mode", "standalone"), Map.entry("display-state", "normal"),
            Map.entry("navigation-controls", "none"), Map.entry("device-posture", "continuous"),
            Map.entry("prefers-bold-text", "no-preference"));

    /**
     * The features that are one number: a screen of eight bits a colour channel, with no colour table, no
     * monochrome and no character grid, in one viewport segment. {@code min-} and {@code max-} of each read too.
     */
    private static final Map<String, Float> NUMERIC = Map.of(
            "color", 8f, "color-index", 0f, "monochrome", 0f, "grid", 0f,
            "horizontal-viewport-segments", 1f, "vertical-viewport-segments", 1f);

    private MediaQuery() {
    }

    /** What a query is asked of: the document's size in CSS pixels, its device pixels per one, and its theme. */
    public record Screen(float width, float height, float resolution, boolean dark) {
    }

    /** {@link #holds(String, Screen)} at one device pixel per CSS pixel, in a dark theme. */
    public static boolean holds(String conditions, float width, float height) {
        return holds(conditions, new Screen(width, height, 1f, true));
    }

    /** Whether {@code conditions} hold on {@code screen}: one per nested block, a line each. */
    public static boolean holds(String conditions, Screen screen) {
        return holds(conditions, screen, new ArrayList<>());
    }

    /** As above, the custom queries being asked already in {@code asking}: one asking itself answers false. */
    static boolean holds(String conditions, Screen screen, List<String> asking) {
        for (String nested : conditions.split("\n")) {
            boolean any = false;
            for (String query : CssParsingUtil.splitTopLevelCommas(nested)) {
                any |= condition(CssParsingUtil.splitTopLevelSpaces(query.trim().toLowerCase(Locale.ROOT)),
                        screen, asking) == Truth.TRUE;
            }
            if (!any) return false;
        }
        return true;
    }

    /** Media queries' three values: a feature nothing knows is neither true nor false, and `not` leaves it so. */
    private enum Truth {
        TRUE, FALSE, UNKNOWN;

        static Truth of(boolean value) {
            return value ? TRUE : FALSE;
        }

        Truth not() {
            return this == UNKNOWN ? UNKNOWN : of(this == FALSE);
        }

        Truth and(Truth other) {
            return this == FALSE || other == FALSE ? FALSE : this == TRUE && other == TRUE ? TRUE : UNKNOWN;
        }

        Truth or(Truth other) {
            return this == TRUE || other == TRUE ? TRUE : this == FALSE && other == FALSE ? FALSE : UNKNOWN;
        }
    }

    /** The answer to one query's words, or null where they are not a query. */
    @Nullable
    private static Truth condition(List<String> words, Screen screen, List<String> asking) {
        if (words.isEmpty()) return null;
        int at = 0;
        boolean negate = false;
        if (words.get(0).equals("not") || words.get(0).equals("only")) {
            negate = words.get(0).equals("not");
            at = 1;
        }
        Truth answer = null;
        String joiner = null;
        for (boolean expected = true; at < words.size(); at++, expected = !expected) {
            String word = words.get(at);
            if (!expected) {
                // One kind of joiner in a row, as CSS has it
                if (!word.equals("and") && !word.equals("or") || joiner != null && !joiner.equals(word)) return null;
                joiner = word;
                continue;
            }
            Truth next = term(word, screen, asking);
            if (next == null) return null;
            answer = answer == null ? next : "or".equals(joiner) ? answer.or(next) : answer.and(next);
        }
        return answer == null || !negate ? answer : answer.not();
    }

    @Nullable
    private static Truth term(String word, Screen screen, List<String> asking) {
        if (word.equals("screen") || word.equals("all")) return Truth.TRUE;
        if (word.equals("print")) return Truth.FALSE;
        if (!word.startsWith("(") || !word.endsWith(")")) return null;
        String inside = word.substring(1, word.length() - 1).trim();
        if (inside.startsWith("(") || inside.startsWith("not ")) {
            return condition(CssParsingUtil.splitTopLevelSpaces(inside), screen, asking);
        }
        return known(inside) ? Truth.of(feature(inside, screen, asking)) : Truth.UNKNOWN;
    }

    private static final Set<String> MEASURED = Set.of("width", "height", "inline-size", "block-size", "device-width",
            "device-height", "resolution", "aspect-ratio", "device-aspect-ratio", "orientation", "prefers-color-scheme");

    /** Whether {@code inside} asks about a feature there is; a range is taken to. */
    private static boolean known(String inside) {
        if (inside.startsWith("--") || RANGE_OPERATOR.matcher(inside).find()) return true;
        int colon = inside.indexOf(':');
        String name = colon < 0 ? inside : inside.substring(0, colon).trim();
        if (name.startsWith("min-") || name.startsWith("max-")) name = name.substring(4);
        return MEASURED.contains(name) || NUMERIC.containsKey(name) || FIXED.containsKey(name);
    }

    private static boolean feature(String inside, Screen screen, List<String> asking) {
        if (inside.startsWith("--")) return CustomMedia.holds(inside, screen, asking);
        int colon = inside.indexOf(':');
        if (colon > 0) {
            String name = inside.substring(0, colon).trim(), value = inside.substring(colon + 1).trim();
            if (name.startsWith("min-")) return compare(name.substring(4), ">=", value, screen);
            if (name.startsWith("max-")) return compare(name.substring(4), "<=", value, screen);
            return compare(name, "=", value, screen);
        }
        Matcher operator = RANGE_OPERATOR.matcher(inside);
        if (!operator.find()) {
            // `(hover)`: whether the feature is anything at all
            Float count = NUMERIC.get(inside);
            if (count != null) return count != 0f;
            String fixed = FIXED.get(inside);
            return fixed != null ? !fixed.equals("none") && !fixed.equals("no-preference")
                    : inside.equals("width") ? screen.width() > 0f : inside.equals("height") && screen.height() > 0f;
        }
        List<String> sides = new ArrayList<>(), operators = new ArrayList<>();
        int from = 0;
        do {
            sides.add(inside.substring(from, operator.start()).trim());
            operators.add(operator.group());
            from = operator.end();
        } while (operator.find());
        sides.add(inside.substring(from).trim());
        // `width >= 400px`, `400px <= width`, or one on each side
        if (sides.size() == 2) {
            return isFeature(sides.get(0)) ? compare(sides.get(0), operators.get(0), sides.get(1), screen)
                    : compare(sides.get(1), mirrored(operators.get(0)), sides.get(0), screen);
        }
        return sides.size() == 3 && compare(sides.get(1), mirrored(operators.get(0)), sides.get(0), screen)
                && compare(sides.get(1), operators.get(1), sides.get(2), screen);
    }

    private static boolean isFeature(String name) {
        return name.endsWith("width") || name.endsWith("height") || name.endsWith("-size")
                || name.endsWith("aspect-ratio") || name.equals("resolution") || NUMERIC.containsKey(name);
    }

    private static String mirrored(String operator) {
        return operator.replace('<', '~').replace('>', '<').replace('~', '>');
    }

    private static boolean compare(String name, String operator, String value, Screen screen) {
        float width = screen.width(), height = screen.height();
        float have, asked;
        switch (name) {
            // The device is the one screen the document is shown on
            case "width", "inline-size", "device-width" -> have = width;
            case "height", "block-size", "device-height" -> have = height;
            case "resolution" -> have = screen.resolution();
            case "aspect-ratio", "device-aspect-ratio" -> have = height <= 0f ? Float.NaN : width / height;
            default -> {
                Float number = NUMERIC.get(name);
                if (number != null) return numeric(number, operator, value);
                if (!operator.equals("=")) return false;
                if (name.equals("prefers-color-scheme")) return value.equals(screen.dark() ? "dark" : "light");
                if (name.equals("orientation")) return value.equals(width > height ? "landscape" : "portrait");
                return value.equals(FIXED.get(name));
            }
        }
        if (name.equals("resolution")) {
            asked = dppx(value);
        } else if (name.endsWith("aspect-ratio")) {
            String[] ratio = value.split("/");
            try {
                asked = Float.parseFloat(ratio[0].trim()) / (ratio.length > 1 ? Float.parseFloat(ratio[1].trim()) : 1f);
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            CssLength length = CssLength.parse(CssMath.fold(value));
            if (length == null || length.unit() == CssLength.Unit.PERCENT) return false;
            // An `em` in a query is the initial font size's
            asked = length.unit() == CssLength.Unit.EM ? length.value() * 16f : length.value();
        }
        return switch (operator) {
            case ">=" -> have >= asked;
            case "<=" -> have <= asked;
            case ">" -> have > asked;
            case "<" -> have < asked;
            default -> have == asked;
        };
    }

    /** {@code have} against a whole number, {@code asked}, by {@code operator}. */
    private static boolean numeric(float have, String operator, String value) {
        float asked;
        try {
            asked = Float.parseFloat(value.trim());
        } catch (NumberFormatException e) {
            return false;
        }
        return switch (operator) {
            case ">=" -> have >= asked;
            case "<=" -> have <= asked;
            case ">" -> have > asked;
            case "<" -> have < asked;
            default -> have == asked;
        };
    }

    /** {@code 2x}, {@code 2dppx}, {@code 192dpi} or {@code 76dpcm} as device pixels per CSS pixel; NaN for none. */
    private static float dppx(String value) {
        Matcher found = RESOLUTION.matcher(value);
        if (!found.matches()) return Float.NaN;
        float number = Float.parseFloat(found.group(1));
        return switch (found.group(2)) {
            case "dpi" -> number / 96f;
            case "dpcm" -> number * 2.54f / 96f;
            default -> number;
        };
    }
}
