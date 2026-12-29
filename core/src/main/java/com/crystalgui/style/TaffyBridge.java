package com.crystalgui.style;

import org.jetbrains.annotations.Nullable;
import dev.vfyjxf.taffy.style.LanesStyle;
import dev.vfyjxf.taffy.style.CalcExpression;
import dev.vfyjxf.taffy.style.TableStyle;
import com.crystalgui.style.property.layout.grid.Grid;
import com.crystalgui.style.property.layout.grid.GridAuto;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.layout.grid.GridTemplateAreas;
import com.crystalgui.style.property.layout.length.LPSize;
import com.crystalgui.style.property.layout.WritingMode;
import dev.vfyjxf.taffy.geometry.TaffyRect;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.TaffyClear;
import dev.vfyjxf.taffy.style.TaffyFloat;
import dev.vfyjxf.taffy.style.*;
import lombok.Getter;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class TaffyBridge {
    public static final TaffyStyle DEFAULT_TAFFY_STYLE = new TaffyStyle();
    static {
        DEFAULT_TAFFY_STYLE.flexDirection = FlexDirection.COLUMN;
        DEFAULT_TAFFY_STYLE.flexShrink = 0;
        DEFAULT_TAFFY_STYLE.minSize = TaffySize.all(TaffyDimension.ZERO);
        DEFAULT_TAFFY_STYLE.alignContent = AlignContent.FLEX_START;
        // Deliberately BORDER_BOX, NOT real CSS's actual initial value (content-box) — a project
        // choice, matching the common UI-framework convention (Bootstrap et al.) of defaulting to
        // the more intuitive box model where a declared width/height already includes padding+border
        // instead of growing past it. This happens to already match Taffy's own native default, but
        // is kept as an explicit assignment rather than relying on that implicitly, so the intended
        // default stays self-documented and isn't silently at the mercy of a future Taffy version
        // changing its own default.
        DEFAULT_TAFFY_STYLE.boxSizing = BoxSizing.BORDER_BOX;
    }

    public final TaffyStyle style;
    // runtime
    public final LPSizeData gap;

    @Getter
    private final ElementStyle styleList;


    public TaffyBridge(ElementStyle styleList) {
        this.styleList = styleList;
        this.style = DEFAULT_TAFFY_STYLE.copy();
        this.gap = new LPSizeData(() -> style.gap, gap -> {
            style.gap = gap;
            styleList.markTaffyStyleDirty();
        });
    }

    private enum Side {LEFT, TOP, RIGHT, BOTTOM}

    /** The writing mode the style has been turned into, or null for a box laid out as it is on the screen. */
    private @Nullable WritingMode turned;

    /**
     * Says that {@link #style} has been turned into the logical space of {@code mode}, so a size or an edge set from now
     * on, named as on the screen, lands on the side that stands for it.
     *
     * <pre>{@code
     * bridge.turned(WritingMode.VERTICAL_RL);
     * bridge.setHeight(TaffyDimension.length(50));   // writes style.size.width, the line's length
     * bridge.turned(null);                           // before writing the whole style again, physically
     * }</pre>
     */
    public void turned(@Nullable WritingMode mode) {
        turned = mode;
    }

    /** The side of the turned style that is {@code physical} on the screen. */
    private Side turnedSide(Side physical) {
        if (turned == null) return physical;
        boolean across = physical == Side.LEFT || physical == Side.RIGHT;
        // Across the lines: which edge the first line is at
        if (across) {
            boolean leftwards = turned == WritingMode.VERTICAL_RL || turned == WritingMode.SIDEWAYS_RL;
            return (physical == Side.LEFT) == leftwards ? Side.BOTTOM : Side.TOP;
        }
        return (physical == Side.TOP) == (turned == WritingMode.SIDEWAYS_LR) ? Side.RIGHT : Side.LEFT;
    }

    /** {@code rect} with the screen's {@code physical} edge set, or itself where it already is. */
    private <T> TaffyRect<T> with(TaffyRect<T> rect, Side physical, T value) {
        Side side = turnedSide(physical);
        T held = switch (side) {
            case LEFT -> rect.left;
            case RIGHT -> rect.right;
            case TOP -> rect.top;
            case BOTTOM -> rect.bottom;
        };
        if (Objects.equals(held, value)) return rect;
        return new TaffyRect<>(side == Side.LEFT ? value : rect.left, side == Side.RIGHT ? value : rect.right,
                side == Side.TOP ? value : rect.top, side == Side.BOTTOM ? value : rect.bottom);
    }

    public void setDisplay(TaffyDisplay display) {
        if (style.display != display) {
            style.display = display;
            styleList.markTaffyStyleDirty();
        }
    }

    /**
     * Feeds {@code overflow} into layout, on both axes.
     *
     * <p>Not merely cosmetic bookkeeping: a non-visible overflow makes an item's <em>automatic
     * minimum size</em> zero (CSS 2.1 / css-overflow-3), which is what lets a flex item shrink below
     * its own content. Taffy implements this — {@code FlexboxComputer} reads
     * {@code Overflow.isScrollContainer()} and treats the automatic min as 0 — so without this call
     * an element with {@code overflow: hidden} still shoves its full min-content size up the
     * ancestor chain, and every caller has to write {@code min-width: 0} by hand to compensate.</p>
     */
    public void setOverflow(dev.vfyjxf.taffy.style.Overflow x, dev.vfyjxf.taffy.style.Overflow y) {
        if (style.overflow.x != x || style.overflow.y != y) {
            style.overflow.x = x;
            style.overflow.y = y;
            styleList.markTaffyStyleDirty();
        }
    }

    /** {@code atTop}: the horizontal gutter is taken at the top of the style as laid out. */
    public void setScrollbarWidth(float width, boolean atTop) {
        if (style.scrollbarWidth != width || style.scrollbarAtTop != atTop) {
            style.scrollbarWidth = width;
            style.scrollbarAtTop = atTop;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setDirection(TaffyDirection direction) {
        if (style.direction != direction) {
            style.direction = direction;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFlexBasis(TaffyDimension flexBasis) {
        if (!style.flexBasis.equals(flexBasis)) {
            style.flexBasis = flexBasis;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFlexGrow(float flexGrow) {
        if (Float.isNaN(flexGrow) && Float.isNaN(style.flexGrow)) return;
        if (style.flexGrow != flexGrow) {
            style.flexGrow = flexGrow;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFlexShrink(float flexShrink) {
        if (Float.isNaN(flexShrink) && Float.isNaN(style.flexShrink)) return;
        if (style.flexShrink != flexShrink) {
            style.flexShrink = flexShrink;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFlexDirection(FlexDirection flexDirection) {
        if (style.flexDirection != flexDirection) {
            style.flexDirection = flexDirection;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFlexWrap(FlexWrap flexWrap) {
        if (style.flexWrap != flexWrap) {
            style.flexWrap = flexWrap;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFloat(TaffyFloat side) {
        if (style.floating != side) {
            style.floating = side;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setClear(TaffyClear clear) {
        if (style.clear != clear) {
            style.clear = clear;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setWebLayout(boolean web) {
        if (style.webLayout != web) {
            style.webLayout = web;
            styleList.markTaffyStyleDirty();
        }
    }

    /** Size containment: the content size on each axis whatever is in it, in device pixels; NaN where it is not contained. */
    public void setContainedSize(float width, float height) {
        if (Float.compare(style.containedWidth, width) == 0 && Float.compare(style.containedHeight, height) == 0) return;
        style.containedWidth = width;
        style.containedHeight = height;
        styleList.markTaffyStyleDirty();
    }

    public void setFlowRoot(boolean flowRoot) {
        if (style.flowRoot != flowRoot) {
            style.flowRoot = flowRoot;
            styleList.markTaffyStyleDirty();
        }
    }

    /** How many columns and rows this cell covers, or how many columns this column does. */
    public void setSpans(int columns, int rows) {
        if (style.columnSpan != columns || style.rowSpan != rows) {
            style.columnSpan = columns;
            style.rowSpan = rows;
            styleList.markTaffyStyleDirty();
        }
    }

    /** This box's part in a table, which the web layout lays out; null for none. */
    public void setTable(@Nullable TableStyle table) {
        if (!Objects.equals(style.table, table)) {
            style.table = table;
            style.collapsedBorder = null;
            style.itemIsTable = table != null && table.part() == TableStyle.Part.TABLE;
            styleList.markTaffyStyleDirty();
        }
    }

    /** Whether {@code justify-self} was written and came to {@code auto}. */
    public void setJustifySelfNormal(boolean normal) {
        if (style.justifySelfNormal != normal) {
            style.justifySelfNormal = normal;
            styleList.markTaffyStyleDirty();
        }
    }

    /** Set on a grid-lanes container; null for any other box. */
    public void setLanes(@Nullable LanesStyle lanes) {
        if (!Objects.equals(style.lanes, lanes)) {
            style.lanes = lanes;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setFlexLineCount(int count) {
        if (style.flexLineCount != count) {
            style.flexLineCount = count;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setPosition(TaffyPosition position) {
        if (style.position != position) {
            style.position = position;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setBoxSizing(BoxSizing boxSizing) {
        if (style.boxSizing != boxSizing) {
            style.boxSizing = boxSizing;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setAlignItems(AlignItems alignItems) {
        if (swapGrid) justifyItemsTo(alignItems);
        else alignItemsTo(alignItems);
    }

    private void justifyItemsTo(AlignItems value) {
        if (style.justifyItems != value) {
            style.justifyItems = value;
            styleList.markTaffyStyleDirty();
        }
    }

    private void alignItemsTo(AlignItems value) {
        if (style.alignItems != value) {
            style.alignItems = value;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setJustifyContent(AlignContent justifyContent) {
        if (swapGrid) alignContentTo(justifyContent);
        else justifyContentTo(justifyContent);
    }

    public void setJustifySelf(AlignItems justifySelf) {
        if (swapPlacement) alignSelfTo(justifySelf);
        else justifySelfTo(justifySelf);
    }

    public void setJustifyItems(AlignItems justifyItems) {
        if (swapGrid) alignItemsTo(justifyItems);
        else justifyItemsTo(justifyItems);
    }

    public void setAlignSelf(AlignItems alignSelf) {
        if (swapPlacement) justifySelfTo(alignSelf);
        else alignSelfTo(alignSelf);
    }

    private void justifySelfTo(AlignItems value) {
        if (style.justifySelf != value) {
            style.justifySelf = value;
            styleList.markTaffyStyleDirty();
        }
    }

    private void alignSelfTo(AlignItems value) {
        if (style.alignSelf != value) {
            style.alignSelf = value;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setAlignContent(AlignContent alignContent) {
        if (swapGrid) justifyContentTo(alignContent);
        else alignContentTo(alignContent);
    }

    private void justifyContentTo(AlignContent value) {
        if (style.justifyContent != value) {
            style.justifyContent = value;
            styleList.markTaffyStyleDirty();
        }
    }

    private void alignContentTo(AlignContent value) {
        if (style.alignContent != value) {
            style.alignContent = value;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setAspectRate(float aspectRatio) {
        if (Float.isNaN(style.aspectRatio) && Float.isNaN(aspectRatio)) return;
        if (style.aspectRatio != aspectRatio) {
            style.aspectRatio = aspectRatio;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setWidth(TaffyDimension width) {
        setSize(turned == null, width);
    }

    public void setHeight(TaffyDimension height) {
        setSize(turned != null, height);
    }

    private void setSize(boolean across, TaffyDimension value) {
        if (Objects.equals(across ? style.size.width : style.size.height, value)) return;
        style.size = across ? new TaffySize<>(value, style.size.height) : new TaffySize<>(style.size.width, value);
        styleList.markTaffyStyleDirty();
    }

    public void setMinWidth(TaffyDimension minWidth) {
        setMinSize(turned == null, minWidth);
    }

    public void setMinHeight(TaffyDimension minHeight) {
        setMinSize(turned != null, minHeight);
    }

    private void setMinSize(boolean across, TaffyDimension value) {
        if (Objects.equals(across ? style.minSize.width : style.minSize.height, value)) return;
        style.minSize = across ? new TaffySize<>(value, style.minSize.height) : new TaffySize<>(style.minSize.width, value);
        styleList.markTaffyStyleDirty();
    }

    public void setMaxWidth(TaffyDimension maxWidth) {
        setMaxSize(turned == null, maxWidth);
    }

    public void setMaxHeight(TaffyDimension maxHeight) {
        setMaxSize(turned != null, maxHeight);
    }

    private void setMaxSize(boolean across, TaffyDimension value) {
        if (Objects.equals(across ? style.maxSize.width : style.maxSize.height, value)) return;
        style.maxSize = across ? new TaffySize<>(value, style.maxSize.height) : new TaffySize<>(style.maxSize.width, value);
        styleList.markTaffyStyleDirty();
    }

    // ==================== Grid Properties ====================

    /** Whether this box's rows are written as columns, and its own placement in its container the same way. */
    private boolean swapGrid, swapPlacement;

    /**
     * For a grid whose writing mode runs across the screen's while its tracks are its container's: the grid
     * properties set from now on land on the other axis. {@code own} is for the box's tracks, {@code placement} for
     * its {@code grid-row} and {@code grid-column}.
     *
     * <pre>{@code
     * bridge.gridAxes(true, false);    // a vertical-rl subgrid in a horizontal grid
     * bridge.setGridAutoRows(auto);    // writes style.gridAutoColumns
     * }</pre>
     */
    public void gridAxes(boolean own, boolean placement) {
        if (swapGrid == own && swapPlacement == placement) return;
        // What was written for the other axes is not this way's
        TaffyStyle unset = DEFAULT_TAFFY_STYLE;
        if (swapGrid != own) {
            style.gridTemplateRowsWithRepeat = style.gridTemplateColumnsWithRepeat = unset.gridTemplateRowsWithRepeat;
            style.gridTemplateRowNames = style.gridTemplateColumnNames = unset.gridTemplateRowNames;
            style.gridTemplateRowsSubgrid = style.gridTemplateColumnsSubgrid = null;
            style.gridAutoRows = style.gridAutoColumns = unset.gridAutoRows;
            style.gridAutoFlow = unset.gridAutoFlow;
        }
        if (swapPlacement != placement) style.gridRow = style.gridColumn = unset.gridRow;
        swapGrid = own;
        swapPlacement = placement;
        styleList.markTaffyStyleDirty();
    }

    public boolean swapsGrid() {
        return swapGrid;
    }

    public void setSizeContained(boolean contained) {
        if (style.sizeContained == contained) return;
        style.sizeContained = contained;
        styleList.markTaffyStyleDirty();
    }

    public void setGridRowsReversed(boolean reversed) {
        if (style.gridRowsReversed == reversed) return;
        style.gridRowsReversed = reversed;
        styleList.markTaffyStyleDirty();
    }

    /** Whether its grid lines are written for a container that {@link #swapsGrid()}. */
    public boolean swapsPlacement() {
        return swapPlacement;
    }

    public void setGridTemplateRows(GridTemplate value) {
        if (swapGrid) templateColumns(value);
        else templateRows(value);
    }

    public void setGridTemplateColumns(GridTemplate value) {
        if (swapGrid) templateRows(value);
        else templateColumns(value);
    }

    private void templateRows(GridTemplate value) {
        if (style.gridTemplateRowsWithRepeat.equals(value.components()) && style.gridTemplateRowNames.equals(value.names())
                && Objects.equals(style.gridTemplateRowsSubgrid, value.subgrid())) return;
        style.gridTemplateRowsWithRepeat = value.components();
        style.gridTemplateRowNames = value.names();
        style.gridTemplateRowsSubgrid = value.subgrid();
        styleList.markTaffyStyleDirty();
    }

    private void templateColumns(GridTemplate value) {
        if (style.gridTemplateColumnsWithRepeat.equals(value.components())
                && style.gridTemplateColumnNames.equals(value.names())
                && Objects.equals(style.gridTemplateColumnsSubgrid, value.subgrid())) return;
        style.gridTemplateColumnsWithRepeat = value.components();
        style.gridTemplateColumnNames = value.names();
        style.gridTemplateColumnsSubgrid = value.subgrid();
        styleList.markTaffyStyleDirty();
    }

    /** Whether each minimum was never written, which a grid takes as {@code auto}. */
    public void setMinUnset(boolean width, boolean height) {
        if (style.minWidthUnset == width && style.minHeightUnset == height) return;
        style.minWidthUnset = width;
        style.minHeightUnset = height;
        styleList.markTaffyStyleDirty();
    }

    /** Whether each gap is {@code normal}, which in a subgrid is its parent's gap. */
    public void setGapNormal(boolean row, boolean column) {
        if (style.rowGapNormal == row && style.columnGapNormal == column) return;
        style.rowGapNormal = row;
        style.columnGapNormal = column;
        styleList.markTaffyStyleDirty();
    }

    public void setGridTemplateAreas(GridTemplateAreas value) {
        if (!Objects.equals(style.gridTemplateAreas, value.areas()) || style.gridTemplateAreaRows != value.rows()
            || style.gridTemplateAreaColumns != value.columns()) {
            style.gridTemplateAreas = value.areas();
            style.gridTemplateAreaRows = value.rows();
            style.gridTemplateAreaColumns = value.columns();
            styleList.markTaffyStyleDirty();
        }
    }

    public void setGridAutoRows(GridAuto value) {
        if (swapGrid) autoColumns(value);
        else autoRows(value);
    }

    public void setGridAutoColumns(GridAuto value) {
        if (swapGrid) autoRows(value);
        else autoColumns(value);
    }

    private void autoRows(GridAuto value) {
        if (!Objects.equals(style.gridAutoRows, value.values())) {
            style.gridAutoRows = value.values();
            styleList.markTaffyStyleDirty();
        }
    }

    private void autoColumns(GridAuto value) {
        if (!Objects.equals(style.gridAutoColumns, value.values())) {
            style.gridAutoColumns = value.values();
            styleList.markTaffyStyleDirty();
        }
    }

    public void setGridAutoFlow(GridAutoFlow value) {
        if (swapGrid) {
            value = switch (value) {
                case ROW -> GridAutoFlow.COLUMN;
                case COLUMN -> GridAutoFlow.ROW;
                case ROW_DENSE -> GridAutoFlow.COLUMN_DENSE;
                case COLUMN_DENSE -> GridAutoFlow.ROW_DENSE;
            };
        }
        if (style.gridAutoFlow != value) {
            style.gridAutoFlow = value;
            styleList.markTaffyStyleDirty();
        }
    }

    public void setGridRow(Grid value) {
        if (swapPlacement) columnLines(value);
        else rowLines(value);
    }

    public void setGridColumn(Grid value) {
        if (swapPlacement) rowLines(value);
        else columnLines(value);
    }

    private void rowLines(Grid value) {
        if (!Objects.equals(style.gridRow, value.grid())) {
            style.gridRow = value.grid();
            styleList.markTaffyStyleDirty();
        }
    }

    private void columnLines(Grid value) {
        if (!Objects.equals(style.gridColumn, value.grid())) {
            style.gridColumn = value.grid();
            styleList.markTaffyStyleDirty();
        }
    }

    /** Puts the item on {@code lines} of one axis; whether that moved it. */
    public boolean pinGridLines(boolean column, Grid lines) {
        if (Objects.equals(column != swapPlacement ? style.gridColumn : style.gridRow, lines.grid())) return false;
        if (column) setGridColumn(lines);
        else setGridRow(lines);
        return true;
    }

    /** The insets of a box whose place was worked out without a layout, which this doesn't ask for. */
    public void moved(TaffyRect<LengthPercentageAuto> inset) {
        style.inset = inset;
    }

    public void setLeft(LengthPercentageAuto left) {
        TaffyRect<LengthPercentageAuto> next = with(style.inset, Side.LEFT, left);
        if (next == style.inset) return;
        style.inset = next;
        styleList.markTaffyStyleDirty();
    }

    public void setTop(LengthPercentageAuto top) {
        TaffyRect<LengthPercentageAuto> next = with(style.inset, Side.TOP, top);
        if (next == style.inset) return;
        style.inset = next;
        styleList.markTaffyStyleDirty();
    }

    public void setRight(LengthPercentageAuto right) {
        TaffyRect<LengthPercentageAuto> next = with(style.inset, Side.RIGHT, right);
        if (next == style.inset) return;
        style.inset = next;
        styleList.markTaffyStyleDirty();
    }

    public void setBottom(LengthPercentageAuto bottom) {
        TaffyRect<LengthPercentageAuto> next = with(style.inset, Side.BOTTOM, bottom);
        if (next == style.inset) return;
        style.inset = next;
        styleList.markTaffyStyleDirty();
    }

    // ==================== Box-model edges (margin/padding/border) ====================
    // Each of these four properties per group (-left/-top/-right/-bottom) is the ONLY real,
    // independently-cascading StyleProperty for that edge — margin/padding/border-width themselves,
    // and their -all/-horizontal/-vertical aliases, are pure parse-time shorthand syntax
    // (see Shorthands) that expands into these same four longhands before the cascade ever
    // runs. So there is no "which of 8 candidates wins" precedence to resolve here at all — just a
    // direct field patch per edge, exactly like setLeft/setTop/setRight/setBottom above.

    public void setMarginLeft(LengthPercentageAuto left) {
        TaffyRect<LengthPercentageAuto> next = with(style.margin, Side.LEFT, left);
        if (next == style.margin) return;
        style.margin = next;
        styleList.markTaffyStyleDirty();
    }

    public void setMarginTop(LengthPercentageAuto top) {
        TaffyRect<LengthPercentageAuto> next = with(style.margin, Side.TOP, top);
        if (next == style.margin) return;
        style.margin = next;
        styleList.markTaffyStyleDirty();
    }

    public void setMarginRight(LengthPercentageAuto right) {
        TaffyRect<LengthPercentageAuto> next = with(style.margin, Side.RIGHT, right);
        if (next == style.margin) return;
        style.margin = next;
        styleList.markTaffyStyleDirty();
    }

    public void setMarginBottom(LengthPercentageAuto bottom) {
        TaffyRect<LengthPercentageAuto> next = with(style.margin, Side.BOTTOM, bottom);
        if (next == style.margin) return;
        style.margin = next;
        styleList.markTaffyStyleDirty();
    }

    public void setPaddingLeft(LengthPercentageAuto left) {
        TaffyRect<LengthPercentage> next = with(style.padding, Side.LEFT, toLP(left));
        if (next == style.padding) return;
        style.padding = next;
        styleList.markTaffyStyleDirty();
    }

    public void setPaddingTop(LengthPercentageAuto top) {
        TaffyRect<LengthPercentage> next = with(style.padding, Side.TOP, toLP(top));
        if (next == style.padding) return;
        style.padding = next;
        styleList.markTaffyStyleDirty();
    }

    public void setPaddingRight(LengthPercentageAuto right) {
        TaffyRect<LengthPercentage> next = with(style.padding, Side.RIGHT, toLP(right));
        if (next == style.padding) return;
        style.padding = next;
        styleList.markTaffyStyleDirty();
    }

    public void setPaddingBottom(LengthPercentageAuto bottom) {
        TaffyRect<LengthPercentage> next = with(style.padding, Side.BOTTOM, toLP(bottom));
        if (next == style.padding) return;
        style.padding = next;
        styleList.markTaffyStyleDirty();
    }

    public void setBorderLeft(LengthPercentageAuto left) {
        TaffyRect<LengthPercentage> next = with(style.border, Side.LEFT, toLP(left));
        if (next == style.border) return;
        style.border = next;
        styleList.markTaffyStyleDirty();
    }

    public void setBorderTop(LengthPercentageAuto top) {
        TaffyRect<LengthPercentage> next = with(style.border, Side.TOP, toLP(top));
        if (next == style.border) return;
        style.border = next;
        styleList.markTaffyStyleDirty();
    }

    public void setBorderRight(LengthPercentageAuto right) {
        TaffyRect<LengthPercentage> next = with(style.border, Side.RIGHT, toLP(right));
        if (next == style.border) return;
        style.border = next;
        styleList.markTaffyStyleDirty();
    }

    public void setBorderBottom(LengthPercentageAuto bottom) {
        TaffyRect<LengthPercentage> next = with(style.border, Side.BOTTOM, toLP(bottom));
        if (next == style.border) return;
        style.border = next;
        styleList.markTaffyStyleDirty();
    }

    /** {@code padding}/{@code border} are natively {@code TaffyRect<LengthPercentage>} (no AUTO
     * variant) — the style properties feeding them are {@code LengthPercentageAuto} (shared type with
     * margin/inset), so this converts at the write boundary. AUTO itself has no LengthPercentage
     * equivalent; falls back to zero. */
    /** A padding's, border's or gap's math: CSS holds what comes out below zero at zero. */
    private record AtLeastZero(CalcExpression of) implements CalcExpression {
        @Override
        public float resolve(float basis) {
            return Math.max(0f, of.resolve(basis));
        }
    }

    private static LengthPercentage toLP(LengthPercentageAuto lpa) {
        if (lpa.isPercent()) return LengthPercentage.percent(lpa.getValue());
        if (lpa.isLength()) return LengthPercentage.length(lpa.getValue());
        if (lpa.isCalc()) return LengthPercentage.calc(new AtLeastZero(lpa.getCalcExpression()));
        return LengthPercentage.ZERO;
    }

    public static class LPSizeData {
        private LengthPercentageAuto vertical = LengthPercentageAuto.AUTO;
        private LengthPercentageAuto horizontal = LengthPercentageAuto.AUTO;
        private LengthPercentageAuto all = LengthPercentageAuto.AUTO;
        private LPSize size = LPSize.ZERO;

        private final Supplier<TaffySize<LengthPercentage>> getter;
        private final Consumer<TaffySize<LengthPercentage>> setter;

        public LPSizeData(Supplier<TaffySize<LengthPercentage>> getter, Consumer<TaffySize<LengthPercentage>> setter) {
            this.setter = setter;
            this.getter = getter;
        }

        public void setVertical(LengthPercentageAuto bottom) {
            if (!Objects.equals(this.vertical, bottom)) {
                this.vertical = bottom;
                onChanged();
            }
        }

        public void setHorizontal(LengthPercentageAuto bottom) {
            if (!Objects.equals(this.horizontal, bottom)) {
                this.horizontal = bottom;
                onChanged();
            }
        }

        public void setAll(LengthPercentageAuto bottom) {
            if (!Objects.equals(this.all, bottom)) {
                this.all = bottom;
                onChanged();
            }
        }

        public void setSize(LPSize size) {
            if (!Objects.equals(this.size, size)) {
                this.size = size;
                onChanged();
            }
        }

        public void onChanged() {
            var current = getter.get();
            var width = (this.horizontal.isAuto() ?
                    (this.all.isAuto() ? this.size.size().width :
                            toLP(this.all)) :
                    toLP(this.horizontal));
            var height = (this.vertical.isAuto() ?
                    (this.all.isAuto() ? this.size.size().height :
                            toLP(this.all)) :
                    toLP(this.vertical));
            if (!Objects.equals(width, current.width) ||
                    !Objects.equals(height, current.height)) {
                setter.accept(TaffySize.of(width, height));
            }
        }

        public static LengthPercentage toLP(LengthPercentageAuto lpa) {
            if (lpa.isPercent()) return LengthPercentage.percent(lpa.getValue());
            if (lpa.isLength()) return LengthPercentage.length(lpa.getValue());
            if (lpa.isCalc()) return LengthPercentage.calc(new AtLeastZero(lpa.getCalcExpression()));
            return LengthPercentage.ZERO;
        }
    }
}
