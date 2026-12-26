package com.crystalgui.style.property.visual.column;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CSS {@code columns}: a width, a count, or both, and a height after a slash.
 *
 * <pre>{@code
 * columns: 120px 3;
 * columns: 3 / 200px;    // column-height, which is kept and draws nothing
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
            return List.of(StylePropertyRegistry.COLUMN_WIDTH, StylePropertyRegistry.COLUMN_COUNT, WebCompat.COLUMN_HEIGHT);
        }

        @Override
        public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
            String text = value.trim().toLowerCase(Locale.ROOT), height = "auto";
            int slash = -1;
            for (int i = 0, depth = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '(') depth++;
                else if (c == ')') depth--;
                else if (c == '/' && depth == 0) slash = i;
            }
            if (slash >= 0) {
                height = text.substring(slash + 1).trim();
                text = text.substring(0, slash).trim();
            }
            String width = null, count = null;
            List<String> words = CssParsingUtil.splitTopLevelSpaces(text);
            if (words.isEmpty() || words.size() > 2 || height.isEmpty()) return false;
            for (String word : words) {
                if (word.equals("auto")) continue;
                if (word.matches("0*[1-9][0-9]*") && count == null) count = word;
                else if (width == null && CssLength.parse(word) != null) width = word;
                else return false;
            }
            StyleRule.Declaration[] read = {
                    Shorthand.declaration(StylePropertyRegistry.COLUMN_WIDTH, width == null ? "auto" : width, important),
                    Shorthand.declaration(StylePropertyRegistry.COLUMN_COUNT, count == null ? "auto" : count, important),
                    Shorthand.declaration(WebCompat.COLUMN_HEIGHT, height, important)};
            for (StyleRule.Declaration each : read) {
                if (each.value().compute() == null) return false;
            }
            out.addAll(List.of(read));
            return true;
        }
    };
}
