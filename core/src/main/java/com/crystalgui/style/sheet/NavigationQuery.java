package com.crystalgui.style.sheet;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;

/**
 * An {@code @navigation} condition (CSS Navigation Queries): where an application is, or has just come from.
 *
 * <pre>{@code
 * @navigation (at: url-pattern("/offers/:index")) { .title { color: gold; } }
 * @navigation (from: --offers) and (history: back) { .page { animation: slide-right 0.2s; } }
 * @navigation not (at: --home) { .home-button { display: block; } }
 * }</pre>
 *
 * <ul>
 *   <li>{@code at}, {@code from} and {@code to} take a {@code @location} name, {@code url-pattern("/a/:id/*")} or
 *       {@code url("/a/1")}; {@code between: A and B} is a navigation from A to B.</li>
 *   <li>{@code history: back}, {@code forward}, {@code reload} or {@code traverse} (back or forward), {@code phase:
 *       committed} (a page is shown) or {@code loading} (none is). {@code (preview)} holds while the navigator is
 *       previewing a page ({@code Navigator.preview(true)}).</li>
 *   <li>{@code from}, {@code to} and {@code history} hold while a navigation is under way, which is one style pass
 *       between the page being shown and its commit: a rule for the page arriving lets a transition start, and the
 *       committed rules end it.</li>
 *   <li>A pattern's {@code :name} is one segment and {@code *} anything, {@code /} included.</li>
 * </ul>
 */
public final class NavigationQuery {

    private NavigationQuery() {
    }

    /** Whether {@code query} (the text after {@code @navigation}) holds in {@code state}; false where it is not one. */
    public static boolean holds(String query, NavigationState state) {
        Boolean answer = condition(CssParsingUtil.splitTopLevelSpaces(query.trim()), state);
        return answer != null && answer;
    }

    @Nullable
    private static Boolean condition(List<String> words, NavigationState state) {
        if (words.isEmpty()) return null;
        int at = 0;
        boolean negate = false;
        if (words.get(0).equalsIgnoreCase("not")) {
            negate = true;
            at = 1;
        }
        Boolean answer = null;
        String joiner = null;
        for (boolean expected = true; at < words.size(); at++, expected = !expected) {
            String word = words.get(at);
            if (!expected) {
                String lower = word.toLowerCase(Locale.ROOT);
                if (!lower.equals("and") && !lower.equals("or") || joiner != null && !joiner.equals(lower)) return null;
                joiner = lower;
                continue;
            }
            Boolean next = term(word, state);
            if (next == null) return null;
            answer = answer == null ? next : "or".equals(joiner) ? Boolean.valueOf(answer | next)
                    : Boolean.valueOf(answer & next);
        }
        return answer == null ? null : Boolean.valueOf(negate != answer);
    }

    @Nullable
    private static Boolean term(String word, NavigationState state) {
        if (!word.startsWith("(") || !word.endsWith(")")) return null;
        String inside = word.substring(1, word.length() - 1).trim();
        if (inside.startsWith("(") || inside.toLowerCase(Locale.ROOT).startsWith("not ")) {
            return condition(CssParsingUtil.splitTopLevelSpaces(inside), state);
        }
        if (inside.equalsIgnoreCase("preview")) return state.preview();
        int colon = inside.indexOf(':');
        if (colon < 0) return null;
        String name = inside.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        String value = inside.substring(colon + 1).trim();
        switch (name) {
            case "history":
                return switch (value.toLowerCase(Locale.ROOT)) {
                    case "back", "forward", "reload" -> value.equalsIgnoreCase(state.history());
                    case "traverse" -> "back".equals(state.history()) || "forward".equals(state.history());
                    default -> null;
                };
            case "phase":
                return switch (value.toLowerCase(Locale.ROOT)) {
                    case "committed" -> state.committed();
                    case "loading" -> !state.committed();
                    default -> null;
                };
            case "between": {
                List<String> parts = CssParsingUtil.splitTopLevelSpaces(value);
                if (parts.size() != 3 || !parts.get(1).equalsIgnoreCase("and")) return null;
                Boolean from = located(parts.get(0), state.from());
                Boolean to = located(parts.get(2), state.to());
                return from == null || to == null ? null : from && to;
            }
            case "at":
                return located(value, state.at());
            case "from":
                return located(value, state.from());
            case "to":
                return located(value, state.to());
            default:
                return null;
        }
    }

    /** Whether {@code location} is the one {@code written} names: a {@code @location}, a pattern or a URL. */
    @Nullable
    private static Boolean located(String written, @Nullable String location) {
        String text = written.trim();
        String pattern;
        if (text.startsWith("--")) {
            pattern = Locations.find(text);
            if (pattern == null) return false;
        } else {
            String lower = text.toLowerCase(Locale.ROOT);
            if (!(lower.startsWith("url-pattern(") || lower.startsWith("url(")) || !text.endsWith(")")) return null;
            pattern = text.substring(text.indexOf('(') + 1, text.length() - 1).trim();
            if (pattern.length() >= 2 && (pattern.charAt(0) == '"' || pattern.charAt(0) == '\'')) {
                pattern = pattern.substring(1, pattern.length() - 1);
            } else if (lower.startsWith("url-pattern(")) {
                return null;
            }
        }
        return location != null && matches(pattern, location);
    }

    /** Whether {@code path} is of {@code pattern}: {@code :name} is one segment, {@code *} anything. */
    static boolean matches(String pattern, String path) {
        return match(segments(pattern), 0, segments(path), 0);
    }

    private static String[] segments(String text) {
        String path = text;
        int scheme = path.indexOf("://");
        if (scheme >= 0) {
            int slash = path.indexOf('/', scheme + 3);
            path = slash < 0 ? "/" : path.substring(slash);
        }
        int cut = path.indexOf('?');
        if (cut >= 0) path = path.substring(0, cut);
        cut = path.indexOf('#');
        if (cut >= 0) path = path.substring(0, cut);
        if (path.startsWith("/")) path = path.substring(1);
        if (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        return path.isEmpty() ? new String[0] : path.split("/", -1);
    }

    private static boolean match(String[] pattern, int p, String[] path, int at) {
        if (p == pattern.length) return at == path.length;
        String each = pattern[p];
        if (each.equals("*")) {
            for (int skip = at; skip <= path.length; skip++) {
                if (match(pattern, p + 1, path, skip)) return true;
            }
            return false;
        }
        if (at == path.length) return false;
        if (each.startsWith(":") ? path[at].isEmpty() : !each.equals(path[at])) return false;
        return match(pattern, p + 1, path, at + 1);
    }
}
