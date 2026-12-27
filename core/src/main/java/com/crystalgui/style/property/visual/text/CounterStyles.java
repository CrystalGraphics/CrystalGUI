package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.sheet.PageDeclarations;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;

/**
 * The {@code @counter-style} rules of every sheet, by name: a sheet declares its own when it parses, replacing what the
 * same sheet declared before, and a later sheet's rule of a name wins.
 *
 * <pre>{@code
 * CounterStyles.format("stars", 3);    // as `@counter-style stars` writes 3, else as decimal
 * }</pre>
 *
 * Threads: any; every method takes the class's lock.
 * <p>A name is seen by the documents its sheet is added to ({@link com.crystalgui.style.sheet.PageDeclarations}).</p>
 */
public final class CounterStyles {

    // Threads: guarded by CounterStyles.class
    private static final Map<Object, Map<String, CounterStyleRule>> BY_SHEET = new LinkedHashMap<>();

    // Threads: guarded by CounterStyles.class. Every symbols() ever written, so a marker doesn't read its own each frame
    private static final Map<String, CounterFormat> SYMBOLS = new HashMap<>();

    private CounterStyles() {
    }

    /** Puts {@code rules} in place of whatever the sheet {@code key} declared before; none removes them. */
    public static synchronized void declare(Object key, List<CounterStyleRule> rules) {
        if (rules.isEmpty()) {
            BY_SHEET.remove(key);
            return;
        }
        Map<String, CounterStyleRule> named = new LinkedHashMap<>();
        for (CounterStyleRule rule : rules) named.put(rule.css(), rule);
        BY_SHEET.put(key, named);
    }

    /**
     * The style a sheet or the web calls {@code name}: a {@code @counter-style} first, else a predefined one, or the one
     * a {@code symbols()} spells out; null for none.
     */
    @Nullable
    public static synchronized CounterFormat resolve(String name) {
        if (name.startsWith("symbols(") && name.endsWith(")")) return SYMBOLS.computeIfAbsent(name, CounterStyles::symbols);
        CounterStyleRule found = null;
        for (Map.Entry<Object, Map<String, CounterStyleRule>> sheet : BY_SHEET.entrySet()) {
            CounterStyleRule rule = sheet.getValue().get(name);
            if (rule != null && PageDeclarations.sees(sheet.getKey())) found = rule;
        }
        return found != null ? found : CounterStyle.of(name.toLowerCase(Locale.ROOT));
    }

    /** {@code symbols(cyclic "a" "b")}: a style with no name, symbolic unless it says, followed by a space. */
    @Nullable
    private static CounterFormat symbols(String written) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(written.substring(8, written.length() - 1).trim());
        String system = "symbolic";
        if (!words.isEmpty() && words.get(0).matches("(?i)cyclic|numeric|alphabetic|symbolic|fixed")) {
            system = words.remove(0).toLowerCase(Locale.ROOT);
        }
        if (words.isEmpty() || !words.stream().allMatch(word -> word.startsWith("\"") || word.startsWith("'"))) return null;
        CounterStyleRule made = CounterStyleRule.parse("symbols", List.of(new String[] {"system", system},
                new String[] {"symbols", String.join(" ", words)}, new String[] {"suffix", "\" \""}));
        return made == null ? null : new Symbols(written, made);
    }

    private record Symbols(String css, CounterFormat made) implements CounterFormat {
        @Override
        public String format(int value) {
            return made.format(value);
        }
    }

    /** {@code value} written in {@code name}, in decimal where nothing is so named. */
    public static String format(String name, int value) {
        return format(name, value, 0);
    }

    static String format(String name, int value, int depth) {
        CounterFormat style = resolve(name);
        if (style == null) return Integer.toString(value);
        return style instanceof CounterStyleRule rule ? rule.format(value, depth) : style.format(value);
    }

    /** A style named in a {@code counter()}, found when the number is written: its rule may come from a later sheet. */
    public record Named(String name) implements CounterFormat {

        @Override
        public String format(int value) {
            return CounterStyles.format(name, value);
        }

        @Override
        public String css() {
            return name;
        }
    }
}
