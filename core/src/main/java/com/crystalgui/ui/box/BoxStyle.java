package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.lanes.FitTolerance;
import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgui.style.property.visual.lanes.GridLanesDirection;
import com.crystalgui.style.property.visual.lanes.LanesPack;
import dev.vfyjxf.taffy.style.LanesStyle;
import com.crystalgui.style.CssLength;
import dev.vfyjxf.taffy.style.AlignItems;
import com.crystalgui.style.property.layout.FlexShorthand;
import dev.vfyjxf.taffy.style.TableStyle;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.property.layout.FlowDisplay;
import com.crystalgui.style.property.visual.scroll.PositionScheme;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.TaffyBridge;
import dev.vfyjxf.taffy.style.TaffyDirection;
import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.BorderStyle;
import org.jetbrains.annotations.Nullable;
import dev.vfyjxf.taffy.geometry.TaffyLine;
import com.crystalgui.style.property.layout.grid.GridValue;
import com.crystalgui.style.property.layout.grid.Grid;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.visual.ContainerType;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.LegacyBoxProperties;
import com.crystalgui.style.property.layout.length.LPSize;
import dev.vfyjxf.taffy.style.AlignContent;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * The ONE mapper from a node's {@link ComputedStyle} to the layout engine's style.
 *
 * <p>The old engine reached the layout engine through a listener per property — forty-odd
 * {@code createSetter} calls firing one at a time as candidates resolved, which is why a layout
 * property that cascaded correctly could still "change nothing on screen" when its listener was
 * missing (the "Adding a CSS property" step 5 trap). Here the box tree reads the whole computed
 * style at once, after the style pass, and writes the whole layout style: there is no listener to
 * forget.</p>
 *
 * <h3>Starting values</h3>
 *
 * <p>What an unset property starts at depends on the element's {@link com.crystalgui.style.CssDefaults}: a
 * browser's, or this engine's (a flexbox column that doesn't shrink, sized by its border box). Every one comes from
 * {@link ComputedStyle#get}, so a layout property added here never states a default of its own.</p>
 *
 * <p>The bridge is reused for its value conversions (our {@code LengthPercentageAuto} into the
 * engine's {@code LengthPercentage}, our grid types into track lists), not for its defaults.</p>
 */
public final class BoxStyle {

    private BoxStyle() {
    }

    /** {@code position: static}: said outright, or the web's set with no {@code position} written from a sheet or Java. */
    static boolean isStatic(ComputedStyle c) {
        return c.get(StylePropertyRegistry.POSITION_SCHEME) == PositionScheme.STATIC
                && c.get(LayoutProperties.POSITION) == TaffyPosition.RELATIVE
                // Java writes the box alone, so `relative` from there leaves the scheme unset
                && (c.isSet(StylePropertyRegistry.POSITION_SCHEME) || !c.isSet(LayoutProperties.POSITION));
    }

    /** Writes every layout-facing value of {@code computed} into {@code bridge}'s style. */
    public static void apply(TaffyBridge bridge, ComputedStyle c) {
        apply(bridge, c, false);
    }

    /**
     * As {@link #apply(TaffyBridge, ComputedStyle)}, forcing {@code position: absolute} when the box
     * is <b>hosted somewhere other than its natural parent</b>.
     *
     * <h3>Hosting IS out-of-flow, and nothing else was saying so</h3>
     *
     * <p>A promoted popup keeps whatever {@code position} it cascaded to, so it arrived in the top
     * layer as an ordinary flex ITEM — and the top layer is a zero-sized box, so with this engine's
     * CSS-initial {@code flex-shrink: 1} the popup was compressed to nothing. Measured on a popover
     * whose text child laid out at 56x52 inside a parent box of 60x4: it painted, it was hit-testable,
     * and it clipped its own content away, which on screen is a popup that does not open.</p>
     *
     * <p>The old engine forced this from the widget side — top-layer promotion wrote
     * {@code position: absolute} at IMPORTANT origin, and {@code widgets/resizer.css} still says so in a
     * comment. The new engine may not write into the cascade at all, and should not have to: being
     * hosted somewhere other than where you sit in the tree is exactly what out-of-flow MEANS, so it
     * is the box tree's fact rather than a style a widget has to remember.</p>
     */
    public static void apply(TaffyBridge bridge, ComputedStyle c, boolean hosted) {
        apply(bridge, c, hosted, false);
    }

    /**
     * @param mirrorRoot whether this box is the root of a MIRROR, which is laid out at its host's
     *                   origin rather than at the insets its source node carries
     */
    /** A side's used width: 0 when unset or when its style is {@code none} or {@code hidden}, as CSS computes it. */
    private static final LengthPercentageAuto MEDIUM = LengthPercentageAuto.length(3f);

    /** {@code legacy} and {@code anchor-center} are plain positions to layout; {@link AnchorLayout} reads the latter. */
    private static AlignItems centred(AlignItems align) {
        return switch (align) {
            case ANCHOR_CENTER, LEGACY_LEFT, LEGACY_RIGHT, LEGACY_CENTER -> align.keyword();
            default -> align;
        };
    }

    private static LengthPercentageAuto borderWidth(ComputedStyle c, StyleProperty<LengthPercentageAuto> width,
                                                    StyleProperty<BorderStyle> style) {
        if (!c.get(style).draws()) return LengthPercentageAuto.ZERO;
        // CSS's medium, where a side has a style and no width
        LengthPercentageAuto value = c.isSet(width) ? c.get(width) : MEDIUM;
        // Whole device pixels, as Blink's line widths
        if (value.isLength()) return LengthPercentageAuto.length(ZoomedLengths.lineWidth(value.getValue(), c.effectiveZoom()));
        return ZoomedLengths.of(value, c.effectiveZoom());
    }

    public static void apply(TaffyBridge bridge, ComputedStyle c, boolean hosted, boolean mirrorRoot) {
        // Taffy lays out in device pixels: every length at the box's effective zoom, as Blink resolves them
        float z = c.effectiveZoom();
        bridge.setDisplay(c.get(LayoutProperties.DISPLAY));
        bridge.setFloat(c.get(LayoutProperties.FLOAT));
        bridge.setClear(c.get(LayoutProperties.CLEAR));
        bridge.setFlowRoot(c.get(LayoutProperties.FLOW_DISPLAY) == FlowDisplay.FLOW_ROOT
                || c.get(StylePropertyRegistry.INLINE_DISPLAY) == InlineDisplay.INLINE_BLOCK
                || WebCompat.containsLayoutOrPaint(c));
        boolean widthHeld = WebCompat.containsSize(c, true), heightHeld = WebCompat.containsSize(c, false);
        bridge.setContainedSize(widthHeld ? z * WebCompat.intrinsicSize(c, true, Float.NaN) : Float.NaN,
                heightHeld ? z * WebCompat.intrinsicSize(c, false, Float.NaN) : Float.NaN);
        bridge.setOverflow(StylePropertyRegistry.toTaffyOverflow(c.get(StylePropertyRegistry.OVERFLOW_X)),
                StylePropertyRegistry.toTaffyOverflow(c.get(StylePropertyRegistry.OVERFLOW_Y)));
        // A grid laid on the screen's axes has its columns the way its rows stack
        TaffyDirection direction = c.get(LayoutProperties.DIRECTION);
        // A swapped vertical-rl grid's RTL is the layout's own, and nothing in it inherits that
        if (bridge.swapsPlacement() && direction.isInherit()) direction = TaffyDirection.LTR;
        if (bridge.swapsGrid()) {
            direction = TurnedLayout.rightToLeft(c.get(LayoutProperties.WRITING_MODE)) ? TaffyDirection.RTL : TaffyDirection.LTR;
        }
        bridge.setDirection(direction);
        String contain = c.get(WebCompat.CONTAIN);
        bridge.setSizeContained(contain.equals("strict") || (" " + contain + " ").contains(" size "));
        // Its columns are the screen's rows, and run the way its lines do
        bridge.setGridRowsReversed(bridge.swapsGrid() && (c.get(LayoutProperties.DIRECTION) == TaffyDirection.RTL)
                != (c.get(LayoutProperties.WRITING_MODE) == WritingMode.SIDEWAYS_LR));
        bridge.setPosition(hosted ? TaffyPosition.ABSOLUTE : c.get(LayoutProperties.POSITION));
        bridge.setBoxSizing(c.get(LayoutProperties.BOX_SIZING));

        // Flex -- the two divergent defaults go back to CSS's when nothing set them.
        bridge.setFlexDirection(c.isSet(LegacyBoxProperties.WEBKIT_BOX_ORIENT) || c.isSet(LegacyBoxProperties.WEBKIT_BOX_DIRECTION)
                ? LegacyBoxProperties.flexDirection(c.get(LegacyBoxProperties.WEBKIT_BOX_ORIENT),
                        c.get(LegacyBoxProperties.WEBKIT_BOX_DIRECTION))
                : c.get(LayoutProperties.FLEX_DIRECTION));
        bridge.setFlexShrink(c.get(LayoutProperties.FLEX_SHRINK));
        bridge.setFlexWrap(c.get(LayoutProperties.FLEX_WRAP));
        bridge.setFlexLineCount(c.get(LayoutProperties.FLEX_LINE_COUNT));
        TaffyDimension basis = c.get(LayoutProperties.FLEX_BASIS);
        // The 0% that `flex: 1` leaves out is 0px to today's layout
        if (!c.webDefaults() && FlexShorthand.isOmitted(basis)) basis = TaffyDimension.length(0f);
        bridge.setFlexBasis(ZoomedLengths.of(basis, z));
        bridge.setFlexGrow(c.get(LayoutProperties.FLEX_GROW));

        bridge.setWebLayout(c.webDefaults());

        // Alignment
        bridge.setAlignItems(c.get(LayoutProperties.ALIGN_ITEMS));
        bridge.setAlignSelf(centred(c.get(LayoutProperties.ALIGN_SELF)));
        // `normal` stretches, as CSS does; a flexbox that says nothing starts its lines at the top (style/CLAUDE.md)
        AlignContent alignContent = c.get(LayoutProperties.ALIGN_CONTENT);
        bridge.setAlignContent(alignContent != AlignContent.AUTO ? alignContent
                : bridge.style.display == TaffyDisplay.GRID || c.webDefaults() || c.isSet(LayoutProperties.ALIGN_CONTENT)
                ? null : AlignContent.FLEX_START);
        bridge.setJustifyItems(centred(c.get(LayoutProperties.JUSTIFY_ITEMS)));
        bridge.setJustifySelf(centred(c.get(LayoutProperties.JUSTIFY_SELF)));
        // `normal` is Taffy's unset: flex-start in a flex line, and a grid's auto columns stretch
        AlignContent justify = c.get(LayoutProperties.JUSTIFY_CONTENT);
        bridge.setJustifyContent(justify == AlignContent.AUTO ? null : justify);
        bridge.setAspectRate(c.isSet(LayoutProperties.ASPECT_RATIO) ? Math.abs(c.get(LayoutProperties.ASPECT_RATIO)) : Float.NaN);
        table(bridge, c);

        // Box -- min-size back to CSS's `auto`.
        // A MIRROR ROOT TAKES NO INSETS FROM ITS SOURCE. It shares the source node, so it shares the
        // source's computed style -- and a window's style carries the `left`/`top` that place it on the
        // DESKTOP. Applied to the copy those became an offset inside the thumbnail, so a taskbar
        // preview drew its picture at the window's own desktop position scaled down: a window near the
        // left edge came out slightly off-centre and one near the right was drawn outside the preview
        // panel entirely, over the taskbar. Which reads as a broken preview rather than a correctly
        // drawn picture in the wrong place.
        //
        // THE OLD ENGINE DID THE SAME THING IN THE OTHER COORDINATE SYSTEM, which is what confirms this
        // is the right seam rather than a patch. Its thumbnail composed a pose by hand and its third
        // line was `pose.translate(-src.getX(), -src.getY(), 0f)`, commented "put the window's own
        // origin at zero" -- there, elements drew at ABSOLUTE layout coordinates, so cancelling the
        // source's position was a translation. Here geometry is host-relative and the same statement is
        // made by not applying the source's insets at all. That line simply had no counterpart in the
        // port: the two before it (translate to the picture, then scale) became the caller's transform
        // and were carried over, and the one that cancels the origin was the one with nowhere to go.
        //
        // Zero rather than `auto`, because `auto` on an absolutely positioned box means the STATIC
        // position -- where it would have sat in flow -- and a mirror root has no flow to fall back on.
        // Where the picture actually goes is the caller's business, written as a TRANSFORM on the
        // returned box; see BoxTree.mirror, which says so for exactly this reason.
        // A sticky box's insets are where it holds, not a relative offset (@see Sticky), and a static box has none
        boolean unmoved = !hosted && (c.get(StylePropertyRegistry.POSITION_SCHEME) == PositionScheme.STICKY || isStatic(c));
        LengthPercentageAuto free = LengthPercentageAuto.AUTO;
        bridge.setLeft(mirrorRoot ? LengthPercentageAuto.ZERO : unmoved ? free : ZoomedLengths.of(c.get(LayoutProperties.LEFT), z));
        bridge.setTop(mirrorRoot ? LengthPercentageAuto.ZERO : unmoved ? free : ZoomedLengths.of(c.get(LayoutProperties.TOP), z));
        bridge.setRight(unmoved ? free : ZoomedLengths.of(c.get(LayoutProperties.RIGHT), z));
        bridge.setBottom(unmoved ? free : ZoomedLengths.of(c.get(LayoutProperties.BOTTOM), z));
        bridge.setWidth(ZoomedLengths.of(c.get(LayoutProperties.WIDTH), z));
        bridge.setHeight(ZoomedLengths.of(c.get(LayoutProperties.HEIGHT), z));
        bridge.setMinWidth(ZoomedLengths.of(c.get(LayoutProperties.MIN_WIDTH), z));
        bridge.setMinHeight(ZoomedLengths.of(c.get(LayoutProperties.MIN_HEIGHT), z));
        // 0 by default for flexboxes, but a grid's columns never get narrower than what's in them unless a sheet says so
        bridge.setMinUnset(!c.isSet(LayoutProperties.MIN_WIDTH), !c.isSet(LayoutProperties.MIN_HEIGHT));
        bridge.setMaxWidth(ZoomedLengths.of(c.get(LayoutProperties.MAX_WIDTH), z));
        bridge.setMaxHeight(ZoomedLengths.of(c.get(LayoutProperties.MAX_HEIGHT), z));
        // The registry's initial for a margin, a padding and a border is `auto`, which is not CSS's (0) -- and an auto margin on
        // an absolutely positioned box CENTRES it in its free space, which is how every unset margin
        // put every popup somewhere plausible and wrong. Unset means zero.
        bridge.setMarginLeft(c.isSet(LayoutProperties.MARGIN_LEFT) ? ZoomedLengths.of(c.get(LayoutProperties.MARGIN_LEFT), z) : LengthPercentageAuto.ZERO);
        bridge.setMarginTop(c.isSet(LayoutProperties.MARGIN_TOP) ? ZoomedLengths.of(c.get(LayoutProperties.MARGIN_TOP), z) : LengthPercentageAuto.ZERO);
        bridge.setMarginRight(c.isSet(LayoutProperties.MARGIN_RIGHT) ? ZoomedLengths.of(c.get(LayoutProperties.MARGIN_RIGHT), z) : LengthPercentageAuto.ZERO);
        bridge.setMarginBottom(c.isSet(LayoutProperties.MARGIN_BOTTOM) ? ZoomedLengths.of(c.get(LayoutProperties.MARGIN_BOTTOM), z) : LengthPercentageAuto.ZERO);
        bridge.setPaddingLeft(c.isSet(LayoutProperties.PADDING_LEFT) ? ZoomedLengths.of(c.get(LayoutProperties.PADDING_LEFT), z) : LengthPercentageAuto.ZERO);
        bridge.setPaddingTop(c.isSet(LayoutProperties.PADDING_TOP) ? ZoomedLengths.of(c.get(LayoutProperties.PADDING_TOP), z) : LengthPercentageAuto.ZERO);
        bridge.setPaddingRight(c.isSet(LayoutProperties.PADDING_RIGHT) ? ZoomedLengths.of(c.get(LayoutProperties.PADDING_RIGHT), z) : LengthPercentageAuto.ZERO);
        bridge.setPaddingBottom(c.isSet(LayoutProperties.PADDING_BOTTOM) ? ZoomedLengths.of(c.get(LayoutProperties.PADDING_BOTTOM), z) : LengthPercentageAuto.ZERO);
        bridge.setBorderLeft(borderWidth(c, LayoutProperties.BORDER_LEFT, StylePropertyRegistry.BORDER_LEFT_STYLE));
        bridge.setBorderTop(borderWidth(c, LayoutProperties.BORDER_TOP, StylePropertyRegistry.BORDER_TOP_STYLE));
        bridge.setBorderRight(borderWidth(c, LayoutProperties.BORDER_RIGHT, StylePropertyRegistry.BORDER_RIGHT_STYLE));
        bridge.setBorderBottom(borderWidth(c, LayoutProperties.BORDER_BOTTOM, StylePropertyRegistry.BORDER_BOTTOM_STYLE));

        // Gaps: shorthand first, longhands over it, and a reset first so a withdrawn gap is withdrawn.
        //
        // EVERY INPUT TO ITS OWN "UNSET" VALUE, and AUTO for the three longhands rather than ZERO.
        // `LPSizeData` resolves an axis as: the longhand if it is not auto, else `gap` if it is not
        // auto, else `gap`'s size -- so resetting `all` to ZERO pinned it non-auto and made the last
        // branch unreachable. `gap: 10` then parsed, cascaded, reported `isSet`, and laid out at zero
        // for good, which is why every sheet here uses `gap` and the one rule that reached for the
        // CSS spelling silently did nothing. Measured: children at x = 5, 77, 149 with `gap: 10` on a
        // 72px-wide row of three, and 5, 87, 169 with `gap: 10px`.
        //
        // Only `all` was reset, so a withdrawn `row-gap` or `column-gap` also lingered; all four are
        // reset now, which is the same rule applied to the same number of inputs.
        bridge.gap.setAll(LengthPercentageAuto.AUTO);
        bridge.gap.setVertical(LengthPercentageAuto.AUTO);
        bridge.gap.setHorizontal(LengthPercentageAuto.AUTO);
        bridge.gap.setSize(LPSize.ZERO);
        boolean swapped = bridge.swapsGrid();
        LengthPercentageAuto rowGap = c.isSet(LayoutProperties.ROW_GAP) ? c.get(LayoutProperties.ROW_GAP) : null;
        LengthPercentageAuto columnGap = c.isSet(LayoutProperties.COLUMN_GAP) ? c.get(LayoutProperties.COLUMN_GAP) : null;
        if (swapped) {
            LengthPercentageAuto across = rowGap;
            rowGap = columnGap;
            columnGap = across;
        }
        // auto here is `normal`: no gap
        if (rowGap != null) bridge.gap.setVertical(rowGap.isAuto() ? LengthPercentageAuto.ZERO : ZoomedLengths.of(rowGap, z));
        if (columnGap != null) bridge.gap.setHorizontal(columnGap.isAuto() ? LengthPercentageAuto.ZERO : ZoomedLengths.of(columnGap, z));
        bridge.setGapNormal(rowGap == null || rowGap.isAuto(),
                columnGap == null || columnGap.isAuto());

        // Grid: written only when set -- the initial of a track list is nothing, and the bridge
        // converts what it is given.
        if (c.isSet(LayoutProperties.GRID_TEMPLATE_ROWS)) bridge.setGridTemplateRows(template(c, LayoutProperties.GRID_TEMPLATE_ROWS, z));
        if (c.isSet(LayoutProperties.GRID_TEMPLATE_COLUMNS)) bridge.setGridTemplateColumns(template(c, LayoutProperties.GRID_TEMPLATE_COLUMNS, z));
        if (c.isSet(LayoutProperties.GRID_TEMPLATE_AREAS)) bridge.setGridTemplateAreas(c.get(LayoutProperties.GRID_TEMPLATE_AREAS));
        if (c.isSet(LayoutProperties.GRID_AUTO_ROWS)) bridge.setGridAutoRows(ZoomedLengths.of(c.get(LayoutProperties.GRID_AUTO_ROWS), z));
        if (c.isSet(LayoutProperties.GRID_AUTO_COLUMNS)) bridge.setGridAutoColumns(ZoomedLengths.of(c.get(LayoutProperties.GRID_AUTO_COLUMNS), z));
        // A swapped grid's unset flow still has to be turned
        if (swapped || c.isSet(LayoutProperties.GRID_AUTO_FLOW)) bridge.setGridAutoFlow(c.get(LayoutProperties.GRID_AUTO_FLOW));
        bridge.setJustifySelfNormal(c.isSet(LayoutProperties.JUSTIFY_SELF) && c.get(LayoutProperties.JUSTIFY_SELF) == AlignItems.AUTO);
        LanesStyle lanes = lanes(c, z);
        bridge.setLanes(lanes);
        if (lanes != null) {
            // A lane item only stretches along its stacking axis when told to: CSS's `normal` doesn't
            if (lanes.columns() && !c.isSet(LayoutProperties.ALIGN_ITEMS)) bridge.setAlignItems(AlignItems.AUTO);
        }
        Grid row = gridLines(c, LayoutProperties.GRID_ROW, LayoutProperties.GRID_ROW_START, LayoutProperties.GRID_ROW_END);
        if (row != null) bridge.setGridRow(row);
        Grid column = gridLines(c, LayoutProperties.GRID_COLUMN, LayoutProperties.GRID_COLUMN_START,
                LayoutProperties.GRID_COLUMN_END);
        if (column != null) bridge.setGridColumn(column);
    }

    private static LanesStyle lanes(ComputedStyle c, float zoom) {
        if (!GridLanes.lanes(c)) return null;
        GridLanesDirection direction = c.get(GridLanes.DIRECTION);
        FitTolerance tolerance = c.get(GridLanes.FIT_TOLERANCE);
        float font = c.get(StylePropertyRegistry.FONT_SIZE);
        boolean percent = tolerance.length() != null && tolerance.length().unit() == CssLength.Unit.PERCENT;
        return new LanesStyle(GridLanes.columns(c), direction.trackReverse(), direction.fillReverse(),
                c.get(GridLanes.PACK) == LanesPack.DENSE, percent ? 0f : tolerance.pixels(font, 0f) * zoom,
                percent ? tolerance.length().fraction() : Float.NaN);
    }

    /** Size containers and layout or paint containment lay contents out on their own: {@code subgrid} there is {@code none}. */
    private static GridTemplate template(ComputedStyle c, StyleProperty<GridTemplate> property, float zoom) {
        GridTemplate template = c.get(property);
        if (template.subgrid() == null) return ZoomedLengths.of(template, zoom);
        ContainerType container = c.get(StylePropertyRegistry.CONTAINER_TYPE);
        boolean alone = container.sizes() || WebCompat.containsLayoutOrPaint(c);
        return alone ? GridTemplate.EMPTY : template;
    }

    /** {@code pair} with whichever ends their own longhands say; null where nothing is set. */
    @Nullable
    static Grid gridLines(ComputedStyle c, StyleProperty<Grid> pair, StyleProperty<String> start,
                                  StyleProperty<String> end) {
        Grid lines = c.isSet(pair) ? c.get(pair) : null;
        if (!c.isSet(start) && !c.isSet(end)) return lines;
        String first = c.get(start), last = c.get(end);
        if (first.isEmpty() && last.isEmpty()) return lines;
        if (lines == null) lines = Grid.EMPTY;
        return new Grid(new TaffyLine<>(first.isEmpty() ? lines.grid().start : GridValue.parse(first).grid().start,
                last.isEmpty() ? lines.grid().end : GridValue.parse(last).grid().start));
    }

    /** In the web layout a table's parts are blocks that taffy's table computer lays out. */
    private static void table(TaffyBridge bridge, ComputedStyle c) {
        TableDisplay role = c.get(StylePropertyRegistry.TABLE_DISPLAY);
        TableStyle table = bridge.style.webLayout ? TableLayout.web(c, role) : null;
        bridge.setTable(table);
        if (table == null) {
            // A column says how wide cells are and shows nothing of its own
            if (role == TableDisplay.COLUMN) bridge.setDisplay(TaffyDisplay.NONE);
            return;
        }
        bridge.setDisplay(TaffyDisplay.BLOCK);
        if (role != TableDisplay.CELL) return;
        String align = c.get(StylePropertyRegistry.VERTICAL_ALIGN).keyword();
        bridge.setAlignContent("middle".equals(align) ? AlignContent.CENTER : "bottom".equals(align) ? AlignContent.END : null);
    }
}
