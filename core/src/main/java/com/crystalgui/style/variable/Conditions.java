package com.crystalgui.style.variable;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.MediaQuery;
import com.crystalgui.style.sheet.SupportsCondition;

/**
 * The conditions of {@code if()} and of a custom function's conditional blocks: {@code media(...)},
 * {@code supports(...)} and {@code style(--name: value)}, joined by {@code not}, {@code and} and {@code or}.
 *
 * <pre>{@code
 * width: if(media(width >= 600px): 20px; style(--compact: yes): 8px; else: 12px);
 * }</pre>
 *
 * <ul>
 *   <li>{@code media()} is asked of the screen of the document being styled, and is false where there is none: in a
 *       theme's own variables, or off the document's thread.</li>
 *   <li>{@code style(--x: v)} holds when the element's {@code --x} is {@code v}; {@code style(--x)} when it has one.</li>
 *   <li>One that cannot be read is false.</li>
 * </ul>
 */
public final class Conditions {

    // Threads: confined to the thread styling a document, set around its style pass
    private static final ThreadLocal<MediaQuery.Screen> SCREEN = new ThreadLocal<>();

    // Threads: confined to the thread styling a document, set around each element's values
    private static final ThreadLocal<Container> CONTAINER = new ThreadLocal<>();

    private Conditions() {
    }

    /** What {@code @container} in a function body is asked of: the element being styled and the containers around it. */
    public interface Container {

        /** Whether {@code condition}, as after {@code @container}, holds of the nearest container it names. */
        boolean holds(String condition);

        /** The sizes of the containers around the element, as text: what a value that asks is kept per. */
        String key();

        /** The attribute {@code name} of the element being styled, for {@code attr()}; null for none. */
        @Nullable
        String attribute(String name);
    }

    // Threads: concurrent; the attribute names any text has read through attr()
    private static final java.util.Set<String> ATTRIBUTES = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Notes that a value reads attribute {@code name}, so what is worked out for an element is kept per its value. */
    static void readsAttribute(String name) {
        ATTRIBUTES.add(name);
    }

    /** Every attribute name read through {@code attr()} so far. */
    public static java.util.Set<String> attributesRead() {
        return ATTRIBUTES;
    }

    /** The attribute {@code name} of the element being styled; null where there is none or no element. */
    @Nullable
    static String attribute(String name) {
        Container asked = CONTAINER.get();
        return asked == null ? null : asked.attribute(name);
    }

    /** Sets what {@code @container} is asked of, on this thread, until the returned handle closes. */
    public static Scope container(@Nullable Container container) {
        Container before = CONTAINER.get();
        CONTAINER.set(container);
        return () -> CONTAINER.set(before);
    }

    /** Whether {@code condition} holds of the container around the element being styled; false where there is none. */
    static boolean container(String condition) {
        Container asked = CONTAINER.get();
        return asked != null && asked.holds(condition);
    }

    /** Sets the screen {@code media()} is asked of, on this thread, until the returned handle closes. */
    public static Scope screen(@Nullable MediaQuery.Screen screen) {
        MediaQuery.Screen before = SCREEN.get();
        SCREEN.set(screen);
        return () -> SCREEN.set(before);
    }

    /** The screen being styled as text, for what is worked out on one to be kept per screen; empty where there is none. */
    static String screenKey() {
        MediaQuery.Screen screen = SCREEN.get();
        Container container = CONTAINER.get();
        String around = container == null ? "" : "|" + container.key();
        return (screen == null ? "" : screen.width() + "x" + screen.height() + "@" + screen.resolution() + (screen.dark() ? "d" : "l"))
                + around;
    }

    /** What ends a {@link #screen} on this thread. */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    /** Whether {@code media} (a media query) holds on the screen being styled. */
    static boolean media(String query) {
        MediaQuery.Screen screen = SCREEN.get();
        return screen != null && MediaQuery.holds(query, screen);
    }

    /** Whether {@code condition} holds for an element whose variables {@code lookup} answers. */
    static boolean holds(String condition, VarText.Lookup lookup) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(condition.trim());
        if (words.isEmpty()) return false;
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
                if (!lower.equals("and") && !lower.equals("or") || joiner != null && !joiner.equals(lower)) return false;
                joiner = lower;
                continue;
            }
            Boolean next = leaf(word, lookup);
            if (next == null) return false;
            answer = answer == null ? next : "or".equals(joiner) ? Boolean.valueOf(answer | next)
                    : Boolean.valueOf(answer & next);
        }
        return answer != null && negate != answer;
    }

    @Nullable
    private static Boolean leaf(String word, VarText.Lookup lookup) {
        int open = word.indexOf('(');
        if (open < 0 || !word.endsWith(")")) return null;
        String name = word.substring(0, open).toLowerCase(Locale.ROOT);
        String inside = word.substring(open + 1, word.length() - 1).trim();
        switch (name) {
            case "":
                return holds(inside, lookup);
            case "media":
                // A bare feature, `min-width: 100px`, is a query once it has its brackets
                return media(inside.indexOf('(') < 0 ? "(" + inside + ")" : inside);
            case "supports":
                return SupportsCondition.holds(inside);
            case "style": {
                int colon = inside.indexOf(':');
                String variable = (colon < 0 ? inside : inside.substring(0, colon)).trim();
                if (!variable.startsWith("--")) return null;
                String have = lookup.get(variable);
                if (colon < 0) return have != null;
                String wanted = inside.substring(colon + 1).trim();
                // A var() in the asked value is the caller's local, not the element's
                if (VarText.mayReference(wanted)) {
                    VarText parsed = VarText.parse(wanted);
                    wanted = parsed == null ? null : parsed.substitute(lookup);
                    if (wanted == null) return false;
                    wanted = wanted.trim();
                }
                // A CSS-wide keyword that gives nothing is asked as the absence of a value
                String lowered = wanted.toLowerCase(Locale.ROOT);
                if (lowered.equals("initial") || lowered.equals("unset")) return have == null;
                return have != null && have.trim().equals(wanted);
            }
            default:
                return null;
        }
    }
}
