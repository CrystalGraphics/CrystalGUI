package com.crystalgui.style.sheet;

import com.crystalgui.style.CssLength;

import java.util.Locale;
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
 * <p>It knows {@code width}, {@code height} and their {@code min-} and {@code max-} forms, {@code orientation},
 * {@code prefers-reduced-motion} (never reduced), {@code screen}, {@code all}, {@code not}, {@code and} and a comma
 * list. Anything else is false, as CSS has it.</p>
 */
public final class MediaQuery {

    private static final Pattern FEATURE = Pattern.compile("\\(\\s*([a-z-]+)\\s*:\\s*([^()]+?)\\s*\\)");

    private static final Pattern RESOLUTION = Pattern.compile("(\\d+(?:\\.\\d+)?|\\.\\d+)(x|dppx|dpi|dpcm)");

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
        for (String nested : conditions.split("\n")) {
            boolean any = false;
            for (String query : nested.split(",")) any |= query(query.trim().toLowerCase(Locale.ROOT), screen);
            if (!any) return false;
        }
        return true;
    }

    private static boolean query(String query, Screen screen) {
        boolean negate = query.startsWith("not ");
        if (negate) query = query.substring(4).trim();
        if (query.startsWith("only ")) query = query.substring(5).trim();
        if (query.isEmpty()) return false;
        boolean all = true;
        for (String part : query.split("\\s+and\\s+")) {
            String each = part.trim();
            if (each.equals("screen") || each.equals("all")) continue;
            Matcher feature = FEATURE.matcher(each);
            all &= feature.matches() && feature(feature.group(1), feature.group(2), screen);
        }
        return negate != all;
    }

    private static boolean feature(String name, String value, Screen screen) {
        float width = screen.width(), height = screen.height();
        if (name.equals("prefers-color-scheme")) return value.equals(screen.dark() ? "dark" : "light");
        if (name.endsWith("resolution")) {
            float asked = dppx(value);
            return switch (name) {
                case "min-resolution" -> screen.resolution() >= asked;
                case "max-resolution" -> screen.resolution() <= asked;
                case "resolution" -> screen.resolution() == asked;
                default -> false;
            };
        }
        if (name.equals("orientation")) return value.equals(width > height ? "landscape" : "portrait");
        if (name.equals("prefers-reduced-motion")) return value.equals("no-preference");
        CssLength length = CssLength.parse(value);
        if (length == null || length.unit() == CssLength.Unit.PERCENT) return false;
        // An `em` in a query is the initial font size's
        float px = length.unit() == CssLength.Unit.EM ? length.value() * 16f : length.value();
        return switch (name) {
            case "min-width" -> width >= px;
            case "max-width" -> width <= px;
            case "width" -> width == px;
            case "min-height" -> height >= px;
            case "max-height" -> height <= px;
            case "height" -> height == px;
            default -> false;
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
