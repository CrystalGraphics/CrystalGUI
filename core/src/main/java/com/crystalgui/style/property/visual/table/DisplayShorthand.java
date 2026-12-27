package com.crystalgui.style.property.visual.table;

import javax.annotation.Nullable;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code display}, which the table values give a second meaning: how it is laid out, and what part of a table it
 * is.
 *
 * <pre>{@code
 * .scores      { display: table; }
 * .scores .row { display: table-row; }
 * .scores text { display: table-cell; }
 * }</pre>
 *
 * <p>{@code table-column} and {@code table-column-group} show nothing: they have a box for their width and, in the web
 * layout, their place.</p>
 */
public final class DisplayShorthand implements Shorthand {

    @Override
    public String name() {
        return "display";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(LayoutProperties.DISPLAY, StylePropertyRegistry.TABLE_DISPLAY, GridLanes.DISPLAY,
                StylePropertyRegistry.INLINE_DISPLAY, LayoutProperties.FLOW_DISPLAY);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String written = value.trim().toLowerCase(Locale.ROOT);
        boolean contents = written.equals("contents");
        String keyword = contents ? "block" : keyword(written);
        if (keyword == null) return false;
        String display = keyword;
        String part = switch (display) {
            case "table" -> "table";
            case "inline-table" -> "inline-table";
            case "table-row" -> "row";
            case "table-row-group" -> "row-group";
            case "table-header-group" -> "header-group";
            case "table-footer-group" -> "footer-group";
            case "table-cell" -> "cell";
            case "table-caption" -> "caption";
            case "table-column", "table-column-group" -> "column";
            default -> "none";
        };
        String lanes = switch (display) {
            case "grid-lanes" -> "lanes";
            case "inline-grid-lanes" -> "inline-lanes";
            default -> "none";
        };
        InlineDisplay level = switch (display) {
            case "inline" -> InlineDisplay.INLINE;
            case "inline-block", "inline-flex", "inline-grid" -> InlineDisplay.INLINE_BLOCK;
            case "list-item" -> InlineDisplay.LIST_ITEM;
            case "ruby" -> InlineDisplay.RUBY;
            case "ruby-text" -> InlineDisplay.RUBY_TEXT;
            default -> InlineDisplay.NONE;
        };
        if (!part.equals("none")) display = "flex";
        else if (!lanes.equals("none")) display = "grid";
        else display = keyword;
        if (level != InlineDisplay.NONE) {
            display = switch (display) {
                case "inline-flex" -> "flex";
                case "inline-grid" -> "grid";
                default -> "block";
            };
        }
        StyleRule.Declaration laid = Shorthand.declaration(LayoutProperties.DISPLAY, display, important);
        if (laid.value().compute() == null) return false;
        out.add(laid);
        out.add(Shorthand.declaration(StylePropertyRegistry.TABLE_DISPLAY, part, important));
        out.add(Shorthand.declaration(GridLanes.DISPLAY, lanes, important));
        out.add(Shorthand.declaration(StylePropertyRegistry.INLINE_DISPLAY, level.name().toLowerCase(Locale.ROOT).replace('_', '-'),
                important));
        out.add(Shorthand.declaration(LayoutProperties.FLOW_DISPLAY,
                contents ? "contents" : keyword.equals("flow-root") ? "flow-root" : "none", important));
        return true;
    }

    /**
     * The one keyword a value of several words means, such as {@code inline-flex} for {@code inline flex}; a single
     * keyword as it is, and null where the words don't go together. {@code list-item} stays one whatever it is beside,
     * and a {@code block ruby} is a ruby.
     */
    @Nullable
    private static String keyword(String written) {
        String[] words = written.split("\\s+");
        if (words.length == 1) return written.equals("flow") ? "block" : written;
        String outside = null, inside = null;
        boolean item = false;
        for (String word : words) {
            switch (word) {
                case "block", "inline" -> {
                    if (outside != null) return null;
                    outside = word;
                }
                case "flow", "flow-root", "flex", "grid", "table", "ruby" -> {
                    if (inside != null) return null;
                    inside = word;
                }
                case "list-item" -> {
                    if (item) return null;
                    item = true;
                }
                default -> {
                    return null;
                }
            }
        }
        if (item) return inside == null || inside.startsWith("flow") ? "list-item" : null;
        if (inside == null) return null;
        if (inside.equals("ruby")) return "ruby";
        boolean inline = "inline".equals(outside);
        return switch (inside) {
            case "flow" -> inline ? "inline" : "block";
            case "flow-root" -> inline ? "inline-block" : "flow-root";
            default -> inline ? "inline-" + inside : inside;
        };
    }
}
