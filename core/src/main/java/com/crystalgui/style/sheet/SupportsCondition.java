package com.crystalgui.style.sheet;

import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.sheet.syntax.CssSyntax;

import java.util.ArrayList;
import java.util.List;

/**
 * An {@code @supports} condition, answered once as the sheet is read: whether this engine takes a declaration or a
 * selector, joined by {@code not}, {@code and} and {@code or}.
 *
 * <pre>{@code
 * @supports (backdrop-filter: blur(4px)) and selector(:has(*)) { ... }
 * }</pre>
 *
 * <p>A condition that can't be read is false, as CSS has it.</p>
 */
public final class SupportsCondition {

    private SupportsCondition() {
    }

    public static boolean holds(String condition) {
        String text = condition.trim();
        List<String> parts = new ArrayList<>();
        String joined = null;
        boolean negate = false;
        int at = 0;
        while (at < text.length()) {
            char c = text.charAt(at);
            if (Character.isWhitespace(c)) {
                at++;
                continue;
            }
            int open = text.indexOf('(', at);
            if (open < 0) return false;
            String word = text.substring(at, open).trim().toLowerCase(java.util.Locale.ROOT);
            int depth = 0, close = open;
            for (; close < text.length(); close++) {
                if (text.charAt(close) == '(') depth++;
                else if (text.charAt(close) == ')' && --depth == 0) break;
            }
            if (close == text.length()) return false;
            String inside = text.substring(open + 1, close);
            at = close + 1;
            if (word.equals("not")) {
                if (!parts.isEmpty() || negate) return false;
                negate = true;
                word = "";
            } else if (word.equals("and") || word.equals("or")) {
                if (parts.isEmpty() || joined != null && !joined.equals(word)) return false;
                joined = word;
                word = "";
            } else if (word.startsWith("and ") || word.startsWith("or ")) {
                return false;
            }
            boolean value;
            if (word.equals("selector")) value = selects(inside);
            else if (!word.isEmpty()) return false;
            else value = inside.trim().startsWith("(") || inside.trim().startsWith("not ") ? holds(inside) : declares(inside);
            parts.add(value ? "1" : "0");
        }
        if (parts.isEmpty()) return false;
        boolean result = "or".equals(joined) ? parts.contains("1") : !parts.contains("0");
        return negate != result;
    }

    private static boolean selects(String selector) {
        try {
            Selector.parse(selector.trim());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean declares(String declaration) {
        List<CssSyntax.Declaration> read = CssSyntax.declarations(declaration);
        if (read.size() != 1) return false;
        CssSyntax.Declaration one = read.get(0);
        if (one.isCustom()) return true;
        if (one.name().equalsIgnoreCase(AccentColor.NAME)) {
            return AccentColor.declare(one, SourcePlace.INLINE, new ArrayList<>());
        }
        boolean wide = CssWide.of(one.value()) != null;
        Shorthand shorthand = Shorthands.byName(one.name());
        if (shorthand != null) {
            if (wide) return true;
            List<StyleRule.Declaration> out = new ArrayList<>();
            if (!shorthand.expand(out, one.value(), false)) return false;
            return out.stream().allMatch(each -> each.value().compute() != null);
        }
        StyleProperty<?> property = StylePropertyRegistry.byName(one.name());
        if (property == null || property.getAuthoredThrough() != null) return false;
        if (wide) return true;
        StyleValue<?> value = property.valueParser.parse(one.value());
        return value.compute() != null;
    }
}
