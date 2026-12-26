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
 * CSS {@code columns}: a width, a count, or both.
 *
 * <pre>{@code
 * columns: 120px 3;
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
                if (word.matches("0*[1-9][0-9]*") && count == null) count = word;
                else if (width == null && CssLength.parse(word) != null) width = word;
                else return false;
            }
            return add(out, important, StylePropertyRegistry.COLUMN_WIDTH, width == null ? "auto" : width,
                    StylePropertyRegistry.COLUMN_COUNT, count == null ? "auto" : count);
        }
    };

    private static boolean add(List<StyleRule.Declaration> out, boolean important, StyleProperty<?> first, String a,
                               StyleProperty<?> second, String b) {
        StyleRule.Declaration one = Shorthand.declaration(first, a, important);
        StyleRule.Declaration two = Shorthand.declaration(second, b, important);
        if (one.value().compute() == null || two.value().compute() == null) return false;
        out.add(one);
        out.add(two);
        return true;
    }
}
