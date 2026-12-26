package com.crystalgui.style.sheet.syntax;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;

/**
 * {@code @mixin} rules (CSS Functions and Mixins): a block of declarations given a name and parameters, put into a
 * rule by {@code @apply}.
 *
 * <pre>{@code
 * @mixin --badge(--fill: gold) {
 *   background: var(--fill);
 *   @private { --edge: 2px; }                       // named only inside the mixin
 *   border: var(--edge) solid black;
 *   @contents { padding: 4px; }                     // what the caller passes, or this when it passes nothing
 * }
 * .a { @apply --badge(red); }                       // background: red, a 2px black border, 4px padding
 * .b { @apply --badge { margin: 1px; } }            // the caller's block replaces @contents
 * }</pre>
 *
 * <ul>
 *   <li>A parameter, and a custom property in {@code @private}, is private to the mixin: its name shadows an element's
 *       own, and nothing outside sees it. Each use renames them, so two uses never meet.</li>
 *   <li>A mixin may hold nested rules and conditional blocks as a style rule does, written against the rule that
 *       applies it; one applied at the top of a sheet holds whole rules.</li>
 *   <li>A mixin is found among the sheet's own and those of sheets parsed before it, the last of a name winning.</li>
 * </ul>
 *
 * Threads: any; the registry takes the class's lock.
 */
public final class Mixins {

    /** One parameter: its default is null for none. */
    public record Param(String name, @Nullable String fallback) {
    }

    /**
     * One mixin.
     *
     * @param privateText the declarations of its {@code @private} blocks
     * @param privateNames the custom properties that are private: the parameters and those {@code privateText} sets
     * @param body        its other declarations, each {@code @contents} a {@link #CONTENTS} where the caller's go
     * @param fallback    what {@code @contents} holds when the caller passes nothing, in the same order
     */
    public record Mixin(String name, List<Param> params, String privateText, Set<String> privateNames, String body,
                        List<String> fallback) {
    }

    /** Between an expansion's private declarations and its body: where a use among a sheet's rules splits it. */
    static final String SPLIT = "\u0002";

    /** Stands where {@code @contents} was in a mixin's body. */
    static final String CONTENTS = "\u0001contents\u0001";

    /** Applications inside applications are followed no deeper than this. */
    static final int MAX_DEPTH = 16;

    // Threads: guarded by Mixins.class
    private static final Map<Object, Map<String, Mixin>> BY_SHEET = new LinkedHashMap<>();
    // Threads: confined to the thread that expands; the mixins being applied, to refuse a cycle
    private static final ThreadLocal<List<String>> ACTIVE = ThreadLocal.withInitial(ArrayList::new);
    // Threads: any; only ever added to, so every use of a mixin has a name of its own
    private static final java.util.concurrent.atomic.AtomicInteger SERIAL = new java.util.concurrent.atomic.AtomicInteger();

    private Mixins() {
    }

    /** Puts {@code mixins} in place of whatever the sheet {@code key} declared before; none removes them. */
    public static synchronized void declare(Object key, Map<String, Mixin> mixins) {
        if (mixins.isEmpty()) BY_SHEET.remove(key);
        else BY_SHEET.put(key, new LinkedHashMap<>(mixins));
    }

    /** The mixin called {@code name} in a sheet parsed before, or null. */
    @Nullable
    static synchronized Mixin find(String name) {
        Mixin found = null;
        for (Map<String, Mixin> sheet : BY_SHEET.values()) {
            Mixin each = sheet.get(name);
            if (each != null) found = each;
        }
        return found;
    }

    /** The mixin {@code prelude} and {@code body} write, or null where the prelude is not {@code --name} or {@code --name(...)}. */
    @Nullable
    public static Mixin parse(String prelude, String body) {
        String text = prelude.trim();
        String name = text;
        List<Param> params = new ArrayList<>();
        int open = text.indexOf('(');
        if (open >= 0) {
            if (!text.endsWith(")")) return null;
            name = text.substring(0, open).trim();
            String inside = text.substring(open + 1, text.length() - 1).trim();
            if (!inside.isEmpty()) {
                List<String> each = CssParsingUtil.splitTopLevelCommas(inside);
                for (int i = 0; i < each.size(); i++) {
                    String written = each.get(i).trim();
                    if (written.isEmpty() && i == each.size() - 1) continue;
                    int colon = written.indexOf(':');
                    String parameter = (colon < 0 ? written : written.substring(0, colon)).trim();
                    String fallback = colon < 0 ? null : written.substring(colon + 1).trim();
                    if (!CssSyntax.isName(parameter) || !parameter.startsWith("--")) return null;
                    for (Param earlier : params) if (earlier.name().equals(parameter)) return null;
                    params.add(new Param(parameter, fallback == null || fallback.isEmpty() ? null : fallback));
                }
            }
        }
        if (!name.startsWith("--") || !CssSyntax.isName(name)) return null;
        StringBuilder kept = new StringBuilder();
        StringBuilder privates = new StringBuilder();
        List<String> fallback = new ArrayList<>();
        CssTokenizer tokens = new CssTokenizer(body, true);
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type() == CssToken.AT_KEYWORD && tokens.text().equalsIgnoreCase("@private")) {
                String block = block(body, tokens);
                if (block != null) privates.append(block).append(';');
                continue;
            }
            if (tokens.type() == CssToken.AT_KEYWORD && tokens.text().equalsIgnoreCase("@contents")) {
                String block = block(body, tokens);
                fallback.add(block == null ? "" : block);
                kept.append(CONTENTS).append(';');
                continue;
            }
            kept.append(tokens.text());
        }
        Set<String> names = new HashSet<>();
        for (Param each : params) names.add(each.name());
        for (CssSyntax.Declaration each : CssSyntax.declarations(privates.toString())) {
            if (each.isCustom()) names.add(each.name());
        }
        return new Mixin(name, params, privates.toString(), Set.copyOf(names), kept.toString(), fallback);
    }

    /** The text of the {@code { ... }} that follows the at-keyword {@code tokens} is on, or null for a {@code ;} there. */
    @Nullable
    private static String block(String text, CssTokenizer tokens) {
        do tokens.next(); while (tokens.type().blank());
        if (tokens.type() != CssToken.LEFT_BRACE) return null;
        int start = tokens.end();
        int depth = 1;
        while (tokens.next() != CssToken.EOF) {
            if (tokens.type().opens()) depth++;
            else if (tokens.type().closes() && --depth == 0) return text.substring(start, tokens.start());
        }
        return text.substring(start);
    }

    /** Marks {@code name} as being applied; false where it already is, or the applications are too deep. */
    static boolean enter(String name) {
        List<String> active = ACTIVE.get();
        if (active.contains(name) || active.size() >= MAX_DEPTH) return false;
        active.add(name);
        return true;
    }

    /** Ends what {@link #enter} began. */
    static void leave() {
        List<String> active = ACTIVE.get();
        active.remove(active.size() - 1);
    }

    /**
     * The text of {@code @apply name(arguments) { contents }}, to be read as the block of a rule; null where an
     * argument is missing and has no default. Between {@link #enter} and {@link #leave}.
     */
    @Nullable
    static String expand(Mixin mixin, List<String> arguments, @Nullable String contents) {
        if (arguments.size() > mixin.params().size()) return null;
        int serial = SERIAL.incrementAndGet();
        Map<String, String> renamed = new LinkedHashMap<>();
        for (String each : mixin.privateNames()) renamed.put(each, each + "--m" + serial);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < mixin.params().size(); i++) {
            Param param = mixin.params().get(i);
            String value = i < arguments.size() ? arguments.get(i).trim() : param.fallback();
            if (value == null) return null;
            out.append(renamed.get(param.name())).append(": ").append(value).append(";\n");
        }
        out.append(rename(mixin.privateText(), renamed)).append(SPLIT);
        String body = rename(mixin.body(), renamed);
        int used = 0;
        StringBuilder filled = new StringBuilder();
        int from = 0;
        for (int at = body.indexOf(CONTENTS); at >= 0; at = body.indexOf(CONTENTS, from)) {
            filled.append(body, from, at);
            String passed = contents != null && !contents.isBlank() ? contents
                    : used < mixin.fallback().size() ? rename(mixin.fallback().get(used), renamed) : "";
            filled.append(passed);
            used++;
            from = at + CONTENTS.length();
        }
        filled.append(body.substring(from));
        out.append(filled);
        return out.toString();
    }

    /** {@code text} with each name of {@code names} as that name written to its value, wherever it is an identifier. */
    static String rename(String text, Map<String, String> names) {
        if (names.isEmpty() || text.isEmpty()) return text;
        StringBuilder out = new StringBuilder(text.length() + 16);
        CssTokenizer tokens = new CssTokenizer(text, true);
        while (tokens.next() != CssToken.EOF) {
            String word = tokens.text();
            out.append(tokens.type() == CssToken.IDENT && names.containsKey(word) ? names.get(word) : word);
        }
        return out.toString();
    }

    static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
