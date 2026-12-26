package com.crystalgui.ui.box;

import com.crystalgraphics.api.font.CgFontMetrics;
import com.crystalgui.render.text.ElementFont;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.grid.GridValue;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.property.visual.text.RubyAlign;
import com.crystalgui.style.property.visual.text.RubyPosition;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.tree.TaffyTree;

/**
 * {@code display: ruby}: a grid of columns in two rows, each {@code display: ruby-text} child in the annotation row over
 * the children before it, back to the last annotation. A line holds the whole ruby as one box, so it never breaks
 * inside one.
 */
final class RubyLayout {

    private RubyLayout() {
    }

    private static InlineDisplay displayOf(Box box) {
        return box.node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY);
    }

    /** After {@code box}'s style was applied: places the ruby it is, or the one it is in. */
    static void styled(TaffyTree taffy, Box box) {
        if (displayOf(box) == InlineDisplay.RUBY) place(taffy, box);
        Box host = box.host();
        if (host != null && displayOf(host) == InlineDisplay.RUBY) place(taffy, host);
    }

    private static void place(TaffyTree taffy, Box ruby) {
        ComputedStyle style = ruby.node.computedStyle();
        ruby.bridge.setDisplay(TaffyDisplay.GRID);
        // Under space-around and space-between every child takes the column's width, and its text spreads across it
        ruby.bridge.setJustifyItems(switch (style.get(StylePropertyRegistry.RUBY_ALIGN)) {
            case START -> AlignItems.FLEX_START;
            case CENTER -> AlignItems.CENTER;
            case SPACE_AROUND, SPACE_BETWEEN -> AlignItems.STRETCH;
        });
        float half = halfLeading(ruby) * ruby.zoom;
        // The next free column, and the first one with no annotation over it yet
        int column = 1, open = 1;
        for (int i = 0; i < ruby.hosted.size(); i++) {
            Box child = ruby.hosted.get(i);
            ComputedStyle own = child.node.computedStyle();
            if (own.get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) continue;
            boolean annotation = displayOf(child) == InlineDisplay.RUBY_TEXT;
            // Read from the annotation, which inherits the ruby's
            boolean under = (annotation ? own : style).get(StylePropertyRegistry.RUBY_POSITION) == RubyPosition.UNDER;
            int from = column, to = column + 1;
            if (annotation) {
                if (open < column) {
                    from = open;
                    to = column;
                } else {
                    column++;
                }
                open = column;
            } else {
                column++;
            }
            if (annotation) {
                // Over the base's glyphs, not over its line: into the half-leading a tall line-height leaves
                LengthPercentageAuto into = LengthPercentageAuto.length(-half);
                if (under) child.bridge.setMarginTop(into);
                else child.bridge.setMarginBottom(into);
                child.bridge.setAlignSelf(under ? AlignItems.FLEX_START : AlignItems.FLEX_END);
            }
            child.bridge.setGridColumn(GridValue.parse(from + " / " + to));
            child.bridge.setGridRow(GridValue.parse(annotation != under ? "1" : "2"));
            taffy.markDirty(child.taffyId);
        }
        taffy.markDirty(ruby.taffyId);
    }

    /** What {@code line-height} leaves above and below the base's font, in CSS pixels; 0 when it is {@code normal}. */
    private static float halfLeading(Box ruby) {
        float line = InlineLayout.lineHeight(ruby.node);
        if (line <= 0f) return 0f;
        CgFontMetrics font = new ElementFont().family(ruby.node).getLayoutMetrics();
        return Math.max(0f, (line - font.getAscender() - font.getDescender()) / 2f);
    }
}
