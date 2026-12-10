package com.crystalgui.style.property;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A two-part shorthand: {@code first [second]}.
 *
 * <pre>
 *   padding-inline: 4px 8px;           left, right
 *   overflow: hidden auto;             overflow-x, overflow-y
 *   border-top-left-radius: 4px 8px;   horizontal, vertical radius
 *   text-offset: 0 1px;                x, y
 * </pre>
 *
 * @param oneValue what a single value gives {@code second}: null repeats the first value
 *                 ({@code overflow: hidden} is hidden on both axes), otherwise this raw value
 *                 ({@code text-offset: 2px} is {@code 2px 0})
 */
public record PairShorthand(String name, StyleProperty<?> first, StyleProperty<?> second,
                            @Nullable String oneValue) implements Shorthand {

    /** A pair where one value sets both. */
    public PairShorthand(String name, StyleProperty<?> first, StyleProperty<?> second) {
        this(name, first, second, null);
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(first, second);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> v = grouped(CssParsingUtil.splitTopLevelSpaces(value));
        if (v.isEmpty() || v.size() > 2) return false;
        String b = v.size() == 2 ? v.get(1) : oneValue != null ? oneValue : v.get(0);
        StyleRule.Declaration one = Shorthand.declaration(first, v.get(0), important);
        StyleRule.Declaration two = Shorthand.declaration(second, b, important);
        // `place-content: baseline` lines up the one axis that has baselines, and starts the other
        if (v.size() == 1 && b.endsWith("baseline") && two.value().compute() == null) {
            two = Shorthand.declaration(second, "start", important);
        }
        // As CSS: a part either side refuses refuses the whole
        if (one.value().compute() == null || two.value().compute() == null) return false;
        out.add(one);
        out.add(two);
        return true;
    }

    private static boolean side(String word) {
        return word.equalsIgnoreCase("left") || word.equalsIgnoreCase("right") || word.equalsIgnoreCase("center");
    }

    /** {@code safe center} and {@code last baseline} are one value each, as {@code place-content} writes them. */
    private static List<String> grouped(List<String> words) {
        List<String> out = new ArrayList<>(words.size());
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i);
            boolean prefix = word.equalsIgnoreCase("safe") || word.equalsIgnoreCase("unsafe")
                    || word.equalsIgnoreCase("first") || word.equalsIgnoreCase("last");
            String next = i + 1 < words.size() ? words.get(i + 1) : "";
            boolean pair = prefix || word.equalsIgnoreCase("legacy") && side(next) || side(word) && next.equalsIgnoreCase("legacy");
            out.add(pair && !next.isEmpty() ? word + " " + words.get(++i) : word);
        }
        return out;
    }
}
