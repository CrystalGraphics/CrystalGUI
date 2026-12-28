package com.crystalgui.ui.box;

import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * The colours an element's selected text is drawn in: its {@code ::selection} rule, or that of what holds it, as a
 * highlight is inherited; else the theme's {@code --text-selection-bg} behind the text's own colour.
 *
 * <pre>{@code
 * canvas.fill(x, y, width, height, SelectionPaint.background(element));
 * int ink = SelectionPaint.color(element);   // 0: the text keeps its own
 * }</pre>
 *
 * <pre>{@code
 * .lore::selection { background-color: gold; color: black; }
 * }</pre>
 */
public final class SelectionPaint {

    /** Where no theme is in reach: a browser's blue, half seen through. */
    private static final int FALLBACK = 0x803390FF;

    private SelectionPaint() {
    }

    public static int background(UIElement node) {
        Integer rule = find(node, true);
        if (rule != null) return rule;
        UIDocument document = node.document();
        // A page whose window is behind another is grey: its document can't see the window that holds it
        boolean behind = document != null && document.hasState("window-behind");
        Integer theme = ColorValue.parseCssColor(node.variable(behind ? "--selection-inactive-bg" : "--text-selection-bg"));
        return theme != null ? theme : FALLBACK;
    }

    /** {@code ::selection}'s {@code color}, or 0 for the text's own. */
    public static int color(UIElement node) {
        Integer rule = find(node, false);
        return rule == null ? 0 : rule;
    }

    private static Integer find(UIElement node, boolean background) {
        UIDocument document = node.document();
        if (document == null) return null;
        for (UIElement at = node; at != null; at = at.composedParent()) {
            HighlightStyle style = document.styles().highlightStyle(at, "selection");
            Integer found = style.get(background ? StylePropertyRegistry.BACKGROUND_COLOR : StylePropertyRegistry.COLOR, null);
            if (found != null) return found;
        }
        return null;
    }
}
