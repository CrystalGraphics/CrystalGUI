package com.crystalgui.style.property.visual.rule;

import java.util.StringJoiner;
import java.util.function.BinaryOperator;
import com.crystalgui.style.CssParsingUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * The value of a gap decoration's width, style or colour (and of its inset lists): a comma-separated list whose entries
 * are one value each or a {@code repeat()} of several, one of which may repeat for as many gaps as are left.
 *
 * <pre>{@code
 * column-rule-width: 1px, 3px, 1px;                         // the first three gaps, then again from the first
 * column-rule-color: gold, repeat(2, red, blue), green;     // gold red blue red blue green
 * column-rule-style: solid, repeat(auto, dashed, dotted);   // solid, then dashed dotted until the gaps run out
 * }</pre>
 *
 * <p>{@link #at} answers for gap number {@code i} of {@code gaps}: the list is laid out once for that many gaps, and a
 * layout shorter than the gaps repeats from its start. Two {@code repeat(auto, ...)} in one list are invalid.</p>
 *
 * @param <T> what one entry is: a length, a line style, a colour
 */
public final class RuleList<T> {

    /** An entry's repeat count when it is {@code auto}. */
    public static final int AUTO = -1;

    /** {@code values}, {@code count} times: {@code 1} for a lone value, {@link #AUTO} for {@code repeat(auto, ...)}. */
    public record Item<T>(int count, List<T> values, boolean repeated) {
    }

    private final List<Item<T>> items;
    /** Null on a blended list until it is asked for. */
    private String text;
    private Function<T, String> writer;
    private final boolean hasAuto;

    private RuleList(List<Item<T>> items, String text, boolean hasAuto) {
        this.items = items;
        this.text = text;
        this.hasAuto = hasAuto;
    }

    /** A list of one value, for a longhand's initial value. */
    public static <T> RuleList<T> of(T value, String text) {
        return new RuleList<>(List.of(new Item<>(1, List.of(value), false)), text, false);
    }

    /**
     * {@code raw} read with {@code one} for each entry, or null where it is not a list: an entry {@code one} refuses
     * (it answers null), a count under 1, an empty {@code repeat()}, or more than one {@code repeat(auto, ...)}.
     */
    public static <T> RuleList<T> parse(String raw, Function<String, T> one) {
        if (raw == null || raw.isBlank()) return null;
        List<Item<T>> items = new ArrayList<>();
        boolean auto = false;
        // A comma inside repeat(...) belongs to it: splitTopLevelCommas keeps each repeat whole
        for (String entry : CssParsingUtil.splitTopLevelCommas(raw.trim())) {
            String e = entry.trim();
            if (e.isEmpty()) return null;
            if (e.toLowerCase(Locale.ROOT).startsWith("repeat(") && e.endsWith(")")) {
                List<String> parts = CssParsingUtil.splitTopLevelCommas(e.substring(7, e.length() - 1));
                if (parts.size() < 2) return null;
                String head = parts.get(0).trim().toLowerCase(Locale.ROOT);
                int count;
                if (head.equals("auto")) {
                    if (auto) return null;
                    auto = true;
                    count = AUTO;
                } else {
                    if (!head.matches("[+]?[0-9]+")) return null;
                    try {
                        count = Integer.parseInt(head.replace("+", ""));
                    } catch (NumberFormatException tooBig) {
                        return null;
                    }
                    if (count < 1) return null;
                }
                List<T> values = new ArrayList<>();
                for (int i = 1; i < parts.size(); i++) {
                    T value = one.apply(parts.get(i).trim());
                    if (value == null) return null;
                    values.add(value);
                }
                items.add(new Item<>(count, List.copyOf(values), true));
            } else {
                T value = one.apply(e);
                if (value == null) return null;
                items.add(new Item<>(1, List.of(value), false));
            }
        }
        return new RuleList<>(List.copyOf(items), raw.trim(), auto);
    }

    /**
     * Between two lists, as CSS blends them: numbered repeats written out, values paired by cycling the shorter run, and
     * {@code repeat(auto, ...)} paired with its like between runs of the same length. Null where the two have nothing
     * between them: {@code one} returns null for such a pair.
     */
    static <T> RuleList<T> blend(RuleList<T> from, RuleList<T> to, BinaryOperator<T> one, Function<T, String> writer) {
        List<List<T>> a = from.runs(), b = to.runs();
        if (a == null || b == null || a.get(1).isEmpty() != b.get(1).isEmpty()) return null;
        boolean auto = !a.get(1).isEmpty();
        List<Item<T>> items = new ArrayList<>();
        for (int run = 0; run < 3; run++) {
            List<T> x = a.get(run), y = b.get(run);
            // Either side of an auto repeat the two must agree on how many there are
            if (auto && run != 1 && x.size() != y.size()) return null;
            // With no auto repeat everything is the first run
            if (x.isEmpty() || y.isEmpty()) continue;
            int count = x.size(), rest = y.size();
            while (rest != 0) {
                int next = count % rest;
                count = rest;
                rest = next;
            }
            count = x.size() / count * y.size();
            if (count > MOST) return null;
            List<T> mixed = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                T value = one.apply(x.get(i % x.size()), y.get(i % y.size()));
                if (value == null) return null;
                mixed.add(value);
            }
            if (run == 1) items.add(new Item<>(AUTO, List.copyOf(mixed), true));
            else for (T value : mixed) items.add(new Item<>(1, List.of(value), false));
        }
        RuleList<T> blended = new RuleList<>(List.copyOf(items), null, auto);
        blended.writer = writer;
        return blended;
    }

    /** More values than any container has gaps for, past which a list is not written out. */
    private static final int MOST = 1000;

    /** The values before the auto repeat, those it repeats, and those after; null past {@link #MOST}. */
    private List<List<T>> runs() {
        List<T> before = new ArrayList<>(), repeated = new ArrayList<>(), after = new ArrayList<>();
        for (Item<T> item : items) {
            if (item.count() == AUTO) {
                repeated.addAll(item.values());
                continue;
            }
            List<T> into = repeated.isEmpty() ? before : after;
            if ((long) item.count() * item.values().size() > MOST - into.size()) return null;
            for (int i = 0; i < item.count(); i++) into.addAll(item.values());
        }
        return List.of(before, repeated, after);
    }

    public List<Item<T>> items() {
        return items;
    }

    /** The first entry's first value, for what asks one answer of the list. */
    public T first() {
        return items.get(0).values().get(0);
    }

    /** Gap {@code index} of {@code gaps}: the list laid out for that many, repeating from its start when short. */
    public T at(int index, int gaps) {
        int fixed = 0;
        int autoSize = 0;
        for (Item<T> item : items) {
            if (item.count() == AUTO) autoSize = item.values().size();
            else fixed += item.count() * item.values().size();
        }
        // repeat(auto) fills the gaps the other entries leave, and runs at least once
        int autoRuns = autoSize == 0 ? 0 : Math.max(1, (gaps - fixed) / autoSize);
        int total = fixed + autoRuns * autoSize;
        int at = Math.floorMod(index, total);
        for (Item<T> item : items) {
            int runs = item.count() == AUTO ? autoRuns : item.count();
            int span = runs * item.values().size();
            if (at < span) return item.values().get(at % item.values().size());
            at -= span;
        }
        return first();
    }

    public boolean hasAuto() {
        return hasAuto;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof RuleList<?> list)) return false;
        // Two blends are told apart by their values, so that a frame writes no text
        if (text == null && list.text == null) return items.equals(list.items);
        return toString().equals(list.toString());
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }

    @Override
    public String toString() {
        if (text == null) {
            StringJoiner out = new StringJoiner(", ");
            for (Item<T> item : items) {
                StringJoiner values = new StringJoiner(", ");
                for (T value : item.values()) values.add(writer.apply(value));
                out.add(item.count() == AUTO ? "repeat(auto, " + values + ")" : values.toString());
            }
            text = out.toString();
        }
        return text;
    }
}
