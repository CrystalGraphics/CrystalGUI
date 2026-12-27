package com.crystalgui.style.property;

import com.crystalgui.style.property.visual.text.TextEmphasisShorthand;
import com.crystalgui.style.animation.TimelineShorthands;
import com.crystalgui.style.property.visual.anchor.InterestDelayShorthand;
import com.crystalgui.style.property.visual.table.DisplayShorthand;
import com.crystalgui.style.property.visual.column.ColumnShorthands;
import com.crystalgui.style.property.visual.column.PageBreakShorthand;
import com.crystalgui.style.property.visual.text.TextSpacingShorthand;
import com.crystalgui.style.property.visual.svg.MarkerShorthand;
import com.crystalgui.style.property.visual.border.CornerShorthand;
import com.crystalgui.style.property.visual.lanes.GridLanesShorthand;
import com.crystalgui.style.property.visual.border.SideRadiusShorthand;
import com.crystalgui.style.property.visual.rule.GapShorthands;
import com.crystalgui.style.property.visual.anchor.PositionTryShorthand;
import com.crystalgui.style.property.visual.BackgroundPositionShorthand;
import com.crystalgui.style.property.visual.text.TextWrapShorthand;
import com.crystalgui.style.property.visual.text.TextWrapModeShorthand;
import com.crystalgui.style.property.visual.text.WhiteSpaceShorthand;
import com.crystalgui.style.property.layout.GridLineShorthand;
import com.crystalgui.style.animation.AnimationShorthand;
import com.crystalgui.style.property.visual.text.FontShorthand;
import com.crystalgui.style.property.visual.text.TextBoxShorthand;
import com.crystalgui.style.property.visual.text.font.FontSynthesisShorthand;
import com.crystalgui.style.property.visual.text.font.FontVariantShorthand;
import com.crystalgui.style.property.visual.text.TextDecorationShorthand;
import com.crystalgui.style.property.layout.FlexFlowShorthand;
import com.crystalgui.style.property.layout.FlexShorthand;
import com.crystalgui.style.property.layout.GridAreaShorthand;
import com.crystalgui.style.property.layout.GridTemplateShorthand;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.BackgroundShorthand;
import com.crystalgui.style.property.visual.MaskShorthand;
import com.crystalgui.style.property.visual.CaretShorthand;
import com.crystalgui.style.property.visual.motion.OffsetShorthand;
import com.crystalgui.style.property.visual.OutlineShorthand;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.property.visual.border.BorderRadiusShorthand;
import com.crystalgui.style.property.visual.border.CornerShapeProperties;
import com.crystalgui.style.property.visual.border.image.BorderImageShorthand;
import com.crystalgui.style.property.visual.cursor.CursorShorthand;
import com.crystalgui.style.property.visual.border.BorderShorthand;
import com.crystalgui.style.property.visual.paint.FillShorthand;
import com.crystalgui.style.property.visual.paint.StrokeShorthand;
import com.crystalgui.style.property.visual.transform.TransformOriginShorthand;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.crystalgui.style.property.visual.scroll.PositionShorthand;
import static com.crystalgui.style.property.StylePropertyRegistry.*;
import static com.crystalgui.style.property.layout.LayoutProperties.*;

/**
 * Every shorthand a sheet may write, by name. {@code DeclarationParser} expands through {@link #byName}
 * and {@code transition} animates a shorthand's longhands through {@link #covers}.
 *
 * <p>A new shorthand is one line in {@link #ALL}.</p>
 */
public final class Shorthands {

    private static final List<Shorthand> ALL = java.util.stream.Stream.of(java.util.stream.Stream.of(
            new AnimationShorthand(),
            new FontShorthand(),
            new FontVariantShorthand(),
            new FontSynthesisShorthand(),
            new TextBoxShorthand(),
            new TransitionShorthand(),
            new ContainerShorthand(),
            new TextWrapShorthand(),
            new TextWrapModeShorthand(),
            new WhiteSpaceShorthand(),
            new BackgroundPositionShorthand(),
            new PositionTryShorthand(),
            ColumnShorthands.COLUMNS,
            new PositionShorthand(),
            new DisplayShorthand(),
            new InterestDelayShorthand(),
            TimelineShorthands.RANGE,
            TimelineShorthands.SCROLL,
            TimelineShorthands.VIEW,
            TimelineShorthands.TRIGGER,
            TimelineShorthands.ACTIVATION_RANGE,
            TimelineShorthands.ACTIVE_RANGE,
            // The spelling sheets copied from the web use
            new AliasShorthand("-webkit-line-clamp", LINE_CLAMP),
            // Grid's old names for the gaps
            new AliasShorthand("word-wrap", StylePropertyRegistry.OVERFLOW_WRAP),
            new AliasShorthand("grid-row-gap", ROW_GAP),
            new AliasShorthand("grid-column-gap", COLUMN_GAP),
            new TextDecorationShorthand(),
            new TextEmphasisShorthand(),
            new EdgeShorthand("inset", TOP, RIGHT, BOTTOM, LEFT),
            new PairShorthand("inset-inline", LEFT, RIGHT),
            new PairShorthand("inset-block", TOP, BOTTOM),
            new PairShorthand("gap", ROW_GAP, COLUMN_GAP),
            new PairShorthand("place-content", ALIGN_CONTENT, JUSTIFY_CONTENT),
            new PairShorthand("place-items", ALIGN_ITEMS, JUSTIFY_ITEMS),
            new PairShorthand("place-self", ALIGN_SELF, JUSTIFY_SELF),
            new FlexFlowShorthand(),
            new GridAreaShorthand(),
            GridLineShorthand.row(),
            GridLineShorthand.column(),
            new GridTemplateShorthand(false),
            new GridTemplateShorthand(true),
            // The logical names, for the one writing mode there is: left to right, top to bottom
            new AliasShorthand("inline-size", WIDTH),
            new AliasShorthand("block-size", HEIGHT),
            new AliasShorthand("min-inline-size", MIN_WIDTH),
            new AliasShorthand("min-block-size", MIN_HEIGHT),
            new AliasShorthand("max-inline-size", MAX_WIDTH),
            new AliasShorthand("max-block-size", MAX_HEIGHT),
            new AliasShorthand("margin-inline-start", MARGIN_LEFT),
            new AliasShorthand("margin-inline-end", MARGIN_RIGHT),
            new AliasShorthand("margin-block-start", MARGIN_TOP),
            new AliasShorthand("margin-block-end", MARGIN_BOTTOM),
            new AliasShorthand("padding-inline-start", PADDING_LEFT),
            new AliasShorthand("padding-inline-end", PADDING_RIGHT),
            new AliasShorthand("padding-block-start", PADDING_TOP),
            new AliasShorthand("padding-block-end", PADDING_BOTTOM),
            new AliasShorthand("inset-inline-start", LEFT),
            new AliasShorthand("inset-inline-end", RIGHT),
            new AliasShorthand("inset-block-start", TOP),
            new AliasShorthand("inset-block-end", BOTTOM),
            new EdgeShorthand("margin", MARGIN_TOP, MARGIN_RIGHT, MARGIN_BOTTOM, MARGIN_LEFT),
            new PairShorthand("margin-inline", MARGIN_LEFT, MARGIN_RIGHT),
            new PairShorthand("margin-block", MARGIN_TOP, MARGIN_BOTTOM),
            new EdgeShorthand("padding", PADDING_TOP, PADDING_RIGHT, PADDING_BOTTOM, PADDING_LEFT),
            new PairShorthand("padding-inline", PADDING_LEFT, PADDING_RIGHT),
            new PairShorthand("padding-block", PADDING_TOP, PADDING_BOTTOM),
            new EdgeShorthand("border-width", BORDER_TOP, BORDER_RIGHT, BORDER_BOTTOM, BORDER_LEFT),
            new EdgeShorthand("border-style", BORDER_TOP_STYLE, BORDER_RIGHT_STYLE, BORDER_BOTTOM_STYLE,
                    BORDER_LEFT_STYLE),
            new EdgeShorthand("border-color", BORDER_TOP_COLOR, BORDER_RIGHT_COLOR, BORDER_BOTTOM_COLOR,
                    BORDER_LEFT_COLOR),
            new BorderShorthand("border",
                    List.of(BORDER_TOP, BORDER_RIGHT, BORDER_BOTTOM, BORDER_LEFT),
                    List.of(BORDER_TOP_STYLE, BORDER_RIGHT_STYLE, BORDER_BOTTOM_STYLE, BORDER_LEFT_STYLE),
                    List.of(BORDER_TOP_COLOR, BORDER_RIGHT_COLOR, BORDER_BOTTOM_COLOR, BORDER_LEFT_COLOR)),
            new BorderShorthand("border-top", List.of(BORDER_TOP), List.of(BORDER_TOP_STYLE), List.of(BORDER_TOP_COLOR)),
            new BorderShorthand("border-right", List.of(BORDER_RIGHT), List.of(BORDER_RIGHT_STYLE),
                    List.of(BORDER_RIGHT_COLOR)),
            new BorderShorthand("border-bottom", List.of(BORDER_BOTTOM), List.of(BORDER_BOTTOM_STYLE),
                    List.of(BORDER_BOTTOM_COLOR)),
            new BorderShorthand("border-left", List.of(BORDER_LEFT), List.of(BORDER_LEFT_STYLE),
                    List.of(BORDER_LEFT_COLOR)),
            BorderImageShorthand.border(),
            BorderImageShorthand.outline(),
            new CursorShorthand(),
            new MaskShorthand(),
            BorderImageShorthand.mask(),
            // CSS's logical borders and radii, for the one writing mode there is
            new BorderShorthand("border-block-start", List.of(BORDER_TOP), List.of(BORDER_TOP_STYLE), List.of(BORDER_TOP_COLOR)),
            new AliasShorthand("border-block-start-width", BORDER_TOP),
            new AliasShorthand("border-block-start-style", BORDER_TOP_STYLE),
            new AliasShorthand("border-block-start-color", BORDER_TOP_COLOR),
            new BorderShorthand("border-block-end", List.of(BORDER_BOTTOM), List.of(BORDER_BOTTOM_STYLE), List.of(BORDER_BOTTOM_COLOR)),
            new AliasShorthand("border-block-end-width", BORDER_BOTTOM),
            new AliasShorthand("border-block-end-style", BORDER_BOTTOM_STYLE),
            new AliasShorthand("border-block-end-color", BORDER_BOTTOM_COLOR),
            new BorderShorthand("border-inline-start", List.of(BORDER_LEFT), List.of(BORDER_LEFT_STYLE), List.of(BORDER_LEFT_COLOR)),
            new AliasShorthand("border-inline-start-width", BORDER_LEFT),
            new AliasShorthand("border-inline-start-style", BORDER_LEFT_STYLE),
            new AliasShorthand("border-inline-start-color", BORDER_LEFT_COLOR),
            new BorderShorthand("border-inline-end", List.of(BORDER_RIGHT), List.of(BORDER_RIGHT_STYLE), List.of(BORDER_RIGHT_COLOR)),
            new AliasShorthand("border-inline-end-width", BORDER_RIGHT),
            new AliasShorthand("border-inline-end-style", BORDER_RIGHT_STYLE),
            new AliasShorthand("border-inline-end-color", BORDER_RIGHT_COLOR),
            new BorderShorthand("border-block", List.of(BORDER_TOP, BORDER_BOTTOM), List.of(BORDER_TOP_STYLE, BORDER_BOTTOM_STYLE),
                    List.of(BORDER_TOP_COLOR, BORDER_BOTTOM_COLOR)),
            new PairShorthand("border-block-width", BORDER_TOP, BORDER_BOTTOM),
            new PairShorthand("border-block-style", BORDER_TOP_STYLE, BORDER_BOTTOM_STYLE),
            new PairShorthand("border-block-color", BORDER_TOP_COLOR, BORDER_BOTTOM_COLOR),
            new BorderShorthand("border-inline", List.of(BORDER_LEFT, BORDER_RIGHT), List.of(BORDER_LEFT_STYLE, BORDER_RIGHT_STYLE),
                    List.of(BORDER_LEFT_COLOR, BORDER_RIGHT_COLOR)),
            new PairShorthand("border-inline-width", BORDER_LEFT, BORDER_RIGHT),
            new PairShorthand("border-inline-style", BORDER_LEFT_STYLE, BORDER_RIGHT_STYLE),
            new PairShorthand("border-inline-color", BORDER_LEFT_COLOR, BORDER_RIGHT_COLOR),
            new PairShorthand("border-start-start-radius", BorderRadiusProperties.TOP_LEFT_X, BorderRadiusProperties.TOP_LEFT_Y),
            new PairShorthand("border-start-end-radius", BorderRadiusProperties.TOP_RIGHT_X, BorderRadiusProperties.TOP_RIGHT_Y),
            new PairShorthand("border-end-start-radius", BorderRadiusProperties.BOTTOM_LEFT_X, BorderRadiusProperties.BOTTOM_LEFT_Y),
            new PairShorthand("border-end-end-radius", BorderRadiusProperties.BOTTOM_RIGHT_X, BorderRadiusProperties.BOTTOM_RIGHT_Y),
            new BorderRadiusShorthand(),
            new EdgeShorthand("corner-shape", CornerShapeProperties.TOP_LEFT, CornerShapeProperties.TOP_RIGHT, CornerShapeProperties.BOTTOM_RIGHT,
                    CornerShapeProperties.BOTTOM_LEFT),
            new PairShorthand("corner-top-shape", CornerShapeProperties.TOP_LEFT, CornerShapeProperties.TOP_RIGHT),
            new PairShorthand("corner-right-shape", CornerShapeProperties.TOP_RIGHT, CornerShapeProperties.BOTTOM_RIGHT),
            new PairShorthand("corner-bottom-shape", CornerShapeProperties.BOTTOM_LEFT, CornerShapeProperties.BOTTOM_RIGHT),
            new PairShorthand("corner-left-shape", CornerShapeProperties.TOP_LEFT, CornerShapeProperties.BOTTOM_LEFT),
            new PairShorthand("corner-block-start-shape", CornerShapeProperties.TOP_LEFT, CornerShapeProperties.TOP_RIGHT),
            new PairShorthand("corner-block-end-shape", CornerShapeProperties.BOTTOM_LEFT, CornerShapeProperties.BOTTOM_RIGHT),
            new PairShorthand("corner-inline-start-shape", CornerShapeProperties.TOP_LEFT, CornerShapeProperties.BOTTOM_LEFT),
            new PairShorthand("corner-inline-end-shape", CornerShapeProperties.TOP_RIGHT, CornerShapeProperties.BOTTOM_RIGHT),
            new AliasShorthand("corner-start-start-shape", CornerShapeProperties.TOP_LEFT),
            new AliasShorthand("corner-start-end-shape", CornerShapeProperties.TOP_RIGHT),
            new AliasShorthand("corner-end-start-shape", CornerShapeProperties.BOTTOM_LEFT),
            new AliasShorthand("corner-end-end-shape", CornerShapeProperties.BOTTOM_RIGHT),
            new PairShorthand("border-top-left-radius", BorderRadiusProperties.TOP_LEFT_X, BorderRadiusProperties.TOP_LEFT_Y),
            new PairShorthand("border-top-right-radius", BorderRadiusProperties.TOP_RIGHT_X,
                    BorderRadiusProperties.TOP_RIGHT_Y),
            new PairShorthand("border-bottom-right-radius", BorderRadiusProperties.BOTTOM_RIGHT_X,
                    BorderRadiusProperties.BOTTOM_RIGHT_Y),
            new PairShorthand("border-bottom-left-radius", BorderRadiusProperties.BOTTOM_LEFT_X,
                    BorderRadiusProperties.BOTTOM_LEFT_Y),
            new EdgeShorthand("outline-offset", OUTLINE_OFFSET_TOP, OUTLINE_OFFSET_RIGHT, OUTLINE_OFFSET_BOTTOM,
                    OUTLINE_OFFSET_LEFT),
            new OutlineShorthand(),
            new CaretShorthand(),
            new OffsetShorthand(),
            new BackgroundShorthand(),
            new PairShorthand("overflow", OVERFLOW_X, OVERFLOW_Y),
            new AliasShorthand("overflow-block", OVERFLOW_Y),
            new AliasShorthand("overflow-inline", OVERFLOW_X),
            new EdgeShorthand("scroll-padding", SCROLL_PADDING_TOP, SCROLL_PADDING_RIGHT, SCROLL_PADDING_BOTTOM, SCROLL_PADDING_LEFT),
            new PairShorthand("scroll-padding-block", SCROLL_PADDING_TOP, SCROLL_PADDING_BOTTOM),
            new PairShorthand("scroll-padding-inline", SCROLL_PADDING_LEFT, SCROLL_PADDING_RIGHT),
            new AliasShorthand("scroll-padding-block-start", SCROLL_PADDING_TOP),
            new AliasShorthand("scroll-padding-block-end", SCROLL_PADDING_BOTTOM),
            new AliasShorthand("scroll-padding-inline-start", SCROLL_PADDING_LEFT),
            new AliasShorthand("scroll-padding-inline-end", SCROLL_PADDING_RIGHT),
            new EdgeShorthand("scroll-margin", SCROLL_MARGIN_TOP, SCROLL_MARGIN_RIGHT, SCROLL_MARGIN_BOTTOM, SCROLL_MARGIN_LEFT),
            new PairShorthand("scroll-margin-block", SCROLL_MARGIN_TOP, SCROLL_MARGIN_BOTTOM),
            new PairShorthand("scroll-margin-inline", SCROLL_MARGIN_LEFT, SCROLL_MARGIN_RIGHT),
            new AliasShorthand("scroll-margin-block-start", SCROLL_MARGIN_TOP),
            new AliasShorthand("scroll-margin-block-end", SCROLL_MARGIN_BOTTOM),
            new AliasShorthand("scroll-margin-inline-start", SCROLL_MARGIN_LEFT),
            new AliasShorthand("scroll-margin-inline-end", SCROLL_MARGIN_RIGHT),
            new PairShorthand("overscroll-behavior", OVERSCROLL_BEHAVIOR_X, OVERSCROLL_BEHAVIOR_Y),
            new AliasShorthand("overscroll-behavior-block", OVERSCROLL_BEHAVIOR_Y),
            new AliasShorthand("overscroll-behavior-inline", OVERSCROLL_BEHAVIOR_X),
            new FlexShorthand(),
            new TransformOriginShorthand(),
            new PairShorthand("text-offset", TEXT_OFFSET_X, TEXT_OFFSET_Y, "0"),
            new FillShorthand(),
            new StrokeShorthand(),
            new TextStrokeShorthand(),
            new TextSpacingShorthand(),
            new MarkerShorthand(),
            new PageBreakShorthand("page-break-before", StylePropertyRegistry.BREAK_BEFORE, false),
            new PageBreakShorthand("page-break-after", StylePropertyRegistry.BREAK_AFTER, false),
            new PageBreakShorthand("page-break-inside", StylePropertyRegistry.BREAK_INSIDE, true)), GapShorthands.ALL.stream(),
            SideRadiusShorthand.all().stream(), CornerShorthand.all().stream(),
            java.util.stream.Stream.<Shorthand>of(new GridLanesShorthand()),
            com.crystalgui.style.property.visual.compat.WebCompat.SHORTHANDS.stream()).flatMap(x -> x).toList();

    // Threads: filled once by the static initialiser
    private static final Map<String, Shorthand> BY_NAME = new HashMap<>();
    static {
        for (Shorthand s : ALL) BY_NAME.put(s.name(), s);
    }

    private Shorthands() {
    }

    /** The shorthand a sheet writes as {@code name}, or as an alias of one ({@link PropertyAliases}), or null. */
    public static @Nullable Shorthand byName(String name) {
        Shorthand own = BY_NAME.get(name);
        if (own != null) return own;
        String target = PropertyAliases.canonical(name);
        return target.equals(name) ? null : BY_NAME.get(target);
    }

    /** Whether {@code transition: <name> ...} animates {@code longhand}. */
    public static boolean covers(String name, StyleProperty<?> longhand) {
        Shorthand s = byName(name);
        return s != null && s.longhands().contains(longhand);
    }

    /** Every shorthand, for tools that list what a sheet may write. */
    public static List<Shorthand> all() {
        return ALL;
    }
}
