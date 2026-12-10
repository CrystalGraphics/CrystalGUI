package com.crystalgui.style.property.visual.column;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CSS {@code columns} (a width, a count, or both) and {@code column-rule} (a width, a style and a colour, in any
 * order).
 *
 * <pre>{@code
 * columns: 120px 3;
 * column-rule: 2px dashed #8a6a3a;
 * }</pre>
 */
public final class ColumnShorthands {

    private ColumnShorthands() {
    }

    public static final Shorthand COLUMNS = new Shorthand() {
        @Override
        public String name() {
            return "columns";
        }

        @Override
        public List<StyleProperty<?>> longhands() {
            return List.of(StylePropertyRegistry.COLUMN_WIDTH, StylePropertyRegistry.COLUMN_COUNT);
        }

        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            String width = null, count = null;
            List<String> words = CssParsingUtil.splitTopLevelSpaces(value.trim().toLowerCase(Locale.ROOT));
            if (words.isEmpty() || words.size() > 2) return false;
            for (String word : words) {
                if (word.equals("auto")) continue;
                if (word.matches("[0-9]+") && count == null) count = word;
                else if (width == null && CssLength.parse(word) != null) width = word;
                else return false;
            }
            return add(out, important, StylePropertyRegistry.COLUMN_WIDTH, width == null ? "auto" : width,
                    StylePropertyRegistry.COLUMN_COUNT, count == null ? "auto" : count);
        }
    };

    public static final Shorthand RULE = new Shorthand() {
        @Override
        public String name() {
            return "column-rule";
        }

        @Override
        public List<StyleProperty<?>> longhands() {
            return List.of(StylePropertyRegistry.COLUMN_RULE_WIDTH, StylePropertyRegistry.COLUMN_RULE_STYLE,
                    StylePropertyRegistry.COLUMN_RULE_COLOR);
        }

        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            String width = null, style = null, color = null;
            for (String word : CssParsingUtil.splitTopLevelSpaces(value.trim())) {
                if (style == null && StylePropertyRegistry.COLUMN_RULE_STYLE.valueParser.parse(word).compute() != null) {
                    style = word;
                } else if (width == null && StylePropertyRegistry.COLUMN_RULE_WIDTH.valueParser.parse(word).compute() != null) {
                    width = word;
                } else if (color == null) {
                    color = word;
                } else {
                    return false;
                }
            }
            List<StyleRule.Declaration> made = new ArrayList<>(3);
            made.add(Shorthand.declaration(StylePropertyRegistry.COLUMN_RULE_WIDTH, width == null ? "medium" : width, important));
            made.add(Shorthand.declaration(StylePropertyRegistry.COLUMN_RULE_STYLE, style == null ? "none" : style, important));
            made.add(Shorthand.declaration(StylePropertyRegistry.COLUMN_RULE_COLOR, color == null ? "currentcolor" : color, important));
            for (StyleRule.Declaration each : made) if (each.value().compute() == null) return false;
            out.addAll(made);
            return true;
        }
    };

    private static boolean add(List<StyleRule.Declaration> out, boolean important, StyleProperty<?> first, String a,
                               StyleProperty<?> second, String b) {
        StyleRule.Declaration one = Shorthand.declaration(first, a, important);
        StyleRule.Declaration two = Shorthand.declaration(second, b, important);
        if (one.value().compute() == null && !a.equals("auto") || two.value().compute() == null) return false;
        out.add(one);
        out.add(two);
        return true;
    }
}
