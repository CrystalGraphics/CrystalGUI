package com.crystalgui.style.property.visual.rule;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Every shorthand of gap decorations: {@code rule}, {@code column-rule}, {@code row-rule}, the {@code rule-*} that set
 * both directions, and the inset family.
 *
 * <pre>{@code
 * column-rule: 2px solid gold;                              // width, style and colour, any order
 * column-rule: repeat(2, 1px solid red, 2px dashed green);  // lists, as the longhands take them
 * rule-inset: 4px 8px / overlap-join;                       // cap start and end, then junction start and end
 * rule: 1px dotted gray;                                    // both directions
 * }</pre>
 */
public final class GapShorthands {

    private GapShorthands() {
    }

    /** A shorthand whose value {@code map} spreads over its longhands in order; null from it refuses the value. */
    private record Spread(String name, List<StyleProperty<?>> longhands, Function<String, List<String>> map)
            implements Shorthand {
        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            List<String> parts = map.apply(value.trim());
            if (parts == null || parts.size() != longhands.size()) return false;
            List<StyleRule.Declaration> made = new ArrayList<>(parts.size());
            for (int i = 0; i < parts.size(); i++) {
                StyleRule.Declaration each = Shorthand.declaration(longhands.get(i), parts.get(i), important);
                if (each.value().compute() == null) return false;
                made.add(each);
            }
            out.addAll(made);
            return true;
        }
    }

    public static final List<Shorthand> ALL = build();

    private static List<Shorthand> build() {
        List<Shorthand> all = new ArrayList<>();
        GapDecoration.Axis c = GapDecoration.COLUMN, r = GapDecoration.ROW;
        for (GapDecoration.Axis axis : List.of(c, r)) {
            String p = axis == c ? "column-rule" : "row-rule";
            all.add(new Spread(p, List.of(axis.width, axis.style, axis.color), GapShorthands::rules));
            all.add(new Spread(p + "-inset", insets(axis), GapShorthands::insets));
            all.add(new Spread(p + "-inset-cap", List.of(axis.capStart, axis.capEnd), GapShorthands::pair));
            all.add(new Spread(p + "-inset-junction", List.of(axis.junctionStart, axis.junctionEnd), GapShorthands::pair));
            all.add(new Spread(p + "-inset-start", List.of(axis.capStart, axis.junctionStart), GapShorthands::same));
            all.add(new Spread(p + "-inset-end", List.of(axis.capEnd, axis.junctionEnd), GapShorthands::same));
        }
        all.add(new Spread("rule", List.of(c.width, c.style, c.color, r.width, r.style, r.color), v -> both(rules(v))));
        all.add(new Spread("rule-width", List.of(c.width, r.width), GapShorthands::same));
        all.add(new Spread("rule-style", List.of(c.style, r.style), GapShorthands::same));
        all.add(new Spread("rule-color", List.of(c.color, r.color), GapShorthands::same));
        all.add(new Spread("rule-break", List.of(c.ruleBreak, r.ruleBreak), GapShorthands::same));
        all.add(new Spread("rule-visibility-items", List.of(c.visibility, r.visibility), GapShorthands::same));
        all.add(new Spread("rule-inset", both(insets(c), insets(r)), v -> both(insets(v))));
        all.add(new Spread("rule-inset-cap", List.of(c.capStart, c.capEnd, r.capStart, r.capEnd), v -> both(pair(v))));
        all.add(new Spread("rule-inset-junction", List.of(c.junctionStart, c.junctionEnd, r.junctionStart, r.junctionEnd),
                v -> both(pair(v))));
        all.add(new Spread("rule-inset-start", List.of(c.capStart, c.junctionStart, r.capStart, r.junctionStart),
                v -> both(same(v))));
        all.add(new Spread("rule-inset-end", List.of(c.capEnd, c.junctionEnd, r.capEnd, r.junctionEnd), v -> both(same(v))));
        return List.copyOf(all);
    }

    private static List<StyleProperty<?>> insets(GapDecoration.Axis a) {
        return List.of(a.capStart, a.capEnd, a.junctionStart, a.junctionEnd);
    }

    @SafeVarargs
    private static <T> List<T> both(List<T>... lists) {
        List<T> out = new ArrayList<>();
        for (List<T> l : lists) if (l != null) out.addAll(l);
        return out;
    }

    private static List<String> both(List<String> one) {
        if (one == null) return null;
        List<String> out = new ArrayList<>(one);
        out.addAll(one);
        return out;
    }

    /** One value for both longhands. */
    private static List<String> same(String v) {
        return List.of(v, v);
    }

    /** {@code a [b]}: a start and an end, the end the start when alone. */
    private static List<String> pair(String v) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(v);
        if (words.isEmpty() || words.size() > 2) return null;
        return List.of(words.get(0), words.get(words.size() - 1));
    }

    /** {@code cap [/ junction]}: four insets, the junction's the cap's when left out. */
    private static List<String> insets(String v) {
        int slash = v.indexOf('/');
        List<String> cap = pair(slash < 0 ? v : v.substring(0, slash));
        List<String> junction = slash < 0 ? cap : pair(v.substring(slash + 1));
        if (cap == null || junction == null) return null;
        return List.of(cap.get(0), cap.get(1), junction.get(0), junction.get(1));
    }

    /**
     * {@code <gap-rule-list>}: width, style and colour as three lists of the same shape, a part left out at its
     * initial value. {@code repeat(2, 1px solid red, thin dashed)} keeps its repeat in each.
     */
    private static List<String> rules(String v) {
        StringBuilder width = new StringBuilder(), style = new StringBuilder(), color = new StringBuilder();
        for (String entry : CssParsingUtil.splitTopLevelCommas(v)) {
            String e = entry.trim();
            if (width.length() > 0) {
                width.append(", ");
                style.append(", ");
                color.append(", ");
            }
            if (e.toLowerCase(Locale.ROOT).startsWith("repeat(") && e.endsWith(")")) {
                List<String> parts = CssParsingUtil.splitTopLevelCommas(e.substring(7, e.length() - 1));
                if (parts.size() < 2) return null;
                String head = parts.get(0).trim();
                width.append("repeat(").append(head);
                style.append("repeat(").append(head);
                color.append("repeat(").append(head);
                for (int i = 1; i < parts.size(); i++) {
                    String[] one = oneRule(parts.get(i));
                    if (one == null) return null;
                    width.append(", ").append(one[0]);
                    style.append(", ").append(one[1]);
                    color.append(", ").append(one[2]);
                }
                width.append(')');
                style.append(')');
                color.append(')');
            } else {
                String[] one = oneRule(e);
                if (one == null) return null;
                width.append(one[0]);
                style.append(one[1]);
                color.append(one[2]);
            }
        }
        return List.of(width.toString(), style.toString(), color.toString());
    }

    /** {@code <line-width> || <line-style> || <color>}, each at most once. */
    private static String[] oneRule(String raw) {
        String width = null, style = null, color = null;
        for (String word : CssParsingUtil.splitTopLevelSpaces(raw.trim())) {
            if (width == null && GapDecoration.oneWidth(word) != null) width = word;
            else if (style == null && GapDecoration.oneStyle(word) != null) style = word;
            else if (color == null && GapDecoration.oneColor(word) != null) color = word;
            else return null;
        }
        if (width == null && style == null && color == null) return null;
        return new String[] {width == null ? "medium" : width, style == null ? "none" : style,
                color == null ? "currentcolor" : color};
    }
}
