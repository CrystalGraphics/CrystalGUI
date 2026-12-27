package com.crystalgui.style.property.layout;

import java.util.function.Predicate;
import com.crystalgui.style.property.layout.grid.GridValue;
import java.util.Locale;
import com.crystalgui.style.property.LineWidthKeywords;
import com.crystalgui.style.property.CssNumbers;
import com.crystalgui.style.property.CssRefusals;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.TaffyBridge;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.grid.GridTemplateValue;
import dev.vfyjxf.taffy.style.LengthPercentage;
import com.crystalgui.style.property.IValueInterpolator;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.general.floats.AutoFloatProperty;
import com.crystalgui.style.property.layout.dimension.DimensionProperty;
import com.crystalgui.style.property.layout.grid.*;
import com.crystalgui.style.property.layout.length.*;
import dev.vfyjxf.taffy.style.*;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

public class LayoutProperties {
    // Every `addListener` registration that stood here is gone with the property-listener API -- see
    // `StyleProperty`. They were the old cascade's bridge into Taffy and into `UIElement`'s caches
    // (`invalidateFocusableChain`, `onPositionModeChanged`, `invalidatePoseCachesRecursively`,
    // `onResizeModeChanged`, `taffyBridge.set*`). The new engine needs none of them: `BoxStyle` reads
    // `ComputedStyle` on every sync, and the two cases that still need telling -- a `font-size` that
    // moves an `em`, and `resize` growing handles -- go through `UIElement.computedChanged`.

    public static final List<AlignItems> DEFAULT_ALIGN_ITEMS = Arrays.asList(
            AlignItems.LAST_BASELINE,
            AlignItems.SELF_START,
            AlignItems.SELF_END,
            AlignItems.SAFE_START,
            AlignItems.SAFE_END,
            AlignItems.SAFE_FLEX_START,
            AlignItems.SAFE_FLEX_END,
            AlignItems.SAFE_CENTER,
            AlignItems.SAFE_SELF_START,
            AlignItems.SAFE_SELF_END,
            AlignItems.AUTO,
            AlignItems.START,
            AlignItems.END,
            AlignItems.FLEX_START,
            AlignItems.FLEX_END,
            AlignItems.CENTER,
            AlignItems.STRETCH
    );

    /** @see #DISPLAY */
    public static final IValueInterpolator<TaffyDisplay> DISPLAY_ALLOW_DISCRETE =
            (from, to, progress) -> {
                if (progress >= 1f) return to;
                // Whichever end is not `none`: the element stays laid out for the whole transition, so
                // there is something on screen to animate. Two that show swap halfway.
                if (from == TaffyDisplay.NONE) return to;
                return to == TaffyDisplay.NONE || progress < 0.5f ? from : to;
            };

    /**
     * {@code display}, and it is <b>transitionable</b> — CSS's {@code transition-behavior: allow-discrete}.
     *
     * <p>{@code display} cannot be interpolated, so on its own it snaps — and a box that snaps to
     * {@code none} takes every other transition on that element with it. A fade-out is the case: the
     * opacity transition starts, {@code display: none} lands on the same frame, and nothing is ever seen
     * fading. The web's answer is to make {@code display} part of the transition, and
     * {@link #DISPLAY_ALLOW_DISCRETE} is that rule — the visible end wins until the very end, so showing
     * flips immediately and hiding flips last.</p>
     *
     * <p>Inert unless a sheet names {@code display} or {@code all}, so nothing that does not ask changes.</p>
     */
    public static final StyleProperty<TaffyDisplay> DISPLAY = StylePropertyRegistry
            .create("display", TaffyDisplay.class, TaffyDisplay.FLEX)
            .setAllowTransition(true).setDiscrete(true)
            .setInterpolator(DISPLAY_ALLOW_DISCRETE)
            // What makes a flow-root one is FLOW_DISPLAY's
            .parsing(parser -> raw -> parser.parse(raw.trim().matches("(?i)flow|flow-root") ? "block" : raw)).webInitial(TaffyDisplay.BLOCK);
    /** {@code display: flow-root}: a block that keeps its floats and margins to itself. Written by {@code display}. */
    public static final StyleProperty<FlowDisplay> FLOW_DISPLAY = StylePropertyRegistry
            .create("flow-display", FlowDisplay.class, FlowDisplay.NONE).setAuthoredThrough("display");
    /** Block layout places it; text beside it in the same container goes round it. */
    public static final StyleProperty<TaffyFloat> FLOAT = StylePropertyRegistry.create("float", TaffyFloat.class, TaffyFloat.NONE)
            // Chromium reads these and floats nothing
            .parsing(parser -> raw -> parser.parse(raw.trim().matches("(?i)top|bottom|start|end") ? "none" : raw));
    /** Starts a block below the floats on these sides. */
    public static final StyleProperty<TaffyClear> CLEAR = StylePropertyRegistry.create("clear", TaffyClear.class, TaffyClear.NONE);
    public static final StyleProperty<TaffyDirection> DIRECTION = StylePropertyRegistry.create("direction", TaffyDirection.class, TaffyDirection.INHERIT).setInheritable(true)
            .webKeywordInitial(TaffyDirection.LTR);
    public static final StyleProperty<WritingMode> WRITING_MODE =
            StylePropertyRegistry.create("writing-mode", WritingMode.class, WritingMode.HORIZONTAL_TB).setInheritable(true);
    public static final StyleProperty<TextOrientation> TEXT_ORIENTATION =
            StylePropertyRegistry.create("text-orientation", TextOrientation.class, TextOrientation.MIXED).setInheritable(true);
    public static final StyleProperty<PixelSnap> PIXEL_SNAP =
            StylePropertyRegistry.create("pixel-snap", PixelSnap.class, PixelSnap.AUTO).setInheritable(true);
    public static final StyleProperty<TaffyDimension> FLEX_BASIS = create("flex-basis", TaffyDimension.auto())
            .refusing(CssRefusals.NEGATIVE)
            .parsing(parser -> raw -> raw.trim().equalsIgnoreCase("content") ? contentBasis(raw) : parser.parse(raw));
    public static final StyleProperty<Float> FLEX_GROW = StylePropertyRegistry.create("flex-grow", 0f)
            .refusing(CssRefusals.NEGATIVE).parsing(CssNumbers::plain);
    public static final StyleProperty<Float> FLEX_SHRINK = StylePropertyRegistry.create("flex-shrink", 0f)
            .refusing(CssRefusals.NEGATIVE).parsing(CssNumbers::plain).webInitial(1f);
    public static final StyleProperty<FlexDirection> FLEX_DIRECTION = StylePropertyRegistry.create("flex-direction", FlexDirection.class, FlexDirection.COLUMN).webInitial(FlexDirection.ROW);
    public static final StyleProperty<FlexWrap> FLEX_WRAP = nowrap(StylePropertyRegistry.create("flex-wrap", FlexWrap.class, FlexWrap.NO_WRAP));
    /** The fewest lines a {@code flex-wrap: balance} container makes. */
    public static final StyleProperty<Integer> FLEX_LINE_COUNT = StylePropertyRegistry.create("flex-line-count", 1)
            .parsing(parser -> raw -> raw.trim().matches("\\+?0*[1-9]\\d{0,8}") ? parser.parse(raw.trim()) : StyleValue.of(raw, null));
    public static final StyleProperty<TaffyPosition> POSITION = StylePropertyRegistry.create("position", TaffyPosition.class, TaffyPosition.RELATIVE);
    // BORDER_BOX is a deliberate project default, NOT real CSS's actual initial value
    // (content-box) — see TaffyBridge.DEFAULT_TAFFY_STYLE's own explicit assignment, which this
    // property's default value stays consistent with.
    public static final StyleProperty<BoxSizing> BOX_SIZING = StylePropertyRegistry.create("box-sizing", BoxSizing.class, BoxSizing.BORDER_BOX).webInitial(BoxSizing.CONTENT_BOX);

    public static final StyleProperty<LengthPercentageAuto> LEFT = inset("left");
    public static final StyleProperty<LengthPercentageAuto> TOP = inset("top");
    public static final StyleProperty<LengthPercentageAuto> RIGHT = inset("right");
    public static final StyleProperty<LengthPercentageAuto> BOTTOM = inset("bottom");

    // margin/padding/border-width are four longhands each; `margin`, `margin-inline` and the rest are
    // shorthands over them (Shorthands), expanded before the cascade runs.
    public static final StyleProperty<LengthPercentageAuto> MARGIN_LEFT = create("margin-left", LengthPercentageAuto.ZERO);
    public static final StyleProperty<LengthPercentageAuto> MARGIN_TOP = create("margin-top", LengthPercentageAuto.ZERO);
    public static final StyleProperty<LengthPercentageAuto> MARGIN_RIGHT = create("margin-right", LengthPercentageAuto.ZERO);
    public static final StyleProperty<LengthPercentageAuto> MARGIN_BOTTOM = create("margin-bottom", LengthPercentageAuto.ZERO);

    public static final StyleProperty<LengthPercentageAuto> PADDING_LEFT = padding("padding-left");
    public static final StyleProperty<LengthPercentageAuto> PADDING_TOP = padding("padding-top");
    public static final StyleProperty<LengthPercentageAuto> PADDING_RIGHT = padding("padding-right");
    public static final StyleProperty<LengthPercentageAuto> PADDING_BOTTOM = padding("padding-bottom");

    public static final StyleProperty<LengthPercentageAuto> BORDER_LEFT = create("border-left-width", LengthPercentageAuto.ZERO)
            .webKeywordInitial(LengthPercentageAuto.length(3f))
            .refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO).or(CssRefusals.PERCENT))
            .parsing(LineWidthKeywords::reading);
    public static final StyleProperty<LengthPercentageAuto> BORDER_TOP = create("border-top-width", LengthPercentageAuto.ZERO)
            .webKeywordInitial(LengthPercentageAuto.length(3f))
            .refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO).or(CssRefusals.PERCENT))
            .parsing(LineWidthKeywords::reading);
    public static final StyleProperty<LengthPercentageAuto> BORDER_RIGHT = create("border-right-width", LengthPercentageAuto.ZERO)
            .webKeywordInitial(LengthPercentageAuto.length(3f))
            .refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO).or(CssRefusals.PERCENT))
            .parsing(LineWidthKeywords::reading);
    public static final StyleProperty<LengthPercentageAuto> BORDER_BOTTOM = create("border-bottom-width", LengthPercentageAuto.ZERO)
            .webKeywordInitial(LengthPercentageAuto.length(3f))
            .refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO).or(CssRefusals.PERCENT))
            .parsing(LineWidthKeywords::reading);

    public static final StyleProperty<LengthPercentageAuto> ROW_GAP = gap(create("row-gap", LengthPercentageAuto.AUTO));
    public static final StyleProperty<LengthPercentageAuto> COLUMN_GAP = gap(create("column-gap", LengthPercentageAuto.AUTO));


    /**
     * A Taffy {@code LengthPercentage} as the CSS its parser reads — {@code 4px} or {@code 50%}.
     *
     * <p>Percentages are stored 0..1 here and written 0..100, which is the one place the two dialects
     * differ and the one place a writer can silently lose a factor of a hundred.</p>
     */
    private static String writeLengthPercentage(LengthPercentage value) {
        if (value.isPercent()) return trimFloat(value.getValue() * 100f) + "%";
        return trimFloat(value.getValue()) + "px";
    }

    /** {@code 4} rather than {@code 4.0}, so a written value reads like one somebody typed. */
    private static String trimFloat(float value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    /** {@code calc-size(content, …)}, which only {@code flex-basis} takes. */
    private static final Predicate<String> CONTENT_BASIS = raw -> raw.toLowerCase(Locale.ROOT).contains("calc-size(content");

    public static final StyleProperty<TaffyDimension> WIDTH = create("width", TaffyDimension.auto())
            .refusing(CssRefusals.NEGATIVE.or(CONTENT_BASIS));

    public static final StyleProperty<TaffyDimension> HEIGHT = create("height", TaffyDimension.auto())
            .refusing(CssRefusals.NEGATIVE.or(CONTENT_BASIS));

    public static final StyleProperty<TaffyDimension> MIN_WIDTH = create("min-width", TaffyDimension.ZERO)
            .refusing(CssRefusals.NEGATIVE.or(CONTENT_BASIS)).webInitial(TaffyDimension.AUTO);
    public static final StyleProperty<TaffyDimension> MIN_HEIGHT = create("min-height", TaffyDimension.ZERO)
            .refusing(CssRefusals.NEGATIVE.or(CONTENT_BASIS)).webInitial(TaffyDimension.AUTO);

    public static final StyleProperty<TaffyDimension> MAX_WIDTH = maximum(create("max-width", TaffyDimension.auto())).refusing(CONTENT_BASIS);
    public static final StyleProperty<TaffyDimension> MAX_HEIGHT = maximum(create("max-height", TaffyDimension.auto())).refusing(CONTENT_BASIS);

    /** Width over height, NaN for {@code auto}; negative where {@code auto} was written beside the ratio. */
    public static final StyleProperty<Float> ASPECT_RATIO = StylePropertyRegistry.create(new AutoFloatProperty("aspect-ratio", Float.NaN))
            .parsing(CssNumbers::ratio)
            .setWriter(value -> Float.isNaN(value) ? "auto" : value < 0f ? "auto " + -value : String.valueOf(value))
            .setInterpolator(CssNumbers::blendRatio).setNegativeCoded(true);
    public static final StyleProperty<AlignItems> ALIGN_ITEMS = positions(normal(StylePropertyRegistry.create("align-items", AlignItems.class, AlignItems.STRETCH, DEFAULT_ALIGN_ITEMS)));
    public static final StyleProperty<AlignItems> ALIGN_SELF = positions(StylePropertyRegistry.create("align-self", AlignItems.class, AlignItems.AUTO, DEFAULT_ALIGN_ITEMS)
            // `normal` stretches, whatever `align-items` says: `auto` would take the parent's
            .parsing(parser -> raw -> parser.parse(raw.trim().equalsIgnoreCase("normal") ? "stretch" : raw))
            .setWriter(LayoutProperties::css));
    public static final StyleProperty<AlignContent> ALIGN_CONTENT = positions(normal(StylePropertyRegistry.create("align-content", AlignContent.class, AlignContent.AUTO)));
    public static final StyleProperty<AlignItems> JUSTIFY_ITEMS = positions(normal(StylePropertyRegistry.create("justify-items", AlignItems.class, AlignItems.AUTO, DEFAULT_ALIGN_ITEMS)));
    public static final StyleProperty<AlignItems> JUSTIFY_SELF = positions(StylePropertyRegistry.create("justify-self", AlignItems.class, AlignItems.AUTO, DEFAULT_ALIGN_ITEMS)
            .parsing(parser -> raw -> parser.parse(raw.trim().equalsIgnoreCase("normal") ? "auto" : raw))
            .setWriter(LayoutProperties::css));
    public static final StyleProperty<AlignContent> JUSTIFY_CONTENT = positions(normal(StylePropertyRegistry.create("justify-content", AlignContent.class, AlignContent.AUTO)));

    public static final StyleProperty<GridTemplate> GRID_TEMPLATE_ROWS =
            tracks(create("grid-template-rows", GridTemplate.EMPTY).setWriter(GridTemplateValue::write));
    public static final StyleProperty<GridTemplate> GRID_TEMPLATE_COLUMNS =
            tracks(create("grid-template-columns", GridTemplate.EMPTY).setWriter(GridTemplateValue::write));
    public static final StyleProperty<GridTemplateAreas> GRID_TEMPLATE_AREAS =
            create("grid-template-areas", GridTemplateAreas.EMPTY)
                    .setWriter(GridTemplateAreasValue::write);
    public static final StyleProperty<GridAuto> GRID_AUTO_ROWS =
            create("grid-auto-rows", GridAuto.EMPTY).setWriter(GridAutoValue::write).refusing(CssRefusals.NEGATIVE)
            // A flexible size is never the smallest
            .refusing(raw -> raw.matches("(?s).*minmax\\(\\s*[\\d.]+fr.*"));
    public static final StyleProperty<GridAuto> GRID_AUTO_COLUMNS =
            create("grid-auto-columns", GridAuto.EMPTY).setWriter(GridAutoValue::write).refusing(CssRefusals.NEGATIVE)
            // A flexible size is never the smallest
            .refusing(raw -> raw.matches("(?s).*minmax\\(\\s*[\\d.]+fr.*"));
    public static final StyleProperty<GridAutoFlow> GRID_AUTO_FLOW = dense(StylePropertyRegistry.create("grid-auto-flow", GridAutoFlow.class, GridAutoFlow.ROW));
    public static final StyleProperty<Grid> GRID_ROW = create("grid-row", Grid.EMPTY)
            .setWriter(LayoutProperties::writeGrid);
    public static final StyleProperty<Grid> GRID_COLUMN = create("grid-column", Grid.EMPTY)
            .setWriter(LayoutProperties::writeGrid);
    /** One end of {@link #GRID_ROW} or {@link #GRID_COLUMN}, as CSS writes a grid line; empty takes the pair's. */
    public static final StyleProperty<String> GRID_ROW_START = gridLine("grid-row-start");
    public static final StyleProperty<String> GRID_ROW_END = gridLine("grid-row-end");
    public static final StyleProperty<String> GRID_COLUMN_START = gridLine("grid-column-start");
    public static final StyleProperty<String> GRID_COLUMN_END = gridLine("grid-column-end");

    private static StyleProperty<String> gridLine(String name) {
        return StylePropertyRegistry.create(name, String.class, "", raw -> StyleValue.of(raw,
                        raw.indexOf('/') >= 0 || GridValue.parse(raw) == null ? null : raw.trim()))
                // As CSS writes it: `span 1 name` is `span name`
                .setWriter(line -> line.isEmpty() ? line : GridValue.write(GridValue.parse(line).grid().start));
    }

    /**
     * {@code start / end} — the shorthand its parser reads.
     *
     * <p>Always both halves, even when the end is {@code auto}. A single value parses as "start, end
     * auto", which is the same VALUE, but writing the pair keeps a written declaration readable as the
     * two-sided thing a grid placement is.</p>
     */
    private static String writeGrid(Grid grid) {
        return GridValue.write(grid.grid().start) + " / " + GridValue.write(grid.grid().end);
    }

    /** One side of a placement: {@code auto}, a line number, {@code span n}, or a named line. */
    static {
        init();
    }

    public static void init() {
        createSetter(LayoutProperties.DISPLAY, TaffyBridge::setDisplay);
        createSetter(LayoutProperties.DIRECTION, TaffyBridge::setDirection);
        createSetter(LayoutProperties.FLEX_BASIS, TaffyBridge::setFlexBasis);
        createSetter(LayoutProperties.FLEX_GROW, TaffyBridge::setFlexGrow);
        createSetter(LayoutProperties.FLEX_SHRINK, TaffyBridge::setFlexShrink);
        createSetter(LayoutProperties.FLEX_DIRECTION, TaffyBridge::setFlexDirection);
        createSetter(LayoutProperties.FLEX_WRAP, TaffyBridge::setFlexWrap);
        createSetter(LayoutProperties.FLEX_LINE_COUNT, TaffyBridge::setFlexLineCount);
        createSetter(LayoutProperties.POSITION, TaffyBridge::setPosition);
        // Whether an element is out of flow decides whether it may have LEADING resize handles, and
        createSetter(LayoutProperties.BOX_SIZING, TaffyBridge::setBoxSizing);
        createSetter(LayoutProperties.ALIGN_ITEMS, TaffyBridge::setAlignItems);
        createSetter(LayoutProperties.JUSTIFY_CONTENT, TaffyBridge::setJustifyContent);
        createSetter(LayoutProperties.JUSTIFY_ITEMS, TaffyBridge::setJustifyItems);
        createSetter(LayoutProperties.JUSTIFY_SELF, TaffyBridge::setJustifySelf);
        createSetter(LayoutProperties.ALIGN_SELF, TaffyBridge::setAlignSelf);
        createSetter(LayoutProperties.ALIGN_CONTENT, TaffyBridge::setAlignContent);
        createSetter(LayoutProperties.ASPECT_RATIO, TaffyBridge::setAspectRate);

        createSetter(LayoutProperties.LEFT, TaffyBridge::setLeft);
        createSetter(LayoutProperties.TOP, TaffyBridge::setTop);
        createSetter(LayoutProperties.RIGHT, TaffyBridge::setRight);
        createSetter(LayoutProperties.BOTTOM, TaffyBridge::setBottom);

        createSetter(LayoutProperties.WIDTH, TaffyBridge::setWidth);
        createSetter(LayoutProperties.HEIGHT, TaffyBridge::setHeight);
        createSetter(LayoutProperties.MIN_WIDTH, TaffyBridge::setMinWidth);
        createSetter(LayoutProperties.MAX_WIDTH, TaffyBridge::setMaxWidth);
        createSetter(LayoutProperties.MIN_HEIGHT, TaffyBridge::setMinHeight);
        createSetter(LayoutProperties.MAX_HEIGHT, TaffyBridge::setMaxHeight);

        createSetter(LayoutProperties.MARGIN_LEFT, TaffyBridge::setMarginLeft);
        createSetter(LayoutProperties.MARGIN_TOP, TaffyBridge::setMarginTop);
        createSetter(LayoutProperties.MARGIN_RIGHT, TaffyBridge::setMarginRight);
        createSetter(LayoutProperties.MARGIN_BOTTOM, TaffyBridge::setMarginBottom);

        createSetter(LayoutProperties.PADDING_LEFT, TaffyBridge::setPaddingLeft);
        createSetter(LayoutProperties.PADDING_TOP, TaffyBridge::setPaddingTop);
        createSetter(LayoutProperties.PADDING_RIGHT, TaffyBridge::setPaddingRight);
        createSetter(LayoutProperties.PADDING_BOTTOM, TaffyBridge::setPaddingBottom);

        createSetter(LayoutProperties.BORDER_LEFT, TaffyBridge::setBorderLeft);
        createSetter(LayoutProperties.BORDER_TOP, TaffyBridge::setBorderTop);
        createSetter(LayoutProperties.BORDER_RIGHT, TaffyBridge::setBorderRight);
        createSetter(LayoutProperties.BORDER_BOTTOM, TaffyBridge::setBorderBottom);

        createSetter(LayoutProperties.ROW_GAP, (style, value) -> style.gap.setVertical(value));
        createSetter(LayoutProperties.COLUMN_GAP, (style, value) -> style.gap.setHorizontal(value));

        // Grid properties (Taffy-specific, no Yoga equivalents)
        createSetter(LayoutProperties.GRID_TEMPLATE_ROWS, TaffyBridge::setGridTemplateRows);
        createSetter(LayoutProperties.GRID_TEMPLATE_COLUMNS, TaffyBridge::setGridTemplateColumns);
        createSetter(LayoutProperties.GRID_TEMPLATE_AREAS, TaffyBridge::setGridTemplateAreas);
        createSetter(LayoutProperties.GRID_AUTO_ROWS, TaffyBridge::setGridAutoRows);
        createSetter(LayoutProperties.GRID_AUTO_COLUMNS, TaffyBridge::setGridAutoColumns);
        createSetter(LayoutProperties.GRID_AUTO_FLOW, TaffyBridge::setGridAutoFlow);
        createSetter(LayoutProperties.GRID_ROW, TaffyBridge::setGridRow);
        createSetter(LayoutProperties.GRID_COLUMN, TaffyBridge::setGridColumn);
    }

    /** CSS says {@code normal} where these have no {@code auto}: as if unset. */
    private static <T extends Enum<T>> StyleProperty<T> normal(StyleProperty<T> property) {
        property.parsing(parser -> raw -> switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "normal" -> StyleValue.of(raw, property.initialValue);
            case "auto" -> StyleValue.of(raw, null);
            default -> parser.parse(raw);
        });
        property.setWriter(value -> value.name().equals("AUTO") ? "normal" : css(value));
        return property;
    }

    /**
     * CSS's other words for a position, as the ones the layout has: there is one writing mode, so {@code flow-start} is the
     * start, as an item's {@code left} is. {@code safe} goes with the position it's written before, and {@code unsafe} is
     * what a position does anyway. Items line up by {@code baseline}; content, which has none to line up, takes CSS's
     * fallback, so its {@code last baseline} is the end.
     */
    private static <T> StyleProperty<T> positions(StyleProperty<T> property) {
        boolean items = property.initialValue instanceof AlignItems;
        boolean across = property.name.startsWith("justify");
        property.parsing(parser -> raw -> {
            String text = raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            // `justify-items` alone takes `legacy`, which an unset child inherits (ComputedStyle)
            if (property.name.equals("justify-items")) {
                if (text.equals("legacy")) return parser.parse("normal");
                if (text.matches("legacy (left|right|center)|(left|right|center) legacy")) {
                    return parser.parse("legacy-" + text.replaceFirst(" ?legacy ?", ""));
                }
            }
            boolean guarded = text.startsWith("safe ") || text.startsWith("unsafe ");
            boolean safe = text.startsWith("safe ");
            if (guarded) text = text.substring(text.indexOf(' ') + 1);
            // As CSS: `safe` goes with a position; left and right run across; a box's own side is an item's word,
            // and content distributed along the line has no baseline to take
            boolean refused = guarded && (text.equals("auto") || text.equals("stretch")
                    || text.endsWith("baseline") || text.startsWith("space-"))
                    || !across && (text.equals("left") || text.equals("right"))
                    || !items && text.startsWith("self-")
                    || text.equals("anchor-center") && !property.name.endsWith("-self")
                    || !items && across && text.endsWith("baseline")
                    // the values' own names aren't CSS's
                    || text.startsWith("safe-") || text.startsWith("legacy-") || text.equals("last-baseline");
            if (refused) return StyleValue.of(raw, null);
            String position = switch (text) {
                // content keeps the side, which the layout reads against its axis and direction
                case "left" -> items ? "start" : "left";
                case "right" -> items ? "end" : "right";
                case "last baseline" -> items ? "last-baseline" : "end";
                case "baseline", "first baseline" -> items ? "baseline" : "start";
                case "flow-start" -> "flex-start";
                case "flow-end" -> "flex-end";
                default -> text;
            };
            return parser.parse(safe ? "safe-" + position : position);
        });
        return property;
    }

    private static StyleValue<TaffyDimension> contentBasis(String raw) {
        return new StyleValue<TaffyDimension>(raw) {
            @Override
            protected TaffyDimension doCompute(String text) {
                return TaffyDimension.content();
            }
        };
    }

    /** An alignment as CSS writes it: {@code SAFE_FLEX_END} is {@code safe flex-end}. */
    private static String css(Object value) {
        return ((Enum<?>) value).name().toLowerCase(Locale.ROOT).replaceFirst("^safe_", "safe ")
                .replace("last_", "last ").replace('_', '-');
    }

    private static StyleProperty<GridTemplate> tracks(StyleProperty<GridTemplate> property) {
        return property.refusing(CssRefusals.NEGATIVE);
    }

    /** A position's offset, which a size's keywords are not. */
    private static StyleProperty<LengthPercentageAuto> inset(String name) {
        return create(name, LengthPercentageAuto.AUTO).refusing(raw -> raw.contains("-content") || raw.equals("stretch"));
    }

    /** CSS writes the packing as a word beside the direction: {@code row dense}, {@code dense}. */
    private static StyleProperty<GridAutoFlow> dense(StyleProperty<GridAutoFlow> property) {
        property.parsing(parser -> raw -> switch (raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")) {
            case "dense", "row dense", "dense row" -> StyleValue.of(raw, GridAutoFlow.ROW_DENSE);
            case "column dense", "dense column" -> StyleValue.of(raw, GridAutoFlow.COLUMN_DENSE);
            case "row-dense", "column-dense" -> StyleValue.of(raw, null);
            default -> parser.parse(raw);
        });
        property.setWriter(value -> value.name().toLowerCase(Locale.ROOT).replace('_', ' '));
        return property;
    }

    /**
     * CSS spells it {@code nowrap}, and has no {@code no-wrap}. {@code balance} goes alone or beside {@code wrap} or
     * {@code wrap-reverse}, in either order.
     */
    private static StyleProperty<FlexWrap> nowrap(StyleProperty<FlexWrap> property) {
        property.parsing(parser -> raw -> switch (raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")) {
            case "nowrap" -> StyleValue.of(raw, FlexWrap.NO_WRAP);
            case "wrap balance", "balance wrap" -> StyleValue.of(raw, FlexWrap.BALANCE);
            case "wrap-reverse balance", "balance wrap-reverse" -> StyleValue.of(raw, FlexWrap.WRAP_REVERSE_BALANCE);
            // the values' own names aren't CSS's
            case "no-wrap", "wrap-reverse-balance" -> StyleValue.of(raw, null);
            default -> parser.parse(raw);
        });
        property.setWriter(value -> switch (value) {
            case NO_WRAP -> "nowrap";
            case WRAP_REVERSE_BALANCE -> "wrap-reverse balance";
            default -> value.name().toLowerCase(Locale.ROOT).replace('_', '-');
        });
        return property;
    }

    /** {@code value} as it writes itself, with {@code word} where that is {@code auto}. */
    private static String instead(Object value, String word) {
        String written = String.valueOf(value);
        return written.equalsIgnoreCase("auto") ? word : written;
    }

    /** {@code none}, {@code max-width}'s name for no limit, where the engine's type says {@code auto}. */
    private static StyleProperty<TaffyDimension> maximum(StyleProperty<TaffyDimension> property) {
        // none is read ahead of the refusals, so the auto it means is not refused as a written auto is
        property.refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO).or(raw -> raw.contains("calc-size(auto")))
                .parsing(parser -> raw -> raw.trim().equalsIgnoreCase("none")
                        ? StyleValue.of(raw, TaffyDimension.auto()) : parser.parse(raw));
        property.setWriter(value -> instead(value, "none"));
        return property;
    }

    /** {@code normal}, CSS's name for a gap not set. */
    private static StyleProperty<LengthPercentageAuto> gap(StyleProperty<LengthPercentageAuto> property) {
        // normal is read ahead of the refusals, so the auto it means is not refused as a written auto is
        property.refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO))
                .parsing(parser -> raw -> raw.trim().equalsIgnoreCase("normal")
                        ? StyleValue.of(raw, LengthPercentageAuto.AUTO) : parser.parse(raw));
        property.setWriter(value -> instead(value, "normal"));
        return property;
    }

    private static StyleProperty<LengthPercentageAuto> padding(String name) {
        StyleProperty<LengthPercentageAuto> property = create(name, LengthPercentageAuto.ZERO);
        property.refusing(CssRefusals.NEGATIVE.or(CssRefusals.AUTO));
        return property;
    }

    public static StyleProperty<LengthPercentageAuto> create(String name, LengthPercentageAuto initialValue) {
        return StylePropertyRegistry.create(new LPAProperty(name, initialValue));
    }

    public static StyleProperty<LPSize> create(String name, LPSize initialValue) {
        return StylePropertyRegistry.create(new LPSizeProperty(name, initialValue));
    }

    public static StyleProperty<TaffyDimension> create(String name, TaffyDimension initialValue) {
        return StylePropertyRegistry.create(new DimensionProperty(name, initialValue));
    }

    public static StyleProperty<GridTemplate> create(String name, GridTemplate initialValue) {
        return StylePropertyRegistry.create(new GridTemplateProperty(name, initialValue));
    }

    public static StyleProperty<GridAuto> create(String name, GridAuto initialValue) {
        return StylePropertyRegistry.create(new GridAutoProperty(name, initialValue));
    }

    public static StyleProperty<GridTemplateAreas> create(String name, GridTemplateAreas initialValue) {
        return StylePropertyRegistry.create(new GridTemplateAreasProperty(name, initialValue));
    }

    public static StyleProperty<Grid> create(String name, Grid initialValue) {
        return StylePropertyRegistry.create(new GridProperty(name, initialValue));
    }


    /**
     * <b>Nothing to wire any more.</b> This attached a listener that carried a computed layout value
     * into the live Taffy style, which is how the old cascade reached layout at all. The new engine
     * has no per-property hook: {@code BoxStyle} reads the whole {@code ComputedStyle} on every sync,
     * so a layout property arrives by being read rather than by announcing itself.
     *
     * <p>Kept as a no-op rather than deleted with its ~60 call sites, which say WHICH Taffy setter a
     * property belongs to -- a table worth keeping legible for whoever writes the next one.</p>
     */
    private static <T> void createSetter(StyleProperty<T> property,
                                         BiConsumer<TaffyBridge, T> taffySetter) {
    }
}
