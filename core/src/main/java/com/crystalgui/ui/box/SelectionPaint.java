package com.crystalgui.ui.box;

import com.crystalgui.style.HighlightStyle;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.shadow.Shadow;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

import java.util.Set;

/**
 * The colours an element's selected text is drawn in: its {@code ::selection} rule, or that of what holds it, as a
 * highlight is inherited; else the theme's {@code --text-selection-bg} behind the text's own colour, grey once the focus or the window has left it. On an HTML page,
 * where {@code --page-selection} is {@code on}, it is a browser's blue behind white letters instead.
 *
 * <pre>{@code
 * canvas.fill(x, y, width, height, SelectionPaint.background(element));
 * // then, over the words: the selected letters again, where the rule gives them a look of their own
 * SelectionPaint.Look look = SelectionPaint.look(element);
 * if (look != null) look.paint(canvas, x, y, width, height, zoom, (dx, dy, argb) -> drawWordsIn(argb, dx, dy));
 * }</pre>
 *
 * <pre>{@code
 * .lore::selection { background-color: gold; color: black; text-decoration-line: underline; }
 * }</pre>
 *
 * <p>A {@code text-shadow} here is drawn sharp: its blur is left out.</p>
 */
public final class SelectionPaint {

    /** Where no theme is in reach: a browser's blue, half seen through. */
    private static final int FALLBACK = 0x803390FF;

    /** Chrome's highlight behind white letters: #3367d1 over white, and darker over a darker page. */
    private static final int PAGE = 0xCC0041C6;

    private SelectionPaint() {
    }

    public static int background(UIElement node) {
        Integer rule = find(node, StylePropertyRegistry.BACKGROUND_COLOR);
        if (rule != null) return rule;
        // As in CSS, the two colours come as a pair: a rule giving the letters one has no background unless it says
        if (find(node, StylePropertyRegistry.COLOR) != null) return 0;
        boolean behind = behind(node);
        if (!behind && browsers(node)) return PAGE;
        Integer theme = ColorValue.parseCssColor(node.variable(behind ? "--selection-inactive-bg" : "--text-selection-bg"));
        return theme != null ? theme : FALLBACK;
    }

    /** The words drawn once, {@code dx, dy} from where they are, all in {@code argb}. */
    public interface Letters {
        void draw(float dx, float dy, int argb);
    }

    /**
     * What a {@code ::selection} rule does to the letters themselves.
     *
     * @param color     their colour, the element's own where the rule gives none
     * @param line      the colour of the three lines
     */
    public record Look(int color, ShadowList shadow, boolean underline, boolean overline, boolean through, int line) {

        /** Draws it over the stretch at {@code x, y}; {@code zoom} is the box's. */
        public void paint(CgCanvas canvas, float x, float y, float width, float height, float zoom, Letters letters) {
            canvas.save().clip(x, y, width, height);
            for (int i = shadow.size() - 1; i >= 0; i--) {
                Shadow each = shadow.get(i);
                letters.draw(each.x() * zoom, each.y() * zoom, each.color().resolve(color));
            }
            letters.draw(0f, 0f, color);
            canvas.restore();
            float thick = Math.max(1f, Math.round(zoom));
            if (underline) canvas.fill(x, y + height - 2 * thick, width, thick, line);
            if (overline) canvas.fill(x, y, width, thick, line);
            if (through) canvas.fill(x, y + Math.round(height / 2f), width, thick, line);
        }
    }

    /**
     * The wash over a selected picture: {@link #background}, and where that is opaque, the see-through colour that
     * would look like it over white. Ported from Chromium's {@code Color::BlendWithWhite} (BSD-3-Clause).
     */
    public static int wash(UIElement node) {
        int color = background(node);
        if (color >>> 24 != 0xFF) return color;
        for (int alpha = 153; ; alpha += 17) {
            int red = overWhite(color >>> 16 & 0xFF, alpha);
            int green = overWhite(color >>> 8 & 0xFF, alpha);
            int blue = overWhite(color & 0xFF, alpha);
            if (alpha == 204 || (red | green | blue) >= 0) {
                return alpha << 24 | Math.max(0, red) << 16 | Math.max(0, green) << 8 | Math.max(0, blue);
            }
        }
    }

    // What, at this alpha over white, comes to the component
    private static int overWhite(int component, int alpha) {
        return Math.round((component - (255 - alpha)) * 255f / alpha);
    }

    /** {@code ::selection}'s {@code color}, or 0 for the text's own. */
    public static int color(UIElement node) {
        Integer rule = find(node, StylePropertyRegistry.COLOR);
        return rule == null ? 0 : rule;
    }

    // Grey in a window behind another, which its document can't see for itself, and once the focus has left the view.
    // A field's selection is its own, not the page's
    private static boolean behind(UIElement node) {
        UIDocument document = node.document();
        return document != null && (document.hasState("window-behind")
                || !node.consumesTextInput() && document.selection().isUnfocused());
    }

    /** Whether {@code node} is on a page, highlighted as a browser does it where no rule says otherwise. */
    private static boolean browsers(UIElement node) {
        return "on".equals(node.variable("--page-selection"));
    }

    /** Null where the selected letters are drawn as they were. */
    @Nullable
    public static Look look(UIElement node) {
        Integer color = find(node, StylePropertyRegistry.COLOR);
        if (color == null && !behind(node) && browsers(node) && find(node, StylePropertyRegistry.BACKGROUND_COLOR) == null) {
            color = 0xFFFFFFFF;
        }
        ShadowList shadow = find(node, StylePropertyRegistry.TEXT_SHADOW);
        Set<TextDecorationLine> lines = find(node, StylePropertyRegistry.TEXT_DECORATION_LINE);
        if (color == null && shadow == null && (lines == null || lines.isEmpty())) return null;
        int ink = color != null ? color : node.computedStyle().get(StylePropertyRegistry.COLOR);
        StyleColor decoration = find(node, StylePropertyRegistry.TEXT_DECORATION_COLOR);
        return new Look(ink, shadow != null ? shadow : ShadowList.NONE,
                lines != null && lines.contains(TextDecorationLine.UNDERLINE),
                lines != null && lines.contains(TextDecorationLine.OVERLINE),
                lines != null && lines.contains(TextDecorationLine.LINE_THROUGH),
                decoration != null ? decoration.resolve(ink) : ink);
    }

    @Nullable
    private static <T> T find(UIElement node, StyleProperty<T> property) {
        UIDocument document = node.document();
        if (document == null) return null;
        for (UIElement at = node; at != null; at = at.composedParent()) {
            T found = document.styles().highlightStyle(at, "selection").get(property, null);
            if (found != null) return found;
        }
        return null;
    }
}
