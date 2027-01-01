package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.text.OverflowWrap;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import java.util.Comparator;
import com.crystalgui.style.property.visual.text.VerticalAlign;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.text.TextBoxEdge;
import com.crystalgui.style.property.visual.text.TextBoxTrim;
import javax.annotation.Nullable;
import com.crystalgraphics.api.text.CgLineShape;
import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.style.property.layout.LegacyBoxProperties;
import com.crystalgui.style.property.visual.text.WhiteSpace;
import com.crystalgraphics.api.text.CgWordBreak;
import com.crystalgui.style.property.visual.text.LineClamp;
import com.crystalgui.style.property.visual.text.TextOverflow;
import dev.vfyjxf.taffy.geometry.FloatRect;
import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontMetrics;
import java.util.Arrays;
import java.util.TreeMap;
import dev.vfyjxf.taffy.style.TaffyClear;
import dev.vfyjxf.taffy.style.TaffyFloat;
import dev.vfyjxf.taffy.style.TaffyDimension;
import com.crystalgui.render.text.ElementFont;
import com.crystalgraphics.api.text.CgInlineBox;
import com.crystalgraphics.api.text.CgInlineExtent;
import com.crystalgraphics.api.text.CgShapedParagraph;
import com.crystalgraphics.api.text.CgShapedRun;
import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgraphics.api.text.CgStyledText;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgui.style.ComputedStyle;
import com.crystalgraphics.text.layout.CgTextHits;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import dev.vfyjxf.taffy.geometry.FloatSize;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.AvailableSpace;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.style.TaffyStyle;
import dev.vfyjxf.taffy.tree.Layout;
import dev.vfyjxf.taffy.util.MeasureFunc;
import dev.vfyjxf.taffy.tree.NodeId;
import dev.vfyjxf.taffy.tree.TaffyTree;

import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Inline formatting, ported in shape from Blink's LayoutNG ({@code NGInlineNode}): in a {@code display: block}
 * container, each run of inline-level siblings is one paragraph, laid out by one anonymous leaf that stands for them in
 * the layout engine. Text is that paragraph's characters; an {@code inline-block} is one {@code U+FFFC} the size of its
 * own layout, which is computed apart and then placed where its character fell.
 *
 * <p>A floated child joins its run too: placed at a side from the run's top, with the lines flowing round it. A float
 * reaches the text of its own block only, not that of a block after it, and the block always contains it.</p>
 */
final class InlineLayout {

    private static final float[] NO_FLOATS = {};
    private static final char OBJECT = '￼';

    /** One run: the siblings in it, and what they last shaped to. */
    static final class Run {
        final Box container;
        final List<Box> items = new ArrayList<>();
        /** What puts characters in the paragraph: the items, with each inline element opened into what it holds. */
        final List<Part> parts = new ArrayList<>();
        NodeId leaf;
        CgShapedParagraph shaped;
        /** The same with no word broken, for the narrowest it can be; null where that is this. */
        @Nullable
        private CgShapedParagraph unbroken;
        /** Shaped again when next measured or painted, no bigger: what is drawn on its words changed. */
        void restyled() {
            shaped = null;
            container.node.repaint();
        }

        /** The styles {@link #shaped} was made of: a new one means a new paragraph, painted or measured. */
        private final List<ComputedStyle> styles = new ArrayList<>();
        /** Where each part's characters start in the paragraph, and one past the last. */
        private int[] starts;
        /** Whether lines break, and whether the block cuts them short: either makes the width matter. */
        private boolean wraps = true, cuts;
        /** The floats of earlier blocks that reach into the run, as taffy gives them, in device pixels. */
        private float[] around = NO_FLOATS;
        /** Whether its own floats are the formatting context's, which goes on past it, and where they were last put. */
        private boolean shares;
        private float[] placed = NO_FLOATS;
        private String text = "";
        /** Where each element's words fell in {@link #text}. */
        private final List<TextLine.Piece> pieces = new ArrayList<>();
        /** The text that draws the paragraph; null in a run of boxes alone, which has none to draw. */
        private InlineText lead;
        /** {@code line-height} in CSS pixels, 0 for {@code normal}. */
        private float lineHeight;
        private final List<InlineText.Shadowed> shadows = new ArrayList<>();
        private final ElementFont font = new ElementFont();
        /** The boxes that are rubies, whose annotations may rise above the first line, with how high their bases alone reach. */
        private final Map<CgInlineBox, Float> rubies = new HashMap<>(0);

        private Run(Box container) {
            this.container = container;
        }
    }

    /**
     * A text or a box in the line, the room the inline elements around it open and close with there, and the bidi
     * controls their {@code unicode-bidi} and its own put before and after it. A ruby is one part for each column, with
     * the ruby as its box.
     *
     * @param drop how far down the {@code vertical-align} of the inline elements around it moves it, in CSS pixels
     */
    private record Part(Box box, float before, float after, String open, String close, float drop,
                        @Nullable RubyLayout.Column column, boolean atomic) {

        /** The node the line measures and places. */
        NodeId node() {
            return column == null ? box.taffyId : column.node();
        }

        /** The boxes a layout of {@link #node} is read back into. */
        List<Box> boxes() {
            return column == null ? List.of(box) : column.boxes();
        }
    }

    /** A run laid out: its lines, where its floats went (x, y in CSS pixels, margin box), and the room both take. */
    private record Flowed(CgTextLayout text, List<float[]> floats, CgLineShape shape, float width, float height,
                          @Nullable Columns columns) {
    }

    /** Lines dealt out across columns: {@code each} to a column, {@code tall} the height of a column's worth. */
    record Columns(int count, float width, float gap, int each, float tall) {
    }

    /** Whether {@code box}'s one run is all it holds: its columns are then filled by that run's lines. */
    boolean flowsColumns(Box box) {
        if (box.inlineRuns == null || box.inlineRuns.size() != 1) return false;
        int held = 0;
        for (Box child : box.hosted) {
            if (!outOfFlow(child)) held++;
        }
        return held == box.inlineRuns.get(0).items.size();
    }

    /** The rules between text columns, for the painter. */
    void rules(Box box, ColumnLayout.State state) {
        Run run = box.inlineRuns.get(0);
        float width = box.width - box.border.left - box.border.right - box.padding.left - box.padding.right;
        Columns columns = flow(run, width / box.zoom).columns();
        if (columns == null || columns.tall() <= 0f) {
            state.rules = new float[0];
            return;
        }
        float zoom = box.zoom, left = box.border.left + box.padding.left, top = box.border.top + box.padding.top;
        state.rules = new float[(columns.count() - 1) * 3];
        for (int i = 1; i < columns.count(); i++) {
            state.rules[(i - 1) * 3] = left + (i * (columns.width() + columns.gap()) - columns.gap() / 2f) * zoom;
            state.rules[(i - 1) * 3 + 1] = top;
            state.rules[(i - 1) * 3 + 2] = top + columns.tall() * zoom;
        }
    }

    /** Containers that have runs. */
    private final Set<Box> containers = new LinkedHashSet<>();

    boolean isEmpty() {
        return containers.isEmpty();
    }

    private static boolean formsRuns(Box box) {
        ComputedStyle style = box.node.computedStyle();
        // And `-webkit-box` with a line clamp, which is how the web writes one
        boolean clampBox = style.isSet(LegacyBoxProperties.WEBKIT_BOX_ORIENT)
                && style.get(StylePropertyRegistry.LINE_CLAMP).lines() > 0;
        // A table's cells and captions are blocks to the layout, though their `display` value is not
        TableDisplay part = style.get(StylePropertyRegistry.TABLE_DISPLAY);
        boolean cell = part == TableDisplay.CELL || part == TableDisplay.CAPTION;
        return (style.get(LayoutProperties.DISPLAY) == TaffyDisplay.BLOCK || clampBox || cell)
                && (style.get(StylePropertyRegistry.INLINE_DISPLAY) != InlineDisplay.INLINE || blockified(box))
                && style.get(StylePropertyRegistry.INLINE_DISPLAY) != InlineDisplay.RUBY
                && !(box.node instanceof InlineText);
    }

    /** Whether an inline element is a block where it is: a float, out of flow, or an item of a flex or grid container. */
    private static boolean blockified(Box box) {
        if (floated(box) || outOfFlow(box)) return true;
        // A table's cell is a flex container to the layout, and holds lines all the same
        if (box.host() == null || formsRuns(box.host())) return false;
        TaffyDisplay around = box.host().node.computedStyle().get(LayoutProperties.DISPLAY);
        return around == TaffyDisplay.FLEX || around == TaffyDisplay.GRID;
    }

    /** Whether {@code box}'s children are to be asked again which of them run together. */
    boolean concerns(Box box) {
        return box.inlineRuns != null || box.anonymousTables != null || box.rubyColumns != null || formsRuns(box) || RubyLayout.is(box);
    }

    private static boolean truncates(Box box) {
        ComputedStyle style = box.node.computedStyle();
        return style.get(StylePropertyRegistry.LINE_CLAMP).lines() > 0
                || !style.get(StylePropertyRegistry.TEXT_OVERFLOW).equals(TextOverflow.CLIP) && box.clips();
    }

    /** The paragraph cut as its block asks: {@code line-clamp}'s lines, or {@code text-overflow} on its one line. */
    private static CgShapedParagraph cut(Run run, CgTextLayout.Request request) {
        ComputedStyle style = run.container.node.computedStyle();
        WhiteSpace space = style.get(StylePropertyRegistry.WHITE_SPACE);
        run.wraps = space == null || space.wraps();
        LineClamp clamp = style.get(StylePropertyRegistry.LINE_CLAMP);
        TextOverflow overflow = style.get(StylePropertyRegistry.TEXT_OVERFLOW);
        run.cuts = clamp.lines() > 0;
        if (run.cuts) {
            request.maxLines(clamp.lines()).ellipsis(clamp.marker() == null ? "\u2026" : clamp.marker());
        } else if (!run.wraps && !overflow.equals(TextOverflow.CLIP) && run.container.clips()) {
            run.cuts = true;
            request.maxLines(1).ellipsis(overflow.equals(TextOverflow.ELLIPSIS) ? "\u2026" : overflow.marker())
                    .wordBreak(CgWordBreak.BREAK_ALL);
        }
        return request.shape();
    }

    private static boolean floated(Box box) {
        return box.node.computedStyle().get(LayoutProperties.FLOAT) != TaffyFloat.NONE && !outOfFlow(box);
    }

    private static boolean inlineLevel(Box box) {
        if (floated(box)) return true;
        ComputedStyle style = box.node.computedStyle();
        TaffyPosition position = box.bridge.style.position;
        if (position == TaffyPosition.ABSOLUTE || box.fixedIn != null) return false;
        InlineDisplay level = style.get(StylePropertyRegistry.INLINE_DISPLAY);
        if (level == InlineDisplay.INLINE || level == InlineDisplay.INLINE_BLOCK || level == InlineDisplay.RUBY) return true;
        // Nothing placed it: a block, as a <p> is, and only ::before and ::after start as inline
        return !style.isSet(LayoutProperties.DISPLAY) && (box.node.generatedFor() != null || box.node.isTextNode());
    }

    // Positioned against something else: it neither joins a line nor ends one
    private static boolean outOfFlow(Box box) {
        return box.bridge.style.position == TaffyPosition.ABSOLUTE || box.fixedIn != null;
    }

    /**
     * Whether {@code text-box-trim} cuts above the first line of {@code box} ({@code start}) or below its last: its
     * own, or that of a block it is at that edge of.
     */
    static boolean trimmed(Box box, boolean start) {
        for (Box at = box; at != null; ) {
            TextBoxTrim trim = at.node.computedStyle().get(StylePropertyRegistry.TEXT_BOX_TRIM);
            if (trim == TextBoxTrim.TRIM_BOTH || trim == (start ? TextBoxTrim.TRIM_START : TextBoxTrim.TRIM_END)) {
                return true;
            }
            Box block = at.host();
            // A flex or grid container's items are formatting contexts of their own
            if (block == null || block.bridge.style.display != TaffyDisplay.BLOCK || edge(block, start) != at) break;
            at = block;
        }
        return false;
    }

    /** The first child of {@code block} in its flow ({@code start}), or the last; null if it has none. */
    @Nullable
    private static Box edge(Box block, boolean start) {
        for (int i = 0, n = block.hosted.size(); i < n; i++) {
            Box child = block.hosted.get(start ? i : n - 1 - i);
            if (child.bridge.style.display != TaffyDisplay.NONE && !outOfFlow(child) && !floated(child)) return child;
        }
        return null;
    }

    /**
     * What is taken from above ({@code start}) or below a run's lines: {@code text-box-trim}'s, and as much of the first
     * line's ruby annotations as rises into the room above it.
     */
    private static float trim(Run run, @Nullable CgTextLayout laid, boolean start) {
        if (laid == null) return 0f;
        float risen = start && !run.rubies.isEmpty() ? risen(run, laid) : 0f;
        return risen + boxTrim(run, laid, start);
    }

    /** How far the first line grew for its rubies, up to the padding and margins above: Blink's annotation space. */
    private static float risen(Run run, CgTextLayout laid) {
        if (laid.lines().isEmpty()) return 0f;
        float half = halfLeading(run, laid), without = laid.metrics().getAscender(), with = without;
        for (CgShapedRun shaped : laid.lines().get(0)) {
            CgInlineBox box = shaped.inlineBox();
            if (box == null) {
                if (shaped.resolvedFont() == null) continue;
                without = Math.max(without, metrics(run, shaped.resolvedFont()).getAscender());
                with = Math.max(with, without);
            } else if (box.edge() == null) {
                with = Math.max(with, box.ascent() - half);
                Float base = run.rubies.get(box);
                without = Math.max(without, (base == null ? box.ascent() : base) - half);
            }
        }
        return with <= without ? 0f : Math.min(with - without, roomAbove(run.container));
    }

    /** {@code block}'s top padding, and the margins collapsed above it unless a border or its clipping holds them off. */
    private static float roomAbove(Box block) {
        TaffyStyle style = block.bridge.style;
        float padding = length(style.padding.top) / block.zoom;
        if (length(style.border.top) > 0f || block.clips()) return padding;
        float margin = length(style.margin.top);
        for (Box at = block; at.host() != null; at = at.host()) {
            Box host = at.host();
            int index = host.hosted.indexOf(at);
            if (index > 0) {
                margin = Math.max(margin, length(host.hosted.get(index - 1).bridge.style.margin.bottom));
                break;
            }
            TaffyStyle above = host.bridge.style;
            if (length(above.border.top) > 0f || length(above.padding.top) > 0f || host.clips()) break;
            margin = Math.max(margin, length(above.margin.top));
        }
        return padding + margin / block.zoom;
    }

    private static float boxTrim(Run run, CgTextLayout laid, boolean start) {
        Box edge = edge(run.container, start);
        if (edge == null || !run.items.contains(edge) || !trimmed(run.container, start)) return 0f;
        TextBoxEdge cut = run.container.node.computedStyle().get(StylePropertyRegistry.TEXT_BOX_EDGE);
        CgFontMetrics font = laid.metrics();
        return start ? cut.above(halfLeading(run, laid), font.getAscender(), font.getCapHeight(), font.getXHeight())
                : cut.below(laid.baked().lineHeight()[0], halfLeading(run, laid), font.getAscender(), font.getDescender());
    }

    static boolean atomicInLine(Box box) {
        return atomic(box) && !opens(box);
    }

    private static boolean atomic(Box box) {
        return !(box.node instanceof InlineText) || floated(box)
                || box.node instanceof UIText text && (text.isListSymbol() || text.combined());
    }

    /** Whether {@code box} is an inline element whose children flow in its own line, as a {@code <strong>} does. */
    private static boolean opens(Box box) {
        if (box.node instanceof InlineText || box.hosted.isEmpty() || floated(box)
                || box.node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY) != InlineDisplay.INLINE) {
            return false;
        }
        for (Box child : box.hosted) {
            if (!inlineLevel(child)) return false;
        }
        return true;
    }

    private static void collect(Box box, float before, float after, String open, String close, float drop, List<Part> out) {
        ComputedStyle computed = box.node.computedStyle();
        String bidi = computed.get(WebCompat.UNICODE_BIDI);
        if (!bidi.equals("normal")) {
            open += opening(bidi, computed.get(LayoutProperties.DIRECTION) == TaffyDirection.RTL);
            close = closing(bidi) + close;
        }
        boolean ruby = box.rubyColumns != null && !box.rubyColumns.isEmpty() && RubyLayout.is(box) && !floated(box);
        if (!ruby && !opens(box)) {
            out.add(new Part(box, before, after, open, close, drop, null, atomic(box)));
            return;
        }
        drop += drop(box);
        TaffyStyle style = box.bridge.style;
        float left = length(style.margin.left) + length(style.border.left) + length(style.padding.left);
        float right = length(style.margin.right) + length(style.border.right) + length(style.padding.right);
        for (int i = 0, n = ruby ? box.rubyColumns.size() : box.hosted.size(); i < n; i++) {
            boolean first = i == 0, last = i == n - 1;
            if (ruby) {
                out.add(new Part(box, first ? before + left : 0f, last ? after + right : 0f, first ? open : "",
                        last ? close : "", drop, box.rubyColumns.get(i), atomic(box)));
                continue;
            }
            collect(box.hosted.get(i), first ? before + left : 0f, last ? after + right : 0f,
                    first ? open : "", last ? close : "", drop, out);
        }
    }

    /** What an inline element's own {@code vertical-align} moves its words by. Blink's {@code ComputeAlignmentShift}. */
    private static float drop(Box box) {
        VerticalAlign align = box.node.computedStyle().get(StylePropertyRegistry.VERTICAL_ALIGN);
        Box host = box.host();
        if (align.equals(VerticalAlign.BASELINE) || host == null) return 0f;
        float around = host.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
        if ("sub".equals(align.keyword())) return around / 5f + 1f;
        if ("super".equals(align.keyword())) return -(around / 3f + 1f);
        if (align.keyword() != null) return 0f;
        float line = lineHeight(box.node);
        return align.shift(around, line > 0f ? line : box.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE) * 1.2f);
    }

    /** Whether {@code box} is text of a page that shows nothing here: spaces and line ends that collapse. */
    private static boolean blank(Box box) {
        if (!box.node.isTextNode() || !(box.node instanceof UIText text)) return false;
        String mode = box.node.computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE);
        return !mode.equals("preserve") && !mode.equals("break-spaces") && text.getText().isBlank();
    }

    // A percentage of a line is not one this pass can resolve
    private static float length(LengthPercentage value) {
        return value.getType() == LengthPercentage.Type.LENGTH ? value.getValue() : 0f;
    }

    private static float length(LengthPercentageAuto value) {
        return value.getType() == LengthPercentageAuto.Type.LENGTH ? value.getValue() : 0f;
    }

    private static void mark(Box box, Run run) {
        box.inlineRun = run;
        if (opens(box)) {
            for (Box child : box.hosted) mark(child, run);
        }
    }

    /** What {@link #children} took out of the lines, to put back in what is still in one: a line that comes out the same is not placed again. */
    private final Map<Box, float[]> lines = new IdentityHashMap<>();

    private void unmark(Box box) {
        if (box.inlineRun == null) return;
        box.inlineRun = null;
        if (box.fragments != null) lines.put(box, box.fragments);
        box.fragments = null;
        for (Box child : box.hosted) unmark(child);
    }

    /**
     * The layout engine's children for {@code box}: {@code under}, with each inline run replaced by its leaf. A lone
     * block of text stays a block, so a container of one label is laid out as it always was.
     */
    NodeId[] children(TaffyTree taffy, Box box, List<Box> under) {
        List<Run> before = box.inlineRuns;
        lines.clear();
        // What an inline element of a line hosts was marked by the line's own container
        if (box.inlineRun == null || !opens(box)) {
            for (int i = 0; i < box.hosted.size(); i++) unmark(box.hosted.get(i));
        }
        List<Run> runs = null;
        List<NodeId> out = new ArrayList<>(under.size());
        boolean block = formsRuns(box);
        for (int i = 0; i < under.size(); ) {
            int end = i, inline = 0, floats = 0;
            // A block cutting its text short does it line by line, so even a lone text is a run
            boolean asked = block && (truncates(box) || ColumnLayout.columned(box.node.computedStyle()));
            while (block && end < under.size() && (inlineLevel(under.get(end)) || inline > 0 && outOfFlow(under.get(end)))) {
                if (!outOfFlow(under.get(end))) {
                    InlineDisplay level = under.get(end).node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY);
                    // A page's text is a line even alone: only a line counts a fallback font's height, as a browser does
                    asked |= floated(under.get(end)) || under.get(end).node.isTextNode() || level == InlineDisplay.INLINE || level == InlineDisplay.INLINE_BLOCK
                            || level == InlineDisplay.RUBY;
                    inline++;
                    if (floated(under.get(end))) floats++;
                }
                end++;
            }
            // Spaces between two blocks make no line, and none anywhere but in a block
            if (inline > 0 && under.subList(i, end).stream().allMatch(b -> outOfFlow(b) || blank(b))) {
                for (Box item : under.subList(i, end)) if (outOfFlow(item)) out.add(item.taffyId);
                i = end;
                continue;
            }
            if (!block && blank(under.get(i))) {
                i++;
                continue;
            }
            // Columns deal out words: without any, their boxes are the column pass's to move
            // Floats with nothing to flow round them are block layout's to place
            if (inline == floats || inline < 2 && !asked || ColumnLayout.columned(box.node.computedStyle())
                    && under.subList(i, end).stream().noneMatch(b -> b.node instanceof InlineText || opens(b))) {
                out.add(under.get(i++).taffyId);
                continue;
            }
            if (runs == null) runs = new ArrayList<>();
            Run run = before != null && runs.size() < before.size() ? before.get(runs.size()) : make(taffy, box);
            run.shares = false;
            run.items.clear();
            List<NodeId> positioned = new ArrayList<>();
            for (Box item : under.subList(i, end)) {
                if (outOfFlow(item)) positioned.add(item.taffyId);
                else run.items.add(item);
            }
            List<Part> parts = new ArrayList<>();
            for (Box item : run.items) collect(item, 0f, 0f, "", "", 0f, parts);
            if (!run.parts.equals(parts)) {
                run.parts.clear();
                run.parts.addAll(parts);
                changed(taffy, run);
            }
            for (Box item : run.items) mark(item, run);
            runs.add(run);
            out.add(run.leaf);
            out.addAll(positioned);
            i = end;
        }
        if (before != null) {
            for (int i = runs == null ? 0 : runs.size(); i < before.size(); i++) drop(taffy, before.get(i));
        }
        lines.forEach((each, kept) -> {
            if (each.inlineRun != null) each.fragments = kept;
        });
        lines.clear();
        box.inlineRuns = runs;
        box.inline = this;
        if (runs == null) containers.remove(box);
        else containers.add(box);
        if (RubyLayout.is(box)) return RubyLayout.place(taffy, box, under);
        RubyLayout.drop(taffy, box);
        return out.toArray(new NodeId[0]);
    }

    private Run make(TaffyTree taffy, Box container) {
        Run run = new Run(container);
        run.leaf = taffy.newLeaf(new TaffyStyle());
        taffy.setMeasureFunc(run.leaf, new MeasureFunc() {
            @Override
            public boolean flowsRoundFloats() {
                return true;
            }

            @Override
            public boolean holdsFloats() {
                for (Part part : run.parts) if (floated(part.box())) return true;
                return false;
            }

            @Override
            public float[] placedFloats() {
                return run.placed;
            }

            @Override
            public void floats(float[] bands) {
                run.shares = true;
                if (Arrays.equals(run.around, bands)) return;
                run.around = bands;
                run.container.node.repaint();
            }

            @Override
            public FloatSize measure(FloatSize known, TaffySize<AvailableSpace> available) {
                float zoom = container.zoom;
                float width = !Float.isNaN(known.width) ? known.width
                        : available.width.isDefinite() ? available.width.getValue() : Float.NaN;
                // The narrowest a paragraph can be: broken after every word
                boolean narrowest = Float.isNaN(known.width)
                        && (available.width.isMinContent() || available.width.isDefinite() && width <= 0f);
                if (narrowest) {
                    fresh(run);
                    // One line cut short is no narrower for it: only what clips it is
                    if (run.cuts && !run.wraps) narrowest = false;
                }
                // Below this a flow of 0 would be read as no limit at all
                if (narrowest || width <= 0f) width = 0.01f;
                Flowed flowed = narrowest ? narrowest(run, width / zoom) : flow(run, Float.isNaN(width) ? 0f : width / zoom);
                // Whole pixels up: the engine rounds, and a hair under its own width would wrap the last word. A browser's
                // layout keeps 64ths of one, and so does ours on its values
                float step = 64f;
                float whole = (float) Math.ceil(flowed.width() * zoom * step) / step;
                if (!flowed.floats().isEmpty()) run.placed = placed(run, flowed);
                // A line that cannot wrap overflows the room it is given, unless its block clips or cuts it
                boolean overflows = !run.wraps && !run.cuts && !run.container.clips();
                float inked = !overflows && !Float.isNaN(width) && width > 1f ? Math.min(whole, width) : whole;
                return new FloatSize(inked, flowed.height() * zoom);
            }

            @Override
            public float firstBaseline(float contentWidth) {
                CgTextLayout laid = flow(run, contentWidth / container.zoom).text();
                if (laid == null || laid.lines().isEmpty()) return Float.NaN;
                float half = halfLeading(run, laid);
                return (half + laid.baked().lineAscent()[0] - trim(run, laid, true)) * container.zoom;
            }

            @Override
            public float lastBaseline(float contentWidth) {
                return InlineLayout.lastBaseline(run, contentWidth / container.zoom) * container.zoom;
            }
        });
        return run;
    }

    /** Where {@code flowed}'s floats are, as {@link MeasureFunc#placedFloats} has them. */
    private static float[] placed(Run run, Flowed flowed) {
        float[] out = new float[flowed.floats().size() * 5];
        int at = 0, next = 0;
        for (Part part : run.parts) {
            if (!floated(part.box())) continue;
            float[] each = flowed.floats().get(next++);
            for (int i = 0; i < 4; i++) out[at++] = each[i] * run.container.zoom;
            out[at++] = part.box().node.computedStyle().get(LayoutProperties.FLOAT).physical(false) == TaffyFloat.RIGHT ? 1f : 0f;
        }
        return out;
    }

    /** The baseline of the last line of {@code run} laid {@code width} wide, from its top in CSS pixels; NaN with no line. */
    private static float lastBaseline(Run run, float width) {
        CgTextLayout laid = flow(run, width).text();
        if (laid == null || laid.lines().isEmpty()) return Float.NaN;
        int last = laid.lines().size() - 1;
        float half = halfLeading(run, laid), above = 0f;
        for (int i = 0; i < last; i++) above += laid.baked().lineHeight()[i];
        return above + half + laid.baked().lineAscent()[last] - trim(run, laid, true);
    }

    private void drop(TaffyTree taffy, Run run) {
        for (Box item : run.items) {
            if (item.inlineRun == run) unmark(item);
        }
        if (taffy.containsNode(run.leaf)) taffy.remove(run.leaf);
    }

    void removed(TaffyTree taffy, Box box) {
        RubyLayout.drop(taffy, box);
        if (box.inlineRuns != null) {
            for (Run run : box.inlineRuns) drop(taffy, run);
            box.inlineRuns = null;
        }
        containers.remove(box);
        if (box.inlineRun != null) {
            box.inlineRun.items.remove(box);
            box.inlineRun.parts.removeIf(part -> part.box() == box);
            changed(taffy, box.inlineRun);
            box.inlineRun = null;
        }
    }

    /** A run's text or an item's size changed: it shapes and measures again. */
    void changed(TaffyTree taffy, Run run) {
        run.shaped = null;
        run.container.node.repaint();
        if (taffy.containsNode(run.leaf)) taffy.markDirty(run.leaf);
    }

    /** The run at {@code width} CSS pixels, 0 for one line: floats placed, then the lines round them. */
    /** The run broken wherever it may be. {@code overflow-wrap: break-word} breaks a word that doesn't fit, and asks for no less room. */
    private static Flowed narrowest(Run run, float width) {
        fresh(run);
        if (run.unbroken == null) return flow(run, width);
        CgShapedParagraph shaped = run.shaped;
        run.shaped = run.unbroken;
        try {
            return flow(run, width);
        } finally {
            run.shaped = shaped;
        }
    }

    private static void fresh(Run run) {
        boolean stale = run.shaped == null || run.styles.size() != run.parts.size();
        for (int i = 0; !stale && i < run.parts.size(); i++) stale = run.styles.get(i) != run.parts.get(i).box().node.computedStyle();
        if (stale) shape(run);
    }

    private static Flowed flow(Run run, float width) {
        fresh(run);
        float room = run.wraps || run.cuts ? width : 0f;
        ComputedStyle block = run.container.node.computedStyle();
        if (width > 0f && run.shaped != null && ColumnLayout.columned(block) && run.container.inline.flowsColumns(run.container)) {
            ColumnLayout.Geometry geometry = ColumnLayout.geometry(run.container, width * run.container.zoom);
            float column = geometry.width() / run.container.zoom, gap = geometry.gap() / run.container.zoom;
            CgTextLayout laid = run.shaped.layout(column, 0f);
            int lines = laid.lines().size(), each = (lines + geometry.count() - 1) / geometry.count();
            float tall = 0f;
            for (int i = 0; i < each && i < lines; i++) tall += laid.baked().lineHeight()[i];
            return new Flowed(laid, List.of(), new CgLineShape(List.of()), width, tall,
                    new Columns(geometry.count(), column, gap, Math.max(1, each), tall));
        }
        List<float[]> floats = new ArrayList<>();
        List<CgLineShape.Cut> cuts = new ArrayList<>();
        float[] around = run.around;
        for (int i = 0; i < around.length; i += 4) {
            float zoom = run.container.zoom, top = around[i] / zoom, under = around[i + 1] / zoom;
            if (around[i + 2] > 0f) cuts.add(new CgLineShape.Cut(top, under, around[i + 2] / zoom, false));
            if (around[i + 3] > 0f) cuts.add(new CgLineShape.Cut(top, under, around[i + 3] / zoom, true));
        }
        float bottom = 0f, across = 0f, floor = 0f;
        // What the lines go round: the cuts, but a float's own shape where it has one
        List<CgLineShape.Cut> beside = new ArrayList<>(cuts);
        for (Part part : run.parts) {
            Box box = part.box();
            if (!floated(box)) continue;
            float zoom = box.zoom;
            float w = (box.width + box.margin.left + box.margin.right) / zoom;
            float h = (box.height + box.margin.top + box.margin.bottom) / zoom;
            TaffyFloat side = box.node.computedStyle().get(LayoutProperties.FLOAT).physical(false);
            boolean right = side == TaffyFloat.RIGHT;
            TaffyClear clear = box.node.computedStyle().get(LayoutProperties.CLEAR).physical(false);
            float y = floor;
            if (clear != TaffyClear.NONE) {
                for (CgLineShape.Cut cut : cuts) {
                    if (clear == TaffyClear.BOTH || clear == (cut.right() ? TaffyClear.RIGHT : TaffyClear.LEFT)) {
                        y = Math.max(y, cut.bottom());
                    }
                }
            }
            CgLineShape shape = new CgLineShape(cuts);
            // Down past floats until it fits beside those left
            while (width > 0f && shape.left(y, h) + shape.right(y, h) > 0f && shape.left(y, h) + shape.right(y, h) + w > width) {
                float next = Float.MAX_VALUE;
                for (CgLineShape.Cut cut : cuts) {
                    if (cut.bottom() > y) next = Math.min(next, cut.bottom());
                }
                if (next == Float.MAX_VALUE) break;
                y = next;
            }
            float taken = right ? shape.right(y, h) : shape.left(y, h);
            float x = right ? Math.max(0f, (width > 0f ? width : w) - taken - w) : taken;
            floats.add(new float[] { x, y, w, h });
            cuts.add(new CgLineShape.Cut(y, y + h, taken + w, right));
            if (!FloatShape.cuts(box, y, w, h, taken, right, width, beside)) beside.add(cuts.get(cuts.size() - 1));
            floor = y;
            bottom = Math.max(bottom, y + h);
            across += w;
        }
        CgLineShape shape = new CgLineShape(beside);
        CgTextLayout laid = run.shaped == null ? null : run.shaped.layout(room, 0f, shape);
        float textWidth = laid == null ? 0f : laid.totalWidth();
        float wide = floats.isEmpty() || run.text.isEmpty() ? Math.max(textWidth, across)
                : room > 0f ? Math.max(textWidth, besideRight(laid, floats, shape)) : textWidth + across;
        return new Flowed(laid, floats, shape, wide,
                Math.max(laid == null ? 0f : laid.totalHeight() - trim(run, laid, true) - trim(run, laid, false), run.shares ? 0f : bottom),
                null);
    }

    /** How wide lines and floats are together: a line's advance has what is left of it, not what a float takes right. */
    private static float besideRight(@Nullable CgTextLayout laid, List<float[]> floats, CgLineShape shape) {
        float wide = 0f;
        for (float[] f : floats) wide = Math.max(wide, shape.left(f[1], f[3]) + shape.right(f[1], f[3]));
        if (laid == null) return wide;
        float y = 0f;
        float[] heights = laid.baked().lineHeight();
        for (int i = 0; i < laid.lines().size() && i < heights.length; i++) {
            float advance = 0f;
            for (CgShapedRun run : laid.lines().get(i)) advance += run.totalAdvance();
            wide = Math.max(wide, advance + shape.right(y, heights[i]));
            y += heights[i];
        }
        return wide;
    }

    private static void shape(Run run) {
        StringBuilder text = new StringBuilder();
        List<CgStyleSpan> spans = new ArrayList<>();
        InlineText lead = null;
        run.styles.clear();
        run.rubies.clear();
        run.pieces.clear();
        run.starts = new int[run.parts.size() + 1];
        for (int i = 0; i < run.parts.size(); i++) {
            Part part = run.parts.get(i);
            Box item = part.box();
            float zoom = item.zoom;
            run.styles.add(item.node.computedStyle());
            text.append(part.open());
            run.starts[i] = text.length();
            if (floated(item)) {
                text.append(part.close());
                continue;
            }
            if (!atomic(item) && item.node instanceof InlineText content) {
                if (lead == null) lead = content;
                int end = text.length();
                while (end > 0 && isBidiControl(text.charAt(end - 1))) end--;
                char last = end == 0 ? ' ' : text.charAt(end - 1);
                String piece = content.inlineContent(last == ' ' || last == '\n');
                if (piece.isEmpty()) {
                    text.append(part.close());
                    continue;
                }
                padded(content.inlineSpans(text.length(), piece), part.before() / zoom, part.after() / zoom, part.drop(),
                        extent(run, item), part.drop() - raisedInside(run, item), decoratedSize(run, item),
                        relativeShift(run, item, true) / zoom, relativeShift(run, item, false) / zoom, spans);
                if (content instanceof TextPlace.Text words) {
                    String read = words.readText();
                    run.pieces.add(new TextLine.Piece(item.node, text.length() + content.inlineOffset(last == ' ' || last == '\n'),
                            read.length()));
                }
                text.append(piece);
            } else {
                CgInlineBox held;
                if (part.column() == null) {
                    held = inlineBox(run, item);
                } else {
                    held = columnBox(item.tree.taffy, run, part, i);
                    run.rubies.put(held, baseAscent(part));
                }
                spans.add(CgStyleSpan.builder().start(text.length()).end(text.length() + 1).box(held)
                        .startSpace(part.before() / zoom).endSpace(part.after() / zoom).baselineShift(part.drop()).build());
                text.append(OBJECT);
            }
            text.append(part.close());
        }
        run.starts[run.parts.size()] = text.length();
        // A newline ends the line it is on: one at the very end starts no other, and a space there hangs
        int end = text.length() - 1;
        if (end >= 0 && text.charAt(end) == '\n') text.setCharAt(end, ' ');
        run.text = text.toString();
        if (text.length() == 0) {
            run.shaped = run.unbroken = null;
            return;
        }
        CgStyledText paragraph = new CgStyledText(run.text, spans);
        // A run of boxes alone takes its line's font from the container
        // The line is drawn with one text's style, so one casting no shadow: the others add theirs over their words
        run.shadows.clear();
        for (int i = 0; i < run.parts.size(); i++) {
            // A floated text is a box in the line, not words of it
            if (!(run.parts.get(i).box().node instanceof InlineText content) || atomic(run.parts.get(i).box())) continue;
            if (content.inlineShadow().isEmpty()) {
                if (!lead.inlineShadow().isEmpty()) lead = content;
            } else {
                run.shadows.add(new InlineText.Shadowed(run.starts[i], run.starts[i + 1], content.inlineShadow()));
            }
        }
        // All alike: the line's own style casts it
        if (lead != null && !lead.inlineShadow().isEmpty()) run.shadows.clear();
        run.lead = lead;
        // A line of boxes alone is still held open by its block's line-height
        run.lineHeight = lineHeight(run.container.node);
        run.shaped = cut(run, lead != null ? request(run, lead, paragraph)
                : CgTextLayout.of(paragraph, run.font.group(run.container.node)).lineHeightOverride(run.lineHeight)
                        .wholePixelLines(wholePixels(run)));
        boolean breaks = lead != null && run.wraps
                && run.container.node.computedStyle().get(StylePropertyRegistry.OVERFLOW_WRAP) == OverflowWrap.BREAK_WORD;
        run.unbroken = breaks ? cut(run, request(run, lead, paragraph).breakLongWords(false)) : null;
    }

    private static CgTextLayout.Request request(Run run, InlineText lead, CgStyledText paragraph) {
        return lead.inlineRequest(paragraph).lineHeightOverride(run.lineHeight)
                .strut(run.font.family(run.container.node).getLayoutMetrics());
    }

    /** The controls {@code unicode-bidi} stands for, put around an inline element's words, as Blink does. */
    private static String opening(String bidi, boolean rtl) {
        return switch (bidi) {
            case "embed" -> rtl ? "\u202B" : "\u202A";
            case "bidi-override" -> rtl ? "\u202E" : "\u202D";
            case "isolate" -> rtl ? "\u2067" : "\u2066";
            case "isolate-override" -> rtl ? "\u2068\u202E" : "\u2068\u202D";
            case "plaintext" -> "\u2068";
            default -> "";
        };
    }

    private static String closing(String bidi) {
        return switch (bidi) {
            case "embed", "bidi-override" -> "\u202C";
            case "isolate", "plaintext" -> "\u2069";
            case "isolate-override" -> "\u202C\u2069";
            default -> "";
        };
    }

    private static boolean isBidiControl(char c) {
        return c >= '\u202A' && c <= '\u202E' || c >= '\u2066' && c <= '\u2069';
    }

    /** What {@code item}'s words and every inline element around them take of the line, about the words' baseline. */
    private static CgInlineExtent extent(Run run, Box item) {
        float pixels = wholePixels(run), risen = 0f;
        CgInlineExtent extent = null;
        for (Box at = item; at != null && at != run.container; at = at.host()) {
            CgInlineExtent own = CgInlineExtent.of(run.font.family(at.node).getLayoutMetrics(), lineHeight(at.node), pixels);
            extent = extent == null ? own : extent.with(own, -risen);
            risen += drop(at);
        }
        return extent;
    }

    /** How much of what raises {@code item}'s words is inside the element whose underline is on them, which so doesn't rise with them. */
    private static float raisedInside(Run run, Box item) {
        float inside = 0f;
        for (Box at = item; at != null && at != run.container; at = at.host()) {
            if (!at.node.computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_LINE).isEmpty()) return inside;
            inside += drop(at);
        }
        return inside;
    }

    /** How far {@code position: relative} draws {@code item}'s words from their place: its own and each inline element's. */
    private static float relativeShift(Run run, Box item, boolean across) {
        float shift = 0f;
        for (Box at = item; at != null && at != run.container; at = at.host()) shift += relative(at, run.container, across);
        return shift;
    }

    private static float relative(Box box, Box against, boolean across) {
        TaffyStyle style = box.bridge.style;
        if (style.position != TaffyPosition.RELATIVE) return 0f;
        return across ? shift(style.inset.left, style.inset.right, against.width)
                : shift(style.inset.top, style.inset.bottom, against.height);
    }

    /** How big the text of the element whose underline is on {@code item}'s words is, against theirs. */
    private static float decoratedSize(Run run, Box item) {
        for (Box at = item; at != null && at != run.container; at = at.host()) {
            ComputedStyle style = at.node.computedStyle();
            if (style.get(StylePropertyRegistry.TEXT_DECORATION_LINE).isEmpty()) continue;
            float own = item.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            return own > 0f ? style.get(StylePropertyRegistry.FONT_SIZE) / own : 1f;
        }
        return 1f;
    }

    /** {@code spans} with room before the first and after the last, {@code drop} lower, as tall as {@code extent}, their lines {@code decorated} lower and {@code scale} as big, drawn {@code shiftX}, {@code shiftY} away. */
    private static void padded(List<CgStyleSpan> spans, float before, float after, float drop, @Nullable CgInlineExtent extent,
                               float decorated, float scale, float shiftX, float shiftY, List<CgStyleSpan> out) {
        for (int i = 0; i < spans.size(); i++) {
            CgStyleSpan span = spans.get(i);
            float start = i == 0 ? before : 0f, end = i == spans.size() - 1 ? after : 0f;
            out.add(start == 0f && end == 0f && drop == 0f && decorated == 0f && scale == 1f && extent == null
                    && shiftX == 0f && shiftY == 0f ? span : new CgStyleSpan(span.start(), span.end(), span.weight(), span.italic(),
                    span.oblique(), span.decorations(), span.argbColor(), span.fontFeatures(), span.baselineShift() + drop,
                    span.decorationArgb(), span.family(), span.box(), start, end, span.palette(), extent, decorated, scale, span.decorationLook(),
                    shiftX, shiftY));
        }
    }

    /** An atomic item as the line holds it, placed by its {@code vertical-align}. */
    private static CgInlineBox inlineBox(Run run, Box item) {
        float zoom = item.zoom;
        float width = (item.width + item.margin.left + item.margin.right) / zoom;
        float height = (item.height + item.margin.top + item.margin.bottom) / zoom;
        return aligned(run, item, width, height, above(item) / zoom);
    }

    /** A box {@code ascent} of which is above its own baseline, set where {@code item}'s {@code vertical-align} says. */
    private static CgInlineBox aligned(Run run, Box item, float width, float height, float ascent) {
        VerticalAlign align = item.node.computedStyle().get(StylePropertyRegistry.VERTICAL_ALIGN);
        String keyword = align.keyword();
        if ("top".equals(keyword) || "bottom".equals(keyword)) {
            return new CgInlineBox(width, height, 0f,
                    "top".equals(keyword) ? CgInlineBox.Edge.TOP : CgInlineBox.Edge.BOTTOM);
        }
        if (!VerticalAlign.BASELINE.equals(align)) {
            CgFontMetrics font = run.font.family(run.container.node).getLayoutMetrics();
            if (wholePixels(run) > 0f) font = font.wholePixels(wholePixels(run));
            float fontSize = item.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
            float line = run.lineHeight > 0 ? run.lineHeight : font.getLineHeight();
            ascent = "middle".equals(keyword) ? (height + font.getXHeight()) / 2f
                    : "-webkit-baseline-middle".equals(keyword) ? height / 2f
                    : "text-top".equals(keyword) ? font.getAscender()
                    : "text-bottom".equals(keyword) ? height - font.getDescender()
                    : ascent - align.shift(fontSize, line);
        }
        return new CgInlineBox(width, ascent, height - ascent);
    }

    /**
     * How thick the first line of the run that fills {@code box}'s child {@code leaf} came out, or its last, {@code width}
     * wide; NaN where {@code leaf} is no run or has no line. In device pixels, as {@code width} is.
     */
    static float lineThickness(Box box, NodeId leaf, float width, boolean last) {
        if (box.inlineRuns == null) return Float.NaN;
        for (Run run : box.inlineRuns) {
            if (!run.leaf.equals(leaf)) continue;
            CgTextLayout laid = flow(run, width / box.zoom).text();
            if (laid == null || laid.lines().isEmpty()) return Float.NaN;
            return laid.baked().lineHeight()[last ? laid.lines().size() - 1 : 0] * box.zoom;
        }
        return Float.NaN;
    }

    /** {@code line-height} in CSS pixels, 0 for {@code normal}. */
    static float lineHeight(UIElement node) {
        float times = node.computedStyle().get(StylePropertyRegistry.LINE_HEIGHT);
        return LineHeightValue.isNormal(times) ? 0f
                : Math.max(0f, LineHeightValue.pixels(times, node.computedStyle().get(StylePropertyRegistry.FONT_SIZE)));
    }

    /** How far an atomic box reaches above the baseline: to its first line's baseline, else its whole margin box. */
    private static float above(Box box) {
        ComputedStyle style = box.node.computedStyle();
        // An inline block that scrolls or hides what overflows it stands on its bottom margin (CSS2 10.8.1)
        boolean onItsEdge = style.get(StylePropertyRegistry.INLINE_DISPLAY) == InlineDisplay.INLINE_BLOCK
                && box.clips() && style.get(StylePropertyRegistry.OVERFLOW_Y) != Overflow.CLIP && style.get(LayoutProperties.DISPLAY) == TaffyDisplay.BLOCK;
        float baseline = onItsEdge ? Float.NaN : baselineOf(box);
        return Float.isNaN(baseline) ? box.height + box.margin.top + box.margin.bottom : baseline + box.margin.top;
    }

    private static float baselineOf(Box box) {
        // An inline-block of lines sits on its last one
        if (box.inlineRuns != null && box.inline.flowsColumns(box)) {
            float inner = box.width - box.border.left - box.border.right - box.padding.left - box.padding.right;
            float at = lastBaseline(box.inlineRuns.get(0), inner / box.zoom) * box.zoom;
            return Float.isNaN(at) ? at : at + box.border.top + box.padding.top;
        }
        if (box.node instanceof Measurable measured) {
            float inner = box.width - box.border.left - box.border.right - box.padding.left - box.padding.right;
            float at = measured.baseline(inner / box.zoom) * box.zoom;
            return Float.isNaN(at) ? at : at + box.border.top + box.padding.top;
        }
        for (Box child : box.hosted) {
            float at = baselineOf(child);
            if (!Float.isNaN(at)) return child.y + at;
        }
        return Float.NaN;
    }

    /**
     * Before the engine computes: every atomic item laid out on its own at its content's width, so the paragraph knows
     * how much room to leave. A run whose box changed size is shaped again. False where every one was measured already.
     */
    boolean measureBoxes(TaffyTree taffy, BoxReader reader) {
        TaffySize<AvailableSpace> content = TaffySize.of(AvailableSpace.maxContent(), AvailableSpace.maxContent());
        if (!anyUnmeasured(taffy)) return false;
        // The innermost first: an inline-block of inline-blocks is as wide as what they measure
        List<Box> inner = new ArrayList<>(containers);
        inner.sort(Comparator.comparingInt(InlineLayout::depth).reversed());
        for (Box container : inner) {
            for (Run run : container.inlineRuns) {
                for (Part part : run.parts) {
                    if (!unmeasured(taffy, part)) continue;
                    if (part.column() != null) RubyLayout.measureBase(taffy, part.box(), part.column(), content);
                    taffy.computeLayout(part.node(), content);
                    for (Box item : part.boxes()) reader.read(item);
                    changed(taffy, run);
                }
            }
        }
        return true;
    }

    private boolean anyUnmeasured(TaffyTree taffy) {
        for (Box container : containers) {
            for (Run run : container.inlineRuns) {
                for (Part part : run.parts) {
                    if (unmeasured(taffy, part)) return true;
                }
            }
        }
        return false;
    }

    private static boolean unmeasured(TaffyTree taffy, Part part) {
        if (!part.atomic()) return false;
        if (taffy.isDirty(part.node())) return true;
        for (Box item : part.boxes()) {
            if (!item.read) return true;
        }
        return false;
    }

    private static int depth(Box box) {
        int depth = 0;
        for (Box up = box.host(); up != null; up = up.host()) depth++;
        return depth;
    }

    /**
     * After a compute, where a container's width is known: an atomic item sized by it, or too wide for it, is laid out
     * against that width. True where another pass is needed.
     */
    boolean apply(TaffyTree taffy, BoxReader reader) {
        boolean again = false;
        for (Box container : containers) {
            float room = container.width - container.border.left - container.border.right - container.padding.left
                    - container.padding.right;
            if (room <= 0f) continue;
            if (ColumnLayout.columned(container.node.computedStyle()) && flowsColumns(container)) {
                room = ColumnLayout.geometry(container, room).width();
            }
            for (Run run : container.inlineRuns) {
                for (Part part : run.parts) {
                    Box item = part.box();
                    if (!atomic(item)) continue;
                    boolean percent = part.column() == null
                            && item.bridge.style.size.width.getType() == TaffyDimension.Type.PERCENT;
                    FloatSize was = sizeOf(taffy, part);
                    if (!percent && was.width <= room + 0.5f) continue;
                    float x = item.x, y = item.y;
                    taffy.computeLayout(part.node(),
                            TaffySize.of(AvailableSpace.definite(room), AvailableSpace.maxContent()));
                    for (Box each : part.boxes()) reader.read(each);
                    // Read back as if alone at the origin: its place is the lines' to say
                    if (part.column() == null) {
                        item.x = x;
                        item.y = y;
                    }
                    FloatSize now = sizeOf(taffy, part);
                    if (Math.abs(was.width - now.width) < 0.5f && Math.abs(was.height - now.height) < 0.5f) continue;
                    changed(taffy, run);
                    again = true;
                }
            }
        }
        return again;
    }

    /** An atomic part's border box, in device pixels. */
    private static FloatSize sizeOf(TaffyTree taffy, Part part) {
        if (part.column() == null) return new FloatSize(part.box().width, part.box().height);
        var size = taffy.getLayout(part.column().node()).size();
        return new FloatSize(size.width, size.height);
    }

    /** How high {@code part}'s first base reaches from its baseline, in CSS pixels; 0 with none. */
    private static float baseAscent(Part part) {
        for (Box child : part.boxes()) {
            if (child.node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY) == InlineDisplay.RUBY_TEXT) continue;
            float baseline = baselineOf(child);
            return Float.isNaN(baseline) ? 0f : baseline / part.box().zoom;
        }
        return 0f;
    }

    /** A ruby column in the line, on the baseline of its first base. */
    private static CgInlineBox columnBox(TaffyTree taffy, Run run, Part part, int at) {
        float zoom = part.box().zoom;
        FloatSize size = sizeOf(taffy, part);
        float ascent = Float.NaN;
        for (Box child : part.boxes()) {
            if (child.node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY) == InlineDisplay.RUBY_TEXT) continue;
            float baseline = baselineOf(child);
            ascent = Float.isNaN(baseline) ? size.height : taffy.getLayout(child.taffyId).location().y + baseline;
            break;
        }
        if (Float.isNaN(ascent)) ascent = RubyLayout.emptyBaseline(part.box(), part.column(), size.height);
        float[] reach = RubyLayout.overhang(part.box(), part.column(), size.width);
        return aligned(run, part.box(), size.width / zoom, size.height / zoom, ascent / zoom)
                .overhanging(takesOverhang(run, at - 1, part.box()) ? reach[0] / zoom : 0f,
                        takesOverhang(run, at + 1, part.box()) ? reach[1] / zoom : 0f);
    }

    /** Whether the part at {@code index} is text no larger than {@code ruby}'s, which an annotation may reach over. */
    private static boolean takesOverhang(Run run, int index, Box ruby) {
        if (index < 0 || index >= run.parts.size()) return false;
        Box beside = run.parts.get(index).box();
        return beside.node instanceof InlineText && beside.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE)
                <= ruby.node.computedStyle().get(StylePropertyRegistry.FONT_SIZE);
    }

    /** After the engine computed: each item's box, from where its characters fell. */
    void place(TaffyTree taffy) {
        for (Box container : containers) {
            for (Run run : container.inlineRuns) place(taffy, run);
        }
        for (Box container : containers) hangMarkers(taffy, container);
    }

    /** Sets the marker of each list item that starts with {@code container}'s first line on that line's baseline. */
    private static void hangMarkers(TaffyTree taffy, Box container) {
        Run run = container.inlineRuns.get(0);
        float y = Float.NaN;
        for (Box at = container; at.host() != null; at = at.host()) {
            Box marker = markerOf(at);
            if (marker != null) {
                if (Float.isNaN(y)) {
                    Layout leaf = taffy.getLayout(run.leaf);
                    CgTextLayout laid = flow(run, leaf.size().width / container.zoom).text();
                    if (laid == null || laid.lines().isEmpty()) return;
                    y = leaf.location().y + (halfLeading(run, laid) + laid.baked().lineAscent()[0] - trim(run, laid, true)) * container.zoom;
                    for (Box below = container; below != at; below = below.host()) y += below.y;
                }
                float baseline = baselineOf(marker);
                if (!Float.isNaN(baseline) && marker.y != y - baseline) {
                    marker.y = y - baseline;
                    marker.tree.transformsChanged(marker);
                    marker.node.repaint();
                }
            }
            if (edge(at.host(), true) != at) return;
            if (!Float.isNaN(y)) y += at.y;
        }
    }

    /** The marker hung outside {@code item}, or null. */
    @Nullable
    private static Box markerOf(Box item) {
        for (int i = 0; i < item.hosted.size(); i++) {
            Box each = item.hosted.get(i);
            if (each.node.isPseudo(GeneratedContent.MARKER)) return outOfFlow(each) ? each : null;
        }
        return null;
    }

    /** Where line {@code line} starts across, in the leaf's CSS pixels, and how far down its column moves it. */
    private static float[] lineCorner(Run run, Flowed flowed, int line, float leafWidth) {
        CgTextLayout laid = flowed.text();
        float height = laid.baked().lineHeight()[line], width = 0f;
        for (CgShapedRun shaped : laid.lines().get(line)) width += shaped.totalAdvance();
        Columns columns = flowed.columns();
        float x = lineStart(run.container, columns != null ? columns.width()
                : leafWidth - flowed.shape().right(line * height, height), width);
        if (columns == null) return new float[] { x, 0f };
        int column = line / columns.each();
        return new float[] { x + column * (columns.width() + columns.gap()), column * columns.tall() };
    }

    /** The lines of {@code box}'s runs, in its CSS pixels. */
    /** The stretch of a line an atomic item stands in: as wide as it, as tall as the line. */
    interface LineSlot {
        void slot(UIElement item, float x, float y, float width, float height);
    }

    /** Where each chosen atomic item (a picture) sits in {@code box}'s lines, in the coordinates of {@link #lines}. */
    void atomics(Box box, Predicate<UIElement> chosen, LineSlot out) {
        float zoom = box.zoom;
        for (Run run : box.inlineRuns) {
            for (int i = 0; i < run.parts.size(); i++) {
                Part part = run.parts.get(i);
                UIElement item = part.box().node;
                if (!part.atomic() || floated(part.box()) || !chosen.test(item)) continue;
                Layout leaf = box.tree.taffy.getLayout(run.leaf);
                Flowed flowed = flow(run, leaf.size().width / zoom);
                CgTextLayout laid = flowed.text();
                if (laid == null) continue;
                float top = leaf.location().y / zoom - (flowed.columns() == null ? trim(run, laid, true) : 0f);
                for (int line = 0; line < laid.lines().size(); line++) {
                    float[] corner = lineCorner(run, flowed, line, leaf.size().width / zoom);
                    float x = leaf.location().x / zoom + corner[0], y = top - corner[1];
                    float height = laid.baked().lineHeight()[line];
                    CgTextHits.of(laid, line, run.text).spans(run.starts[i], run.starts[i] + 1,
                            (x0, x1) -> out.slot(item, x + x0, y, x1 - x0, height));
                    top += height;
                }
            }
        }
    }

    void lines(Box box, Consumer<TextHit> out) {
        float zoom = box.zoom;
        for (Run run : box.inlineRuns) {
            Layout leaf = box.tree.taffy.getLayout(run.leaf);
            Flowed flowed = flow(run, leaf.size().width / zoom);
            CgTextLayout laid = flowed.text();
            if (laid == null || run.pieces.isEmpty()) continue;
            float top = leaf.location().y / zoom - (flowed.columns() == null ? trim(run, laid, true) : 0f);
            for (int line = 0; line < laid.lines().size(); line++) {
                float[] corner = lineCorner(run, flowed, line, leaf.size().width / zoom);
                float height = laid.baked().lineHeight()[line];
                out.accept(new TextLine(box, leaf.location().x / zoom + corner[0], top - corner[1], height,
                        CgTextHits.of(laid, line, run.text), run.pieces));
                top += height;
            }
        }
    }

    private void place(TaffyTree taffy, Run run) {
        Layout leaf = taffy.getLayout(run.leaf);
        float zoom = run.container.zoom;
        Flowed flowed = flow(run, leaf.size().width / zoom);
        CgTextLayout laid = flowed.text();
        // Where each part lies on each line it reaches: left, top, right, bottom in the leaf's CSS pixels
        List<TreeMap<Integer, float[]>> rects = new ArrayList<>();
        for (int i = 0; i < run.parts.size(); i++) rects.add(new TreeMap<>());
        float half = laid == null ? 0f : halfLeading(run, laid);
        float lineTop = laid == null ? 0f : half - trim(run, laid, true);
        for (int line = 0; laid != null && line < laid.lines().size(); line++) {
            List<CgShapedRun> runs = laid.lines().get(line);
            float height = laid.baked().lineHeight()[line], ascent = laid.baked().lineAscent()[line];
            float[] corner = lineCorner(run, flowed, line, leaf.size().width / zoom);
            float x = corner[0], top = lineTop - corner[1];
            int paragraph = laid.baked().lineTextStart()[line];
            for (int r = 0; r < runs.size(); r++) {
                CgShapedRun shaped = runs.get(r);
                int at = paragraph + shaped.sourceStart(), item = 0;
                while (item + 1 < run.parts.size() && at >= run.starts[item + 1]) item++;
                float from = x, to = x + shaped.totalAdvance();
                x = to;
                // The indent past a float: empty, and no part of the item whose offset it carries
                if (shaped.inlineBox() == null && shaped.sourceStart() == shaped.sourceEnd()) continue;
                float y0, y1;
                if (shaped.inlineBox() != null) {
                    CgInlineBox box = shaped.inlineBox();
                    y0 = box.edge() == CgInlineBox.Edge.TOP ? top - half
                            : box.edge() == CgInlineBox.Edge.BOTTOM ? top - half + height - box.ascent() - box.descent()
                            : top + ascent - box.ascent() + shaped.baselineShift();
                    y1 = y0 + shaped.inlineBox().ascent() + shaped.inlineBox().descent();
                } else {
                    // The font's own height about the baseline, as a browser fills an inline box
                    float baseline = top + ascent + shaped.baselineShift();
                    CgFontMetrics font = shaped.resolvedFont() == null ? null : metrics(run, shaped.resolvedFont());
                    y0 = font == null ? top : baseline - font.getAscender();
                    y1 = font == null ? top + height : baseline + font.getDescender();
                    // A space the line ends with hangs outside the box
                    if (r == runs.size() - 1) to -= hanging(run, at, shaped);
                }
                float[] rect = rects.get(item).get(line);
                if (rect == null) rects.get(item).put(line, new float[] { from, y0, to, y1 });
                else join(rect, new float[] { from, y0, to, y1 });
            }
            lineTop += height;
        }
        Map<Box, TreeMap<Integer, float[]>> placed = new IdentityHashMap<>();
        for (int i = 0, floats = 0; i < run.parts.size(); i++) {
            Box item = run.parts.get(i).box();
            if (floated(item)) {
                float[] at = flowed.floats().get(floats++);
                float x = leaf.location().x + at[0] * zoom + item.margin.left;
                float y = leaf.location().y + at[1] * zoom + item.margin.top;
                TreeMap<Integer, float[]> lines = new TreeMap<>();
                lines.put(0, new float[] { x, y, x + item.width, y + item.height });
                placed.put(item, lines);
                continue;
            }
            if (rects.get(i).isEmpty()) continue;
            RubyLayout.Column column = run.parts.get(i).column();
            if (column != null) {
                // The column has no box: what is under it is placed from where it fell
                for (Map.Entry<Integer, float[]> each : rects.get(i).entrySet()) {
                    float x = leaf.location().x + each.getValue()[0] * zoom + run.parts.get(i).before();
                    float y = leaf.location().y + each.getValue()[1] * zoom;
                    for (Box child : column.boxes()) {
                        var at = taffy.getLayout(child.taffyId).location();
                        TreeMap<Integer, float[]> lines = new TreeMap<>();
                        lines.put(each.getKey(), new float[] { x + at.x, y + at.y,
                                x + at.x + child.width, y + at.y + child.height });
                        placed.put(child, lines);
                    }
                }
                continue;
            }
            TreeMap<Integer, float[]> lines = new TreeMap<>();
            for (Map.Entry<Integer, float[]> each : rects.get(i).entrySet()) {
                float[] css = each.getValue();
                float x = leaf.location().x + css[0] * zoom, y = leaf.location().y + css[1] * zoom;
                float width = (css[2] - css[0]) * zoom, height = (css[3] - css[1]) * zoom;
                if (atomic(item)) {
                    x += item.margin.left + run.parts.get(i).before();
                    y += item.margin.top;
                    width = item.width;
                    height = item.height;
                }
                lines.put(each.getKey(), new float[] { x, y, x + width, y + height });
            }
            placed.put(item, lines);
        }
        for (Box item : run.items) write(item, run.container, placed, 0f, 0f);
    }

    /** How wide the spaces at the end of {@code shaped} are: glyphs a browser leaves outside the line. */
    private static float hanging(Run run, int at, CgShapedRun shaped) {
        float[] advances = shaped.advancesX();
        float width = 0f;
        int end = at + shaped.sourceEnd() - shaped.sourceStart();
        for (int glyph = advances.length - 1; !shaped.rtl() && glyph >= 0 && end > at && run.text.charAt(end - 1) == ' ';
             glyph--, end--) {
            width += advances[glyph];
        }
        return width;
    }

    /** {@code box}'s rectangle from the lines, and its descendants', each relative to its host as every box is. */
    private void write(Box box, Box container, Map<Box, TreeMap<Integer, float[]>> placed, float hostX, float hostY) {
        boolean element = !placed.containsKey(box);
        TreeMap<Integer, float[]> lines = element ? union(box, placed) : placed.get(box);
        if (lines == null) return;
        if (element) edges(box, lines);
        // The engine never laid an item out, so its edges come from its style
        if (element || box.node instanceof InlineText) {
            TaffyStyle style = box.bridge.style;
            box.border = new FloatRect(length(style.border.left), length(style.border.right), length(style.border.top),
                    length(style.border.bottom));
            box.padding = new FloatRect(length(style.padding.left), length(style.padding.right), length(style.padding.top),
                    length(style.padding.bottom));
        }
        float[] all = null;
        for (float[] line : lines.values()) {
            if (all == null) all = line.clone();
            else join(all, line);
        }
        float[] fragments = null;
        if (lines.size() > 1) {
            fragments = new float[lines.size() * 4];
            int i = 0;
            for (float[] line : lines.values()) {
                fragments[i++] = line[0] - all[0];
                fragments[i++] = line[1] - all[1];
                fragments[i++] = line[2] - line[0];
                fragments[i++] = line[3] - line[1];
            }
        }
        float x = all[0] - hostX, y = all[1] - hostY, width = all[2] - all[0], height = all[3] - all[1];
        // position: relative moves a box off its place in the line, and no neighbour; what is in it moves with it,
        // and its words are shifted in the paragraph's spans
        x += relative(box, container, true);
        y += relative(box, container, false);
        // Lines are laid horizontal and their words turned as drawn; an item draws itself, so it is put where it is seen
        if (container.writing != null && box.host() == container && box.isAtomicInLine()) {
            float along = x, across = y, long_ = width, thick = height;
            x = container.writing == WritingMode.VERTICAL_RL || container.writing == WritingMode.SIDEWAYS_RL
                    ? container.width - across - thick : across;
            y = container.writing == WritingMode.SIDEWAYS_LR ? container.height - along - long_ : along;
            width = thick;
            height = long_;
        }
        if (x != box.x|| y != box.y || width != box.width || height != box.height
                || !Arrays.equals(fragments, box.fragments)) {
            box.x = x;
            box.y = y;
            box.width = width;
            box.height = height;
            box.fragments = fragments;
            box.tree.transformsChanged(box);
            box.node.repaint();
        }
        if (element) {
            for (Box child : box.hosted) write(child, container, placed, all[0], all[1]);
        }
    }

    // The start inset wins; the end one pulls the other way
    private static float shift(LengthPercentageAuto start, LengthPercentageAuto end, float against) {
        if (!start.isAuto()) return start.isPercent() ? start.getValue() * against : start.resolveOrZero(against);
        if (!end.isAuto()) return -(end.isPercent() ? end.getValue() * against : end.resolveOrZero(against));
        return 0f;
    }

    /** An inline element's padding and border about its words:above and below every line, not its margin at the ends. */
    private static void edges(Box box, TreeMap<Integer, float[]> lines) {
        TaffyStyle style = box.bridge.style;
        float top = length(style.padding.top) + length(style.border.top);
        float bottom = length(style.padding.bottom) + length(style.border.bottom);
        for (float[] line : lines.values()) {
            line[1] -= top;
            line[3] += bottom;
        }
        lines.firstEntry().getValue()[0] += length(style.margin.left);
        lines.lastEntry().getValue()[2] -= length(style.margin.right);
    }

    /** Line by line, what {@code box} or anything in it covers, as new rectangles; null where nothing does. */
    private static TreeMap<Integer, float[]> union(Box box, Map<Box, TreeMap<Integer, float[]>> placed) {
        TreeMap<Integer, float[]> own = placed.get(box);
        TreeMap<Integer, float[]> out = null;
        if (own != null) {
            out = new TreeMap<>();
            for (Map.Entry<Integer, float[]> each : own.entrySet()) out.put(each.getKey(), each.getValue().clone());
            return out;
        }
        for (Box child : box.hosted) {
            TreeMap<Integer, float[]> inner = union(child, placed);
            if (inner == null) continue;
            if (out == null) {
                out = inner;
                continue;
            }
            for (Map.Entry<Integer, float[]> each : inner.entrySet()) {
                float[] rect = out.putIfAbsent(each.getKey(), each.getValue());
                if (rect != null) join(rect, each.getValue());
            }
        }
        return out;
    }

    private static void join(float[] into, float[] other) {
        into[0] = Math.min(into[0], other[0]);
        into[1] = Math.min(into[1], other[1]);
        into[2] = Math.max(into[2], other[2]);
        into[3] = Math.max(into[3], other[3]);
    }

    /** CSS's half-leading: a line's room beyond the font, split above and below, where a line height sets it. */
    private static float halfLeading(Run run, CgTextLayout laid) {
        float height = run.lineHeight > 0 ? run.lineHeight : laid.metrics().getLineHeight();
        return laid.metrics().halfLeading(height, wholePixels(run));
    }

    /** Device pixels per CSS pixel where {@code run}'s line metrics are whole pixels, as Blink's are; 0 elsewhere. */
    private static float wholePixels(Run run) {
        return run.container.node.getStyle().wholePixels() ? run.container.zoom : 0f;
    }

    /** {@code font}'s metrics as {@code run}'s lines measure them. */
    private static CgFontMetrics metrics(Run run, CgFont font) {
        float pixels = wholePixels(run);
        return pixels > 0f ? font.getMetrics().wholePixels(pixels) : font.getMetrics();
    }

    /** Where a line {@code width} wide starts in {@code room}, as the container aligns its text. */
    private static float lineStart(Box container, float room, float width) {
        return Math.max(0f, room - width) * container.node.computedStyle()
                .get(StylePropertyRegistry.TEXT_ALIGN).leadingFraction();
    }

    /** What a run draws: its paragraph and where in the container, in the container's CSS pixels. */
    record Drawn(CgTextLayout layout, InlineText lead, List<InlineText.Shadowed> shadows, float x, float y,
            @Nullable Columns columns) {
    }

    Drawn drawn(TaffyTree taffy, Run run) {
        Layout leaf = taffy.getLayout(run.leaf);
        float zoom = run.container.zoom;
        Flowed flowed = flow(run, leaf.size().width / zoom);
        CgTextLayout laid = flowed.text();
        return laid == null || run.lead == null ? null : new Drawn(laid, run.lead, run.shadows,
                leaf.location().x / zoom, leaf.location().y / zoom + halfLeading(run, laid)
                - (flowed.columns() == null ? trim(run, laid, true) : 0f), flowed.columns());
    }

    /** Reads one box's subtree out of the engine, as the tree does after a compute. */
    interface BoxReader {
        void read(Box box);
    }
}
