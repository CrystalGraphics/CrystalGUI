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

    private MediaQuery() {
    }

    /** Whether {@code conditions} hold for a document {@code width} by {@code height}: one per nested block, a line each. */
    public static boolean holds(String conditions, float width, float height) {
        for (String nested : conditions.split("\n")) {
            boolean any = false;
            for (String query : nested.split(",")) any |= query(query.trim().toLowerCase(Locale.ROOT), width, height);
            if (!any) return false;
        }
        return true;
    }

    private static boolean query(String query, float width, float height) {
        boolean negate = query.startsWith("not ");
        if (negate) query = query.substring(4).trim();
        if (query.startsWith("only ")) query = query.substring(5).trim();
        if (query.isEmpty()) return false;
        boolean all = true;
        for (String part : query.split("\\s+and\\s+")) {
            String each = part.trim();
            if (each.equals("screen") || each.equals("all")) continue;
            Matcher feature = FEATURE.matcher(each);
            all &= feature.matches() && feature(feature.group(1), feature.group(2), width, height);
        }
        return negate != all;
    }

    private static boolean feature(String name, String value, float width, float height) {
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
}
