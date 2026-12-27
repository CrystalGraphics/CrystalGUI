package com.crystalgui.ui.box;

import com.crystalgraphics.api.font.CgFontMetrics;
import com.crystalgui.render.text.ElementFont;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.grid.GridValue;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.property.visual.text.RubyAlign;
import com.crystalgui.style.property.visual.text.RubyOverhang;
import com.crystalgui.style.property.visual.text.RubyPosition;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.AvailableSpace;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.FlexWrap;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.style.TaffyStyle;
import dev.vfyjxf.taffy.tree.NodeId;
import dev.vfyjxf.taffy.tree.TaffyTree;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code display: ruby}: columns, each the children up to and including a {@code display: ruby-text} one, the
 * annotation over the rest. Each column is a grid node of its own, which a line holds as one item, so a line breaks
 * between columns and a base too long for one wraps inside its column. Outside a line the columns are a wrapping row.
 */
final class RubyLayout {

    /**
     * One column: its node in the layout engine, the boxes under it, and in {@code baseWidth} how wide its bases are
     * alone, in device pixels.
     */
    record Column(NodeId node, List<Box> boxes, float[] baseWidth) {
    }

    private static final NodeId[] NONE = new NodeId[0];

    private RubyLayout() {
    }

    private static InlineDisplay displayOf(Box box) {
        return box.node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY);
    }

    static boolean is(Box box) {
        return displayOf(box) == InlineDisplay.RUBY;
    }

    /** After {@code box}'s style was applied: places the ruby it is, or the one it is in. */
    static void styled(TaffyTree taffy, Box box) {
        Box host = box.host();
        if (is(box)) place(taffy, box, box.hosted);
        if (host != null && is(host)) place(taffy, host, host.hosted);
    }

    /** Groups {@code under} into columns and places them; returns what the engine lays out under the ruby's node. */
    static NodeId[] place(TaffyTree taffy, Box ruby, List<Box> under) {
        List<List<Box>> groups = new ArrayList<>();
        List<NodeId> positioned = new ArrayList<>(0);
        List<Box> open = new ArrayList<>(2);
        for (Box child : under) {
            if (child.bridge.style.position == TaffyPosition.ABSOLUTE || child.fixedIn != null
                    || child.node.computedStyle().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) {
                positioned.add(child.taffyId);
                continue;
            }
            open.add(child);
            if (displayOf(child) == InlineDisplay.RUBY_TEXT) {
                groups.add(open);
                open = new ArrayList<>(2);
            }
        }
        if (!open.isEmpty()) groups.add(open);

        List<Column> old = ruby.rubyColumns == null ? List.of() : ruby.rubyColumns;
        boolean changed = old.size() != groups.size();
        for (int i = 0; !changed && i < groups.size(); i++) {
            changed = !old.get(i).boxes().equals(groups.get(i))
                    || taffy.getChildren(old.get(i).node()).size() != groups.get(i).size();
        }
        List<Column> columns = old;
        if (changed) {
            // Emptied first: the engine nulls the parent of every child a node gives up, wherever it has since gone
            taffy.setChildren(ruby.taffyId, NONE);
            for (Column column : old) taffy.setChildren(column.node(), NONE);
            columns = new ArrayList<>(groups.size());
            for (int i = 0; i < groups.size(); i++) {
                NodeId node = i < old.size() ? old.get(i).node() : taffy.newLeaf(new TaffyStyle());
                NodeId[] ids = new NodeId[groups.get(i).size()];
                for (int j = 0; j < ids.length; j++) ids[j] = groups.get(i).get(j).taffyId;
                taffy.setChildren(node, ids);
                columns.add(new Column(node, groups.get(i), new float[1]));
            }
            for (int i = groups.size(); i < old.size(); i++) taffy.remove(old.get(i).node());
            ruby.rubyColumns = columns;
        }

        ComputedStyle style = ruby.node.computedStyle();
        float half = halfLeading(ruby) * ruby.zoom;
        // Under space-around and space-between every child takes the column's width, and its text spreads across it
        AlignItems across = switch (style.get(StylePropertyRegistry.RUBY_ALIGN)) {
            case START -> AlignItems.FLEX_START;
            case CENTER -> AlignItems.CENTER;
            case SPACE_AROUND, SPACE_BETWEEN -> AlignItems.STRETCH;
        };
        for (Column column : columns) {
            TaffyStyle grid = new TaffyStyle();
            grid.display = TaffyDisplay.GRID;
            grid.justifyItems = across;
            taffy.setStyle(column.node(), grid);
            place(column, style, half, baseLine(ruby));
            for (Box child : column.boxes()) taffy.markDirty(child.taffyId);
        }

        // A ruby no line holds, such as a flex item, lays its columns out itself
        ruby.bridge.setDisplay(TaffyDisplay.FLEX);
        ruby.bridge.setFlexDirection(FlexDirection.ROW);
        ruby.bridge.setFlexWrap(FlexWrap.WRAP);
        List<NodeId> out = new ArrayList<>(columns.size() + positioned.size());
        for (Column column : columns) out.add(column.node());
        out.addAll(positioned);
        NodeId[] ids = out.toArray(NONE);
        if (!taffy.getChildren(ruby.taffyId).equals(out)) taffy.setChildren(ruby.taffyId, ids);
        taffy.markDirty(ruby.taffyId);
        return ids;
    }

    /** A column's bases side by side in one row, its annotation across them in the other. */
    private static void place(Column column, ComputedStyle ruby, float half, float line) {
        int bases = 0;
        for (Box child : column.boxes()) {
            if (displayOf(child) != InlineDisplay.RUBY_TEXT) bases++;
        }
        int at = 1;
        for (Box child : column.boxes()) {
            ComputedStyle own = child.node.computedStyle();
            boolean annotation = displayOf(child) == InlineDisplay.RUBY_TEXT;
            // Read from the annotation, which inherits the ruby's
            boolean under = (annotation ? own : ruby).get(StylePropertyRegistry.RUBY_POSITION) == RubyPosition.UNDER;
            if (annotation) {
                // Over the base's glyphs, not over its line: into the half-leading a tall line-height leaves
                // With no base, the column keeps the height of the line its base would have had
                LengthPercentageAuto into = LengthPercentageAuto.length(bases == 0 ? line - half : -half);
                if (under) child.bridge.setMarginTop(into);
                else child.bridge.setMarginBottom(bases == 0 ? into : LengthPercentageAuto.length(-Math.max(half, above(column))));
                child.bridge.setAlignSelf(under ? AlignItems.FLEX_START : AlignItems.FLEX_END);
                child.bridge.setGridColumn(GridValue.parse("1 / " + Math.max(2, bases + 1)));
            } else {
                child.bridge.setGridColumn(GridValue.parse(at + " / " + (at + 1)));
                at++;
            }
            child.bridge.setGridRow(GridValue.parse(annotation != under ? "1" : "2"));
        }
    }

    /** How far down {@code column}'s base its element's own font starts, in device pixels: a fallback font's can start higher. */
    private static float above(Column column) {
        for (Box child : column.boxes()) {
            if (annotation(child) || !(child.node instanceof Measurable text)) continue;
            float baseline = text.baseline(0f);
            return Float.isNaN(baseline) ? 0f : (baseline - new ElementFont().family(child.node).getLayoutMetrics().getAscender()) * child.zoom;
        }
        return 0f;
    }

    /** Takes {@code ruby}'s column nodes back out of the engine. */
    static void drop(TaffyTree taffy, Box ruby) {
        if (ruby.rubyColumns == null) return;
        for (Column column : ruby.rubyColumns) {
            if (!taffy.containsNode(column.node())) continue;
            taffy.setChildren(column.node(), NONE);
            taffy.remove(column.node());
        }
        ruby.rubyColumns = null;
    }

    private static boolean annotation(Box box) {
        return displayOf(box) == InlineDisplay.RUBY_TEXT;
    }

    /** Measures {@code column}'s bases alone, before the column spreads them: what {@link #overhang} goes by. */
    static void measureBase(TaffyTree taffy, Box ruby, Column column, TaffySize<AvailableSpace> content) {
        if (ruby.node.computedStyle().get(StylePropertyRegistry.RUBY_OVERHANG) != RubyOverhang.AUTO) return;
        float width = 0f;
        for (Box child : column.boxes()) {
            if (annotation(child)) continue;
            taffy.computeLayout(child.taffyId, content);
            width += taffy.getLayout(child.taffyId).size().width;
        }
        column.baseWidth()[0] = width;
    }

    /**
     * How far {@code column}, {@code width} wide, may reach over the text before and after it, in device pixels: as far
     * as its base sits in from its edge, and at most half the annotation's font size (Blink's rule).
     */
    static float[] overhang(Box ruby, Column column, float width) {
        float[] out = new float[2];
        ComputedStyle style = ruby.node.computedStyle();
        float space = width - column.baseWidth()[0];
        if (style.get(StylePropertyRegistry.RUBY_OVERHANG) != RubyOverhang.AUTO || column.baseWidth()[0] <= 0f
                || space <= 0.5f) {
            return out;
        }
        float half = 0f;
        StringBuilder base = new StringBuilder();
        for (Box child : column.boxes()) {
            if (annotation(child)) half = child.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE) * ruby.zoom / 2f;
            else if (child.node instanceof InlineText text) base.append(text.inlineContent(false));
        }
        switch (style.get(StylePropertyRegistry.RUBY_ALIGN)) {
            case START -> out[1] = space;
            case CENTER -> out[0] = out[1] = space / 2f;
            case SPACE_AROUND -> out[0] = out[1] = space / (2f * (stretches(base) + 1));
            case SPACE_BETWEEN -> {
            }
        }
        out[0] = Math.min(out[0], half);
        out[1] = Math.min(out[1], half);
        return out;
    }

    /** The places spreading {@code text} can stretch: at its spaces and between CJK letters. */
    private static int stretches(CharSequence text) {
        int places = 0;
        for (int i = 1; i < text.length(); i++) {
            if (text.charAt(i) == ' ' || cjk(text.charAt(i)) || cjk(text.charAt(i - 1))) places++;
        }
        return places;
    }

    private static boolean cjk(char c) {
        if (Character.isIdeographic(c)) return true;
        Character.UnicodeScript script = Character.UnicodeScript.of(c);
        return script == Character.UnicodeScript.HIRAGANA || script == Character.UnicodeScript.KATAKANA;
    }

    /** The base line's height, in device pixels. */
    private static float baseLine(Box ruby) {
        float line = InlineLayout.lineHeight(ruby.node);
        if (line <= 0f) {
            CgFontMetrics font = new ElementFont().family(ruby.node).getLayoutMetrics();
            line = font.getAscender() + font.getDescender();
        }
        return line * ruby.zoom;
    }

    /** How far down a column {@code height} tall with no base the baseline is, in device pixels. */
    static float emptyBaseline(Box ruby, Column column, float height) {
        float half = halfLeading(ruby) * ruby.zoom;
        float font = new ElementFont().family(ruby.node).getLayoutMetrics().getAscender() * ruby.zoom;
        Box annotation = column.boxes().get(0);
        boolean under = annotation.node.computedStyle().get(StylePropertyRegistry.RUBY_POSITION) == RubyPosition.UNDER;
        return (under ? half : height + half - baseLine(ruby)) + font;
    }

    /** What {@code line-height} leaves above and below the base's font, in CSS pixels; 0 when it is {@code normal}. */
    private static float halfLeading(Box ruby) {
        float line = InlineLayout.lineHeight(ruby.node);
        if (line <= 0f) return 0f;
        CgFontMetrics font = new ElementFont().family(ruby.node).getLayoutMetrics();
        return Math.max(0f, (line - font.getAscender() - font.getDescender()) / 2f);
    }
}
