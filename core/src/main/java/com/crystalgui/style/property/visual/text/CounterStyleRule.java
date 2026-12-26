package com.crystalgui.style.property.visual.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.style.CssParsingUtil;

/**
 * A sheet's {@code @counter-style}: how {@code counter(name, style)} writes a number, from the algorithms of CSS Counter
 * Styles Level 3: {@code cyclic}, {@code fixed}, {@code numeric}, {@code alphabetic}, {@code symbolic}, {@code additive}
 * and {@code extends}, with {@code negative}, {@code range}, {@code pad} and {@code fallback}.
 *
 * <pre>{@code
 * @counter-style stars { system: cyclic; symbols: "★" "☆"; }
 * @counter-style tally { system: additive; additive-symbols: 5 "卌", 1 "|"; }
 * .rank::before { content: counter(rank, stars) " "; }
 * }</pre>
 *
 * {@code prefix}, {@code suffix} and {@code speak-as} are the web's marker text and speech, which {@code counter()} does
 * not use, so they are read and kept and nothing more.
 */
public final class CounterStyleRule implements CounterFormat {

    enum System { CYCLIC, FIXED, NUMERIC, ALPHABETIC, SYMBOLIC, ADDITIVE, EXTENDS }

    private record Weighted(int weight, String symbol) {
    }

    private static final int MAX_FALLBACKS = 8;

    private final String name;
    private final System system;
    private final int first;
    @Nullable
    private final String base;
    private final List<String> symbols;
    private final List<Weighted> additive;
    private final String negativeBefore, negativeAfter;
    /** Whether the rule wrote {@code negative}: one that extends another takes its base's otherwise. */
    private final boolean signed;
    @Nullable
    private final int[][] ranges;
    private final int padLength;
    private final String padSymbol;
    private final String fallback;
    private final String prefix, suffix;

    private CounterStyleRule(String name, System system, int first, @Nullable String base, List<String> symbols,
                             List<Weighted> additive, String negativeBefore, String negativeAfter,
                             boolean signed, @Nullable int[][] ranges, int padLength, String padSymbol, String fallback, String prefix,
                             String suffix) {
        this.name = name;
        this.system = system;
        this.first = first;
        this.base = base;
        this.symbols = symbols;
        this.additive = additive;
        this.negativeBefore = negativeBefore;
        this.negativeAfter = negativeAfter;
        this.signed = signed;
        this.ranges = ranges;
        this.padLength = padLength;
        this.padSymbol = padSymbol;
        this.fallback = fallback;
        this.prefix = prefix;
        this.suffix = suffix;
    }

    @Override
    public String css() {
        return name;
    }

    public String prefix() {
        return prefix;
    }

    public String suffix() {
        return suffix;
    }

    /**
     * The rule {@code descriptors} (name, value pairs) make, or null where CSS drops the rule: a system with too few
     * symbols, an {@code additive-symbols} out of order, or a name that is not an identifier.
     */
    @Nullable
    public static CounterStyleRule parse(String name, List<String[]> descriptors) {
        if (!name.matches("-?[A-Za-z_][\\w-]*") || name.matches("(?i)none|inherit|initial|unset|default|revert|revert-layer")) {
            return null;
        }
        System system = System.SYMBOLIC;
        int first = 1;
        String base = null, fallback = "decimal", negativeBefore = "-", negativeAfter = "", padSymbol = "", prefix = "",
                suffix = ". ";
        int padLength = 0;
        List<String> symbols = List.of();
        List<Weighted> additive = List.of();
        int[][] ranges = null;
        boolean systemGiven = false, signed = false;
        for (String[] each : descriptors) {
            String value = each[1].trim();
            switch (each[0].toLowerCase(Locale.ROOT)) {
                case "system" -> {
                    List<String> words = CssParsingUtil.splitTopLevelSpaces(value.toLowerCase(Locale.ROOT));
                    if (words.isEmpty()) return null;
                    switch (words.get(0)) {
                        case "cyclic" -> system = System.CYCLIC;
                        case "numeric" -> system = System.NUMERIC;
                        case "alphabetic" -> system = System.ALPHABETIC;
                        case "symbolic" -> system = System.SYMBOLIC;
                        case "additive" -> system = System.ADDITIVE;
                        case "fixed" -> {
                            system = System.FIXED;
                            if (words.size() > 1) first = Integer.parseInt(words.get(1));
                        }
                        case "extends" -> {
                            if (words.size() != 2) return null;
                            system = System.EXTENDS;
                            base = words.get(1);
                        }
                        default -> {
                            return null;
                        }
                    }
                    systemGiven = true;
                }
                case "symbols" -> symbols = symbolList(value);
                case "additive-symbols" -> {
                    additive = new ArrayList<>();
                    for (String entry : CssParsingUtil.splitTopLevelCommas(value)) {
                        List<String> words = CssParsingUtil.splitTopLevelSpaces(entry.trim());
                        if (words.size() != 2) return null;
                        int weight = Integer.parseInt(words.get(0));
                        String symbol = symbol(words.get(1));
                        if (symbol == null || weight < 0 || !additive.isEmpty()
                                && weight >= ((List<Weighted>) additive).get(additive.size() - 1).weight()) {
                            return null;
                        }
                        additive.add(new Weighted(weight, symbol));
                    }
                }
                case "negative" -> {
                    List<String> words = CssParsingUtil.splitTopLevelSpaces(value);
                    if (words.isEmpty() || words.size() > 2) return null;
                    negativeBefore = symbol(words.get(0));
                    negativeAfter = words.size() == 2 ? symbol(words.get(1)) : "";
                    if (negativeBefore == null || negativeAfter == null) return null;
                    signed = true;
                }
                case "prefix" -> prefix = symbol(value) == null ? prefix : symbol(value);
                case "suffix" -> suffix = symbol(value) == null ? suffix : symbol(value);
                case "range" -> ranges = value.equalsIgnoreCase("auto") ? null : rangeList(value);
                case "pad" -> {
                    List<String> words = CssParsingUtil.splitTopLevelSpaces(value);
                    if (words.size() != 2) return null;
                    boolean lengthFirst = words.get(0).matches("\\d+");
                    padLength = Integer.parseInt(words.get(lengthFirst ? 0 : 1));
                    padSymbol = symbol(words.get(lengthFirst ? 1 : 0));
                    if (padSymbol == null) return null;
                }
                case "fallback" -> {
                    if (!value.matches("-?[A-Za-z_][\\w-]*")) return null;
                    fallback = value;
                }
                default -> {
                    // speak-as and anything else a later level adds: read, and nothing draws from it
                }
            }
        }
        if (!systemGiven && base == null) system = System.SYMBOLIC;
        int least = switch (system) {
            case CYCLIC, FIXED, SYMBOLIC -> 1;
            case NUMERIC, ALPHABETIC -> 2;
            case ADDITIVE, EXTENDS -> 0;
        };
        if (system != System.ADDITIVE && system != System.EXTENDS && symbols.size() < least) return null;
        if (system == System.ADDITIVE && additive.isEmpty()) return null;
        return new CounterStyleRule(name, system, first, base, symbols, additive, negativeBefore, negativeAfter, signed, ranges,
                padLength, padSymbol, fallback, prefix, suffix);
    }

    @Nullable
    private static String symbol(String word) {
        word = word.trim();
        if (word.isEmpty()) return null;
        if (word.charAt(0) == '"' || word.charAt(0) == '\'') {
            StringBuilder out = new StringBuilder();
            return CssStrings.read(word, 1, word.charAt(0), out) == word.length() ? out.toString() : null;
        }
        return word.matches("-?[A-Za-z_][\\w-]*") ? word : null;
    }

    private static List<String> symbolList(String value) {
        List<String> out = new ArrayList<>();
        for (String word : CssParsingUtil.splitTopLevelSpaces(value)) {
            String symbol = symbol(word);
            if (symbol == null) return List.of();
            out.add(symbol);
        }
        return out;
    }

    @Nullable
    private static int[][] rangeList(String value) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(value);
        int[][] out = new int[parts.size()][2];
        for (int i = 0; i < out.length; i++) {
            List<String> words = CssParsingUtil.splitTopLevelSpaces(parts.get(i).trim());
            if (words.size() != 2) return null;
            out[i][0] = bound(words.get(0), Integer.MIN_VALUE);
            out[i][1] = bound(words.get(1), Integer.MAX_VALUE);
            if (out[i][0] > out[i][1]) return null;
        }
        return out;
    }

    private static int bound(String word, int infinite) {
        return word.equalsIgnoreCase("infinite") ? infinite : Integer.parseInt(word);
    }

    @Override
    public String format(int value) {
        return format(value, 0);
    }

    String format(int value, int depth) {
        String text = inRange(value) ? represent(value, depth, null) : null;
        if (text == null) {
            // A number this cannot write goes to the fallback, and a chain of fallbacks that loops to decimal
            return depth >= MAX_FALLBACKS ? Integer.toString(value) : CounterStyles.format(fallback, value, depth + 1);
        }
        return text;
    }

    private boolean inRange(int value) {
        if (ranges != null) {
            for (int[] range : ranges) if (value >= range[0] && value <= range[1]) return true;
            return false;
        }
        return switch (system) {
            case ALPHABETIC, SYMBOLIC -> value >= 1;
            case ADDITIVE -> value >= 0;
            default -> true;
        };
    }

    @Nullable
    private String represent(int value, int depth, @Nullable CounterStyleRule sign) {
        String body;
        boolean negative = value < 0 && (system == System.NUMERIC || system == System.ALPHABETIC
                || system == System.SYMBOLIC || system == System.ADDITIVE);
        long magnitude = Math.abs((long) value);
        switch (system) {
            case CYCLIC -> body = symbols.get((int) Math.floorMod(value - 1L, (long) symbols.size()));
            case FIXED -> {
                long at = value - (long) first;
                body = at < 0 || at >= symbols.size() ? null : symbols.get((int) at);
            }
            case NUMERIC -> body = numeric(magnitude);
            case ALPHABETIC -> body = alphabetic(magnitude);
            case SYMBOLIC -> {
                int n = symbols.size();
                StringBuilder out = new StringBuilder();
                long times = (magnitude - 1) / n + 1;
                for (long i = 0; i < times; i++) out.append(symbols.get((int) ((magnitude - 1) % n)));
                body = out.toString();
            }
            case ADDITIVE -> body = additive(magnitude);
            default -> {
                // extends: the base writes it, then this one's negative and pad apply
                if (base == null) return null;
                CounterFormat parent = CounterStyles.resolve(base);
                if (parent == null || parent == this) return null;
                CounterStyleRule signs = sign != null || !signed ? sign : this;
                if (parent instanceof CounterStyleRule rule) body = rule.represent(value, depth + 1, signs);
                else body = signs == null ? parent.format(value) : signs.resign(parent, value);
                return body == null ? null : pad(body);
            }
        }
        if (body == null) return null;
        if (negative) body = (sign == null ? this : sign).signed(body);
        return pad(body);
    }

    private String signed(String body) {
        return negativeBefore + body + negativeAfter;
    }

    /** {@code value} as {@code predefined} writes it, with this rule's sign where that wrote a minus. */
    private String resign(CounterFormat predefined, int value) {
        String text = predefined.format(value);
        if (value >= 0 || value == Integer.MIN_VALUE) return text;
        String unsigned = predefined.format(-value);
        return text.equals("-" + unsigned) ? signed(unsigned) : text;
    }

    private String pad(String body) {
        int have = body.codePointCount(0, body.length());
        if (padLength <= have || padSymbol.isEmpty()) return body;
        StringBuilder out = new StringBuilder();
        for (int i = have; i < padLength; i++) out.append(padSymbol);
        return out.append(body).toString();
    }

    private String numeric(long magnitude) {
        int n = symbols.size();
        if (magnitude == 0) return symbols.get(0);
        StringBuilder out = new StringBuilder();
        for (long v = magnitude; v > 0; v /= n) out.insert(0, symbols.get((int) (v % n)));
        return out.toString();
    }

    private String alphabetic(long magnitude) {
        int n = symbols.size();
        StringBuilder out = new StringBuilder();
        for (long v = magnitude; v > 0; v = (v - 1) / n) out.insert(0, symbols.get((int) ((v - 1) % n)));
        return out.toString();
    }

    @Nullable
    private String additive(long magnitude) {
        if (magnitude == 0) {
            for (Weighted w : additive) if (w.weight() == 0) return w.symbol();
            return null;
        }
        StringBuilder out = new StringBuilder();
        long left = magnitude;
        // The weights run from the heaviest down, as the rule wrote them
        for (Weighted w : additive) {
            if (w.weight() == 0 || left < w.weight()) continue;
            long count = left / w.weight();
            for (long i = 0; i < count; i++) out.append(w.symbol());
            left -= count * w.weight();
        }
        return left == 0 ? out.toString() : null;
    }
}
