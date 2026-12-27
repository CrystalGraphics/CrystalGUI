package com.crystalgui.style.property;

import com.crystalgui.style.property.visual.text.RubyPosition;
import com.crystalgui.style.property.visual.text.RubyAlign;
import com.crystalgui.style.property.visual.text.RubyOverhang;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import com.crystalgui.style.sheet.FontPalettes;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgraphics.api.text.CgCjkRules;
import com.crystalgraphics.api.text.CgDecorationRules;
import com.crystalgui.style.property.layout.LegacyBoxProperties;
import com.crystalgui.style.property.visual.AcceptedProperties;
import com.crystalgui.style.property.visual.BoxReflect;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.property.visual.WebkitInertProperties;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.property.visual.border.CornerShapeProperties;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.style.property.visual.text.CjkValues;
import com.crystalgui.style.property.visual.text.TextEmphasis;
import com.crystalgui.style.property.visual.text.DecorationInset;
import com.crystalgraphics.api.text.CgHyphens;
import com.crystalgui.style.property.visual.text.Hyphenate;
import com.crystalgui.style.property.visual.text.TextBoxEdge;
import com.crystalgui.style.property.visual.text.TextBoxTrim;
import com.crystalgui.style.property.visual.text.TextSecurity;
import com.crystalgui.style.property.visual.text.VerticalAlign;
import com.crystalgui.style.property.visual.text.font.FontSizeAdjust;
import com.crystalgui.style.property.visual.text.font.FontAlternates;
import com.crystalgraphics.api.text.CgJustify;
import com.crystalgui.style.property.visual.text.LineClamp;
import com.crystalgui.style.property.visual.text.TextAlignLast;
import com.crystalgui.style.property.visual.text.TextIndent;
import com.crystalgui.style.property.visual.text.TabSize;
import java.util.regex.Pattern;
import java.util.function.Function;
import com.crystalgui.style.property.visual.text.font.FontSynthesis;
import com.crystalgui.style.property.visual.text.font.FontOpticalSizing;
import com.crystalgui.style.property.visual.text.font.FontWidth;
import com.crystalgui.style.property.visual.text.font.FontVariations;
import com.crystalgui.style.property.visual.text.font.FontFeatures;
import com.crystalgui.style.property.visual.transform.TransformStyle;
import com.crystalgui.style.property.visual.transform.BackfaceVisibility;
import com.crystalgui.style.property.visual.transform.PerspectiveValue;
import com.crystalgui.style.property.visual.scroll.ScrollbarGutter;
import com.crystalgui.style.property.visual.scroll.ScrollTargetGroup;
import com.crystalgui.style.property.visual.scroll.ScrollMarkerGroup;
import com.crystalgui.style.property.visual.scroll.PositionScheme;
import com.crystalgui.style.property.layout.length.LPAProperty;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import com.crystalgui.style.property.visual.scroll.OverflowAnchor;
import com.crystalgui.style.property.visual.scroll.ScrollAxisLock;
import com.crystalgui.style.property.visual.scroll.ScrollInitialTarget;
import com.crystalgui.style.property.visual.scroll.ScrollSnapStop;
import com.crystalgui.style.animation.AnimationGrammar;
import com.crystalgui.style.property.general.floats.TimeValue;
import com.crystalgui.style.property.visual.table.TableSizing;
import com.crystalgui.style.property.visual.table.EmptyCells;
import com.crystalgui.style.property.visual.table.CaptionSide;
import com.crystalgui.style.property.visual.table.BorderSpacing;
import com.crystalgui.style.property.visual.table.BorderCollapse;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.visual.column.BreakInside;
import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgui.style.property.visual.rule.GapDecoration;
import com.crystalgui.style.property.visual.column.ColumnBreak;
import com.crystalgui.style.property.visual.column.ColumnSpan;
import com.crystalgui.style.property.visual.column.ColumnFill;
import com.crystalgui.style.CssLength;
import java.util.ArrayList;
import com.crystalgui.style.property.visual.anchor.TryOrder;
import com.crystalgui.style.property.visual.anchor.PositionVisibility;
import com.crystalgui.style.property.visual.anchor.PositionTry;
import com.crystalgui.style.property.visual.anchor.PositionArea;
import com.crystalgui.style.property.visual.LayerList;
import com.crystalgui.style.property.visual.BackgroundAttachment;
import com.crystalgui.style.property.general.enums.EnumValue;
import com.crystalgui.style.property.visual.ContainerType;
import com.crystalgui.style.property.visual.text.TextWrapStyle;
import com.crystalgui.style.property.visual.scroll.ScrollSnapAlign;
import com.crystalgui.style.property.visual.scroll.ScrollSnapType;
import com.crystalgraphics.api.text.CgDecorationStyle;
import com.crystalgui.style.property.visual.text.OverflowWrap;
import com.crystalgraphics.api.text.CgWordBreak;
import com.crystalgui.style.property.visual.ObjectFit;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.property.visual.text.CounterChanges;
import com.crystalgui.style.property.visual.text.Quotes;
import com.crystalgui.style.property.visual.CaretAnimation;
import com.crystalgui.style.property.visual.CaretShape;
import com.crystalgui.style.property.visual.Interactivity;
import com.crystalgui.style.property.visual.ReadingFlow;
import com.crystalgui.style.property.visual.FieldSizing;
import com.crystalgui.style.property.visual.transform.TransformBox;
import com.crystalgui.style.property.visual.motion.OffsetPath;
import com.crystalgui.style.property.visual.motion.OffsetPoint;
import com.crystalgui.style.property.visual.motion.OffsetValue;
import com.crystalgui.style.property.visual.motion.OffsetRotate;
import com.crystalgui.style.property.visual.text.DecorationLengthValue;
import java.util.function.Predicate;
import com.crystalgui.style.transition.TransitionLonghand;
import com.crystalgui.style.property.visual.ScrollbarColor;
import com.crystalgui.style.property.visual.ScrollbarWidth;
import com.crystalgui.style.property.visual.text.LineClampValue;
import com.crystalgui.style.property.visual.text.LetterSpacingValue;
import com.crystalgui.style.property.visual.text.TextTransform;
import com.crystalgui.style.property.visual.transform.TransformPartProperty;
import com.crystalgui.style.property.visual.PointerEvents;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.animation.AnimationList;
import com.crystalgui.style.property.visual.paint.Satin;
import com.crystalgui.style.property.visual.paint.Bevel;
import com.crystalgui.style.CssAngle;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgraphics.api.text.CgFontVariantEmoji;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.text.style.CgTextStyle;
import java.util.Objects;

import com.crystalgui.style.property.general.bools.BoolValue;
import com.crystalgui.style.property.general.enums.EnumProperty;
import com.crystalgui.style.property.general.floats.FloatProperty;
import com.crystalgui.style.property.general.ints.IntProperty;
import com.crystalgui.style.property.general.strings.StringValue;
import com.crystalgui.style.property.visual.BackgroundRepeat;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.BorderShape;
import com.crystalgui.style.property.visual.MaskClip;
import com.crystalgui.style.property.visual.OverflowClipMargin;
import com.crystalgui.style.property.visual.OverflowClipMarginValue;
import com.crystalgui.style.property.visual.MaskMode;
import com.crystalgui.style.property.visual.BorderShapeProperty;
import com.crystalgui.style.property.visual.ClipPathProperty;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.stacking.Isolation;
import com.crystalgui.style.property.visual.stacking.WillChange;
import com.crystalgui.style.property.visual.stacking.WillChangeValue;
import com.crystalgui.style.property.visual.stacking.ZIndex;
import com.crystalgui.style.property.visual.stacking.ZIndexProperty;
import com.crystalgui.style.property.visual.Resize;
import com.crystalgui.style.property.visual.OverscrollBehavior;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.style.property.visual.ScrollBehavior;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.cursor.CursorImages;
import com.crystalgui.style.property.visual.border.image.BorderImageRepeat;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;
import com.crystalgui.style.property.visual.text.PaintOrder;
import com.crystalgui.style.property.visual.image.MaskComposite;
import com.crystalgui.style.property.visual.paint.PaintBlendList;
import com.crystalgui.style.property.visual.paint.PaintBreak;
import com.crystalgui.style.property.visual.paint.PaintImageProperty;
import com.crystalgui.style.property.visual.paint.StrokeColorList;
import com.crystalgui.style.property.visual.paint.StrokeLinejoin;
import com.crystalgui.style.property.visual.paint.StrokeWidthList;
import com.crystalgui.style.property.visual.text.StrokeAlign;
import com.crystalgui.style.property.visual.border.LengthPercentProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.color.ColorProperty;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.color.StyleColorProperty;
import com.crystalgui.style.property.visual.OutlineStyle;
import com.crystalgui.style.property.visual.border.BorderStyle;
import com.crystalgui.style.property.visual.text.FontSizeValue;
import com.crystalgui.style.property.visual.text.FontFamilyValue;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.filter.FilterProperty;
import com.crystalgui.style.property.visual.shadow.ShadowGrammar;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.shadow.ShadowListProperty;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontStyleValue;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.text.FontWeightValue;
import com.crystalgui.style.property.visual.text.TextAlign;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import com.crystalgui.style.property.visual.text.TextDecorationLineValue;
import com.crystalgui.style.property.visual.text.TextOverflow;
import com.crystalgui.style.property.visual.text.WhiteSpace;
import com.crystalgui.style.property.visual.text.LineHeightProperty;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.style.property.visual.image.ImageProperty;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.style.property.visual.transform.TransformOriginShorthand;
import com.crystalgui.style.property.visual.transform.TransformProperty;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.visual.backdrop.BackdropFilterValue;
import com.crystalgui.style.transition.InterpolateSize;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.style.transition.TransitionValue;
import com.crystalgui.style.transition.ViewTransitionScope;
import com.crystalgui.style.property.visual.transform.Transform;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

public class StylePropertyRegistry {
    // Every `addListener` registration that stood here is gone with the property-listener API -- see
    // `StyleProperty`. They were the old cascade's bridge into Taffy and into `UIElement`'s caches
    // (`invalidateFocusableChain`, `onPositionModeChanged`, `invalidatePoseCachesRecursively`,
    // `onResizeModeChanged`, `taffyBridge.set*`). The new engine needs none of them: `BoxStyle` reads
    // `ComputedStyle` on every sync, and the two cases that still need telling -- a `font-size` that
    // moves an `em`, and `resize` growing handles -- go through `UIElement.computedChanged`.

    private static final Map<String, StyleProperty<?>> PROPERTIES_BY_NAME = new ConcurrentHashMap<>();
    private static volatile AtomicReferenceArray<StyleProperty<?>> PROPERTIES_BY_ID = new AtomicReferenceArray<>(256);

    // ── Properties ───────────────────────────────────────────────────────────

    /** CSS {@code background-image}, drawn over {@link #BACKGROUND_COLOR}. A sheet usually writes the {@code background} shorthand. */
    public static final StyleProperty<CgUiImage> BACKGROUND_IMAGE = image("background-image");
    /**
     * {@code backdrop-filter} — CSS's own name for what is done to whatever shows through an element.
     *
     * <p>A PROPERTY and not a {@code background} value, which is the whole of why it moved: as a value
     * it occupied the one background slot, so an element could have glass or a colour and never both.
     * A backdrop filter runs UNDER the element's own background, which is how the web writes acrylic —
     * {@code backdrop-filter: blur(8px)} beside {@code background-color: #1C1D21CC}.</p>
     *
     * <p>{@link CgBackdropFilter#NONE} until set: an element with no filter captures nothing. @see BackdropFilterValue</p>
     */
    public static final StyleProperty<CgBackdropFilter> BACKDROP_FILTER = create(
            new StyleProperty<>("backdrop-filter", CgBackdropFilter.class, CgBackdropFilter.NONE, BackdropFilterValue::new)
                    .setWriter(BackdropFilterValue::write)
                    .setAllowTransition(true).setInterpolator(BackdropFilterValue::interpolate));

    /**
     * CSS {@code filter}: what is done to the element itself, everything in it drawn as one picture first. Its own
     * {@code backdrop-filter} is under it and not filtered, as in Chromium. Anything but {@code none} makes the box a
     * stacking context, and glass inside it sees nothing behind it.
     *
     * <pre>
     *   .locked { filter: grayscale(1) brightness(0.6); }
     *   .card   { filter: drop-shadow(0 4px 6px #00000080); }
     * </pre>
     *
     * @see FilterList
     */
    public static final StyleProperty<FilterList> FILTER = create(new FilterProperty("filter"));

    public static final StyleProperty<CgUiImage> OVERLAY = image("overlay")
            // CSS's own `overlay: auto`, which a browser ignores from an author
            .parsing(read -> raw -> raw.trim().equalsIgnoreCase("auto") ? StyleValue.of(raw, CgUiImage.NONE) : read.parse(raw));
    // Geometry longhands for the `overlay` layer, mirroring CSS background-origin / object-fit /
    // object-position. Defaults reproduce the engine's pre-existing behaviour exactly (stretch to
    // the full border box), so adding them changes nothing until a stylesheet opts in. Deliberately
    // NOT transition-enabled — enums don't interpolate.
    public static final StyleProperty<BoxOrigin> OVERLAY_ORIGIN =
            create("overlay-origin", BoxOrigin.class, BoxOrigin.BORDER_BOX,
                    raw -> StyleValue.of(raw, box(raw))).setWriter(StylePropertyRegistry::keyword);
    public static final StyleProperty<DrawableFit> OVERLAY_SIZE =
            create("overlay-size", DrawableFit.class, DrawableFit.FILL, DrawableFit.Size::new)
                    .setWriter(DrawableFit::write);
    public static final StyleProperty<DrawableAlign> OVERLAY_POSITION =
            create("overlay-position", DrawableAlign.class, DrawableAlign.CENTER, DrawableAlign.Value::new)
                    .setWriter(DrawableAlign::write);
    // Multiplies an overlay picture's own colours; white leaves it as authored. Transitions as a colour.
    public static final StyleProperty<Integer> OVERLAY_TINT = create(new ColorProperty("overlay-tint", 0xFFFFFFFF));
    /** CSS {@code image-rendering}: how an {@code image()} picture is scaled. Inherited. @see ImageRendering */
    public static final StyleProperty<ImageRendering> IMAGE_RENDERING =
            create("image-rendering", ImageRendering.class, ImageRendering.AUTO).setInheritable(true);
    /** CSS {@code background-color}: a fill under the background image, initially transparent. */
    public static final StyleProperty<Integer> BACKGROUND_COLOR = create(new ColorProperty("background-color", 0));
    /**
     * Multiplies the background image's own colours, white leaving it as drawn. Ours, as {@link #OVERLAY_TINT}
     * is: CSS has no tint, and a pressed 9-slice button is drawn darker than its sprite this way.
     *
     * <pre>
     *   button:active { background: asset("crystalgui:ore", "button-pressed"); background-tint: #DDDDDD; }
     * </pre>
     */
    public static final StyleProperty<Integer> BACKGROUND_TINT = create(new ColorProperty("background-tint", 0xFFFFFFFF));
    /**
     * CSS {@code background-size}. {@code auto}, the initial, draws a picture at its own size; a gradient, a sprite, an
     * icon and anything else with no size of its own fills the positioning area. One per layer. @see LayerList
     */
    public static final StyleProperty<LayerList<DrawableFit>> BACKGROUND_SIZE = create(
            LayerList.property("background-size", DrawableFit.NONE, DrawableFit.Size::new, DrawableFit::write))
            .setAllowTransition(true).setInterpolator(LayerList.interpolating(DrawableFit::interpolate))
            .elideReset();
    /** CSS {@code background-position-x}, initially the area's left edge. {@code background-position} sets it and -y. */
    public static final StyleProperty<LayerList<DrawableAlign.Axis>> BACKGROUND_POSITION_X = create(
            LayerList.property("background-position-x", DrawableAlign.Axis.START,
                    raw -> StyleValue.of(raw, DrawableAlign.Axis.parse(raw, true)), a -> DrawableAlign.Axis.write(a, true)))
            .setAllowTransition(true).setInterpolator(LayerList.interpolating(DrawableAlign.Axis::interpolate))
            .elideReset();
    public static final StyleProperty<LayerList<DrawableAlign.Axis>> BACKGROUND_POSITION_Y = create(
            LayerList.property("background-position-y", DrawableAlign.Axis.START,
                    raw -> StyleValue.of(raw, DrawableAlign.Axis.parse(raw, false)), a -> DrawableAlign.Axis.write(a, false)))
            .setAllowTransition(true).setInterpolator(LayerList.interpolating(DrawableAlign.Axis::interpolate))
            .elideReset();
    /** CSS {@code background-repeat}, initially {@code repeat}. One per layer. */
    public static final StyleProperty<LayerList<BackgroundRepeat>> BACKGROUND_REPEAT = create(
            LayerList.property("background-repeat", BackgroundRepeat.REPEAT, BackgroundRepeat.Value::new, String::valueOf))
            .elideReset();
    /** CSS {@code background-origin}: the area a layer is sized and placed in, initially inside the border. */
    public static final StyleProperty<LayerList<BoxOrigin>> BACKGROUND_ORIGIN = create(
            LayerList.property("background-origin", BoxOrigin.PADDING_BOX,
                    raw -> StyleValue.of(raw, box(raw)), StylePropertyRegistry::keyword))
            .elideReset();
    /**
     * CSS {@code background-clip}: where a layer is cut off, initially at the border's outer edge. The colour's is the
     * last. {@code text}, as the first value on a text element, draws the whole background through its letters.
     */
    public static final StyleProperty<LayerList<BoxOrigin>> BACKGROUND_CLIP = create(
            LayerList.property("background-clip", BoxOrigin.BORDER_BOX, StylePropertyRegistry::clip,
                    StylePropertyRegistry::keyword))
            .elideReset();
    /** CSS {@code background-attachment}. @see BackgroundAttachment */
    public static final StyleProperty<LayerList<BackgroundAttachment>> BACKGROUND_ATTACHMENT = create(
            keywords("background-attachment", BackgroundAttachment.class, BackgroundAttachment.SCROLL))
            .elideReset();
    public static final StyleProperty<Float> OPACITY = create("opacity", 1f).setRange(0f, 1f)
            .parsing(CssNumbers::alpha);
    /**
     * CSS {@code zoom}: scales every length of the element and what is under it, laid out again at that size rather than
     * transformed. Composes down the tree into {@link com.crystalgui.style.ComputedStyle#effectiveZoom}, as Blink's.
     * {@code .compact { zoom: 0.8; }}
     */
    public static final StyleProperty<Float> ZOOM = create("zoom", 1f).setRange(0.01f, 100f)
            .parsing(CssNumbers::zoom)
            .setInterpolator(CssNumbers::blendZoom);
    // Matches real CSS: `color` inherits by default. Layout/box-model properties below (z-index,
    // clip, and everything in LayoutProperties) do not — none of them are inherited in real CSS either.
    public static final StyleProperty<Integer> COLOR = create(new ColorProperty("color", -1)).setInheritable(true)
            .webInitial(0xFF000000);
    // Matches real CSS: font-size/font-family both inherit by default. Default font-family points
    // at the same default font CgUiPaintContext already loads, so an element with no font-family
    // anywhere in its ancestor chain still resolves to something that works.
    /**
     * The size every {@code em} on this element is a multiple of.
     *
     * <p>The listener is what makes the unit <b>live</b> rather than resolved-once. An {@code em} is
     * turned into pixels when {@code StyleEngine} resolves what matched, and nothing else re-runs that — so a font
     * size arriving afterwards, from a widget writing its own at INLINE or IMPORTANT, would leave every
     * {@code em} on the element at the size it had when its rules last matched. {@code TextEditor} does
     * exactly that to its gutter on every zoom, which is the case this was found on.</p>
     *
     * <p>Costs one predicate per font-size change on elements that use no {@code em} at all, which is
     * nearly all of them: {@code StyleEngine.markFontRelative} asks what was resolved and returns.</p>
     */
    public static final StyleProperty<Float> FONT_SIZE = create("font-size", Float.class, 16f, FontSizeValue::new)
            .setInheritable(true).setWriter(size -> plainNumber(size) + "px")
            .setAllowTransition(true).setInterpolator((from, to, t) -> Math.max(0f, from + (to - from) * t));

    /**
     * The UI's default face — <b>proportional</b>, and monospace is applied to code surfaces instead.
     *
     * <h3>The whole UI in a mono face was wrong, and both references agree</h3>
     *
     * <p>It was briefly JetBrains Mono everywhere, on the reasoning that anything laying code out by
     * <em>counting characters</em> — the Quick Documentation popup's hanging indent under
     * {@code implements}, indent guides, a column ruler — is exact in a monospace face and only
     * approximate in a proportional one. That reasoning is sound and its scope was not: it argues for
     * mono on <b>code</b>, and says nothing about a menu bar or a tab strip, which read worse in it.</p>
     *
     * <p>IntelliJ uses Inter for the entire IDE and JetBrains Mono only in the editor; VS Code does the
     * same with the system UI font. So the mono face is declared by {@code editor/text-editor.css} on the editor
     * and on {@code .syntax-text} — the class that already means "this text is code" — and the default
     * here stays the proportional one every other widget inherits.</p>
     *
     * <p>Still a <b>preference list</b>, which is what {@code font-family} means: the first entry that
     * loads wins and the rest supply glyphs it lacks. {@code FontFamilyCache.build} had to be corrected
     * for that to be true — it demanded the first entry specifically and threw when it was absent, which
     * made naming a font you had not shipped yet a crash at first paint.</p>
     */
    public static final StyleProperty<List<String>> FONT_FAMILY = create(
            // The families base/fonts.css declares, Twemoji drawing every emoji, then the UI face's file, for text drawn
            // before that sheet is parsed
            "font-family", List.of("IBM Plex Sans", "Twemoji"), FontFamilyValue::new
    ).setInheritable(true)
            // A STACK IS COMMA-SEPARATED, which is what its parser splits on. Written unquoted, which
            // round-trips: the parser unquotes, and neither a resource path nor a family name holds a comma.
            .setWriter(stack -> String.join(", ", stack));
    /**
     * CSS {@code text-shadow}: a shadow list, first shadow on top. Inherited, initially {@code none}.
     *
     * <pre>
     *   text-shadow: 1px 1px 2px black;
     *   text-shadow: 0 0 8px #4cf, 0 0 2px white;     a glow is a shadow with no offset
     *   text-shadow: 0 0 4px 1px currentcolor inset;  Level 4: spread and inset
     * </pre>
     *
     * <p>CSS Text Decoration 4's grammar, which adds a non-negative spread and {@code inset} to Level 3's.
     * Painted by the text renderer as Chrome paints it: each glyph's own shadow, blurred per glyph with
     * sigma half the radius. @see ShadowList @see com.crystalgui.render.text.CssTextStyle</p>
     */
    public static final StyleProperty<ShadowList> TEXT_SHADOW =
            create(new ShadowListProperty("text-shadow", ShadowGrammar.TEXT_LEVEL_4)).setInheritable(true);
    /**
     * CSS {@code box-shadow}: a box's shadows, the first on top. Not inherited, initially {@code none}.
     *
     * <pre>
     *   box-shadow: 0 12px 36px #0000001F;                    under a panel: x, y, blur, colour
     *   box-shadow: 0 0 0 2px gold;                           a ring: a spread with no blur
     *   box-shadow: 0 1px 3px #0006, inset 0 1px #FFFFFF30;   a lift, and a lit top edge inside
     * </pre>
     * CSS Backgrounds 3: an outer shadow shows only outside the border box and an inset one only inside the padding box,
     * both in the box's corners. Takes no space. {@code filter: drop-shadow()} is the other one, cast by whatever the
     * element draws.
     */
    public static final StyleProperty<ShadowList> BOX_SHADOW =
            create(new ShadowListProperty("box-shadow", ShadowGrammar.BOX));
    /**
     * Ours: the shadows of the picture an element shows (its {@code overlay}), cast from the picture's silhouette, in
     * {@code text-shadow}'s grammar. Not inherited, as an icon's glow isn't its children's.
     * <pre>
     *   picture-shadow: 0 0 6px 2px #30C0FF plus-lighter;   a glow round the icon
     *   picture-shadow: 3px 4px 4px #00000090;              a drop shadow in its shape
     *   picture-shadow: inset 2px 2px 2px #0008;            an inner shadow, over the picture
     * </pre>
     * {@code filter: drop-shadow()} is the web's, over everything the element draws, as a layer.
     */
    public static final StyleProperty<ShadowList> PICTURE_SHADOW =
            create(new ShadowListProperty("picture-shadow", ShadowGrammar.TEXT_LEVEL_4));
    /**
     * Ours: Photoshop's Bevel &amp; Emboss on text and pictures, lit by {@code light-angle} and {@code light-altitude}.
     * Inherited, as {@code stroke} is; initially {@code none}. Animates, as {@link Bevel#interpolate} says.
     *
     * <pre>{@code
     * .title { bevel: inner 3px chisel gloss(ring); }
     * .coin  { bevel: emboss 6px soften(1px); light-altitude: 45deg; }
     * }</pre>
     * @see Bevel
     */
    public static final StyleProperty<Bevel> BEVEL = create(new StyleProperty<>("bevel", Bevel.class, Bevel.NONE,
            raw -> new StyleValue<Bevel>(raw) {
                @Override
                protected Bevel doCompute(String value) {
                    return Bevel.parse(value);
                }
            })).setInheritable(true).setAllowTransition(true).setInterpolator(Bevel::interpolate);
    /** Ours: Photoshop's Satin on text and pictures. Inherited, initially {@code none}, and animates. @see Satin */
    public static final StyleProperty<Satin> SATIN = create(new StyleProperty<>("satin", Satin.class, Satin.NONE,
            raw -> new StyleValue<Satin>(raw) {
                @Override
                protected Satin doCompute(String value) {
                    return Satin.parse(value);
                }
            })).setInheritable(true).setAllowTransition(true).setInterpolator(Satin::interpolate);
    /** Ours: how high a {@code bevel}'s light stands, flat at 0 and overhead at 90. Inherited, initially {@code 30deg}. */
    public static final StyleProperty<Float> LIGHT_ALTITUDE = create(new StyleProperty<>("light-altitude", Float.class,
            CgEffect.LIGHT_ALTITUDE, raw -> new StyleValue<Float>(raw) {
        @Override
        protected Float doCompute(String value) {
            return CssAngle.parseDegrees(value);
        }
    })).setInheritable(true).setAllowTransition(true).setInterpolator((from, to, t) -> from + (to - from) * t)
            .setWriter(degrees -> plainNumber(degrees) + "deg");
    /**
     * Ours: where the light is that every {@code light()} shadow of text and pictures is cast away from, as an angle
     * counterclockwise from the right, Photoshop's Global Light. Inherited, animated, initially {@code 120deg}.
     *
     * <pre>{@code
     * .card { light-angle: 120deg; }
     * .card text { text-shadow: light(4px) 2px black; }     // falls to the lower right
     * }</pre>
     */
    public static final StyleProperty<Float> LIGHT_ANGLE = create(new StyleProperty<>("light-angle", Float.class,
            CgEffect.LIGHT_ANGLE, raw -> new StyleValue<Float>(raw) {
        @Override
        protected Float doCompute(String value) {
            return CssAngle.parseDegrees(value);
        }
    })).setInheritable(true).setAllowTransition(true).setInterpolator((from, to, t) -> from + (to - from) * t)
            .setWriter(degrees -> plainNumber(degrees) + "deg");
    // `normal | <number>`, matching CSS — the font's own line box, or a unitless multiple of
    // font-size. Inheritable alongside the other text properties, so a theme sets it once on a root.
    //
    // The default is `normal` (Float.NaN — see LineHeightValue), which is CSS's real initial value and
    // means ascender + descender + lineGap as the font declares them. It replaced a 1.2 convention
    // that was a derivation of nothing. TextField.paintOverlay is the ONLY place the sentinel becomes
    // pixels, deliberately — resolving it here or in GeneralGroup would drag CgFontFamily into cascade
    // resolution, which a dedicated server runs with no CrystalGraphics on the classpath at all.
    //
    // NaN rather than a union value type so the property stays a Float: Float already has a codec, so
    // inline line-height still crosses the wire. A union type would return null from
    // StyleValueCodecs.forProperty and make InlineStyleCodec throw. AutoFloatProperty established the
    // same idiom for `flex`/`aspect-ratio`.
    //
    // Consumed by TextField for vertical centring. It does NOT size the caret or the selection band —
    // those come from ascender + descender, excluding the lineGap that is leading between lines and
    // has no business inside a text cursor. UIText ignores this and always measures from the font,
    // which `normal` now agrees with by default.
    public static final StyleProperty<Float> LINE_HEIGHT =
            create(new LineHeightProperty("line-height", LineHeightValue.NORMAL)).setInheritable(true)
                    // THE KEYWORD, not the sentinel: the default writer spelled `normal` as NaN, which no sheet
                    // parses, and an editor adding the property at its initial value wrote exactly that.
                    .setWriter(value -> LineHeightValue.isNormal((Float) value) ? "normal"
                            : (Float) value < 0f ? StylePropertyRegistry.plainNumber(-(Float) value) + "px"
                            : StylePropertyRegistry.plainNumber((Float) value));
    /** {@code 1.5} rather than {@code 1.5f}'s {@code 1.5}, and {@code 2} rather than {@code 2.0}. */
    static String plainNumber(float value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    /** The caret's width. Ours: browsers derive it and expose only {@code caret-color}. Inherited. */
    public static final StyleProperty<Float> CARET_WIDTH = create("caret-width", 1f).setInheritable(true);
    /** {@code caret-color: auto}: the text colour, as {@code currentcolor} is, but nothing blends with it. */
    private static final StyleColor CARET_AUTO = new StyleColor(0, 0, 0, 0, 1);
    /**
     * CSS {@code caret-color}, initially {@code currentcolor}. It matters where the TEXT is recoloured to say
     * something about itself: a search box reds its query when nothing matches, and a red caret would say
     * the caret is wrong.
     */
    public static final StyleProperty<StyleColor> CARET_COLOR =
             create(new StyleColorProperty("caret-color", CARET_AUTO)).setInheritable(true)
                     .parsing(parser -> raw -> raw.trim().equalsIgnoreCase("auto")
                             ? StyleValue.of(raw, CARET_AUTO) : parser.parse(raw))
                     .setInterpolator((from, to, t) -> from == CARET_AUTO || to == CARET_AUTO
                             ? t < 0.5f ? from : to : StyleColor.lerp(from, to, t));

    // CSS spells this `::selection { background-color }`; there are no pseudo-elements here, so it is
    // a plain inheritable property instead. Fill only — text inside a selection keeps its `color`.
    //
    // Must be `create(new ColorProperty(...))`: the create(String, int) overload would bind this int
    // literal to IntProperty and silently give a non-interpolating, non-colour-parsing property.
    public static final StyleProperty<Integer> SELECTION_COLOR =
            create(new ColorProperty("selection-color", 0x803C8527)).setInheritable(true);
    // A paint-time nudge of the glyphs inside whatever box layout already gave them. Not CSS — CSS
    // has no equivalent, and deliberately so, because the web solves this by choosing webfonts with
    // sane vertical metrics.
    //
    // Needed here because a UI theme does NOT get to choose its font: a pixel font shipped with a
    // resource pack declares whatever ascender/descender/lineGap its author felt like, and those are
    // routinely lopsided. Vertical centring centres the font's LINE BOX, so a font carrying (say) 1px
    // of space above the ink and 3px below renders every centred label 1px high — in every widget at
    // once, since they all centre the same way. Padding can't fix it: padding moves the box, and the
    // box is what is already correct.
    //
    // Layout-free by design, exactly like `outline`: it moves pixels, never geometry, so a nudge can
    // never reflow a widget or change what a click hits. Inheritable, so a theme writes it once on
    // `*` (or on a widget root, reaching that widget's internal label) rather than per label.
    //
    // Written as `text-offset: x [y]`; the two axes are not written by name.
    public static final StyleProperty<LengthPercent> TEXT_OFFSET_X =
            create(new LengthPercentProperty("text-offset-x", LengthPercent.ZERO)).setInheritable(true)
                    .setAuthoredThrough("text-offset");
    public static final StyleProperty<LengthPercent> TEXT_OFFSET_Y =
            create(new LengthPercentProperty("text-offset-y", LengthPercent.ZERO)).setInheritable(true)
                    .setAuthoredThrough("text-offset");
    /** {@code auto} or a number; a number makes the box a stacking context. @see ZIndex */
    public static final StyleProperty<ZIndex> Z_INDEX = create(new ZIndexProperty("z-index"));
    /**
     * CSS's: how the element, as one picture, blends with what is drawn under it in its stacking context. Anything but
     * {@code normal} makes the box a stacking context. Ours adds Photoshop's modes. @see PaintBlend
     */
    public static final StyleProperty<PaintBlend> MIX_BLEND_MODE =
            create("mix-blend-mode", PaintBlend.class, PaintBlend.NORMAL).setWriter(PaintBlend::css);
    /**
     * CSS's: how each {@code background-image} layer blends with the layers under it and the {@code background-color},
     * never with what is behind the element. A list lines up with the images, the first with the top one. @see PaintBlend
     */
    public static final StyleProperty<PaintBlendList> BACKGROUND_BLEND_MODE =
            create("background-blend-mode", PaintBlendList.class, PaintBlendList.NORMAL, PaintBlendList.Value::new)
                    .setWriter(PaintBlendList::css);
    /** {@code isolate} makes the box a stacking context and does nothing else. */
    public static final StyleProperty<Isolation> ISOLATION = create("isolation", Isolation.class, Isolation.AUTO);
    /**
     * What a compositor may change on the box between frames its document draws: {@code transform} records it under a
     * spatial node of its own, and that, {@code opacity} or {@code filter} makes it a stacking context. @see WillChange
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final StyleProperty<Set<WillChange>> WILL_CHANGE =
            create("will-change", (Class) Set.class, Collections.emptySet(), WillChangeValue::new)
                    .setWriter(value -> {
                        Set<?> changes = (Set<?>) value;
                        if (changes.isEmpty()) return "auto";
                        StringBuilder out = new StringBuilder();
                        for (Object change : changes) {
                            if (out.length() > 0) out.append(", ");
                            out.append(((Enum<?>) change).name().toLowerCase(Locale.ROOT).replace('_', '-'));
                        }
                        return out.toString();
                    });
    // CSS `overflow-x`: whether clipping happens at all. The clip *mechanism* (scissor vs mask) is auto-detected from
    // the element's resolved shape — see UIElement#resolveOverflowClip(). Replaces the old
    // `clip: none|scissor|mask` property, which let authors pick the mechanism directly.
    //
    // Lives in the visual group but ALSO feeds layout, exactly as in CSS: a non-visible overflow
    // zeroes an item's automatic minimum size, which is what allows a flex item to shrink below its
    // own content. Without this listener `overflow: hidden` was purely cosmetic and oversized content
    // still forced every ancestor wider, leaving callers to write `min-width: 0` by hand.
    public static final StyleProperty<Overflow> OVERFLOW_X = create("overflow-x", Overflow.class, Overflow.VISIBLE);
    /** CSS {@code overflow-y}; a sheet writes both axes as {@code overflow: x [y]}. @see #OVERFLOW_X */
    public static final StyleProperty<Overflow> OVERFLOW_Y = create("overflow-y", Overflow.class, Overflow.VISIBLE);
            // NULL IS A LEGAL RESOLVED VALUE and means "no candidate at any origin" -- notifyListeners
            // declares newVal @Nullable, LayoutProperties.createSetter falls back to initialValue for
            // exactly this, and this listener was the one place in the engine that did not. It is reached
            // by REMOVING A CLASS that was the property's only source: the rematch withdraws the sheet's
            // candidate, nothing else answers, and the raw null went straight into toTaffyOverflow's
            // switch -- NullPointerException out of resolveTouched, from inside calculateStyle, so it
            // takes the frame loop down rather than the element. Found when a taskbar entry stopped being
            // `animating` and no other rule mentioned overflow.

    /** Our CSS-facing set onto Taffy's smaller layout-facing one — the entire cost of keeping our own
     * enum. {@code AUTO} collapses to {@code HIDDEN} rather than {@code SCROLL} because Taffy reserves
     * a scrollbar gutter only for {@code SCROLL}, and our scrollbars overlay the content instead of
     * displacing it. */
    public static dev.vfyjxf.taffy.style.Overflow toTaffyOverflow(Overflow overflow) {
        return switch (overflow) {
            case VISIBLE -> dev.vfyjxf.taffy.style.Overflow.VISIBLE;
            case CLIP -> dev.vfyjxf.taffy.style.Overflow.CLIP;
            case HIDDEN, AUTO -> dev.vfyjxf.taffy.style.Overflow.HIDDEN;
            case SCROLL -> dev.vfyjxf.taffy.style.Overflow.SCROLL;
        };
    }
    /**
     * CSS {@code resize} (CSS UI 4) — user drag-to-resize.
     *
     * <p>Ambient on any element, exactly like {@code overflow} makes any element a scroll container.
     * The listener adds or removes the {@code resizer}, so the capability is
     * driven entirely by the cascade rather than by constructing a widget.</p>
     *
     * <p><b>Not restricted to scroll containers</b>, unlike the spec — see {@link Resize} for why that
     * restriction is a browser rendering artifact rather than a semantic rule.</p>
     */
    public static final StyleProperty<Resize> RESIZE = create("resize", Resize.class, Resize.NONE);

    /**
     * CSS {@code cursor} (CSS UI 4). <b>Inherited</b>, initial {@code auto}, exactly as the spec says --
     * so a container can set one for its whole subtree and a resize handle can override just itself.
     *
     * <p>No listener: nothing changes when the value changes. The cursor is resolved from whatever the
     * pointer is currently over, which {@code UIInputHandler} already tracks per frame -- reacting to
     * the property itself would fire for elements nowhere near the pointer.</p>
     */
    public static final StyleProperty<Cursor> CURSOR =
            create("cursor", Cursor.class, Cursor.AUTO).setInheritable(true);

    /** The pictures {@code cursor} was written with, before its keyword. */
    public static final StyleProperty<CursorImages> CURSOR_IMAGE =
            create("cursor-image", CursorImages.class, CursorImages.NONE, CursorImages.Value::new)
                    .setWriter(CursorImages::write)
                    .setInheritable(true)
                    .setAuthoredThrough("cursor");

    /**
     * CSS {@code font-weight}. Inherited, initial {@code normal}. @see FontWeight
     *
     * <p><b>This one actually inherits</b>, which {@code font-size} beside it does not — and the
     * difference is worth stating because it looks like an inconsistency. Inheritance applies only where
     * there is no candidate at any origin, and {@code base/reset.css} opens with {@code * { font-size: 20px }},
     * which puts a candidate on every element in the tree. Nothing writes a universal {@code font-weight},
     * so a rule on a wrapper does reach the label inside it.</p>
     *
     * <p><b>Consumed by {@code UIText} only.</b> {@code TextField} and {@code TextEditor} draw through
     * {@code CgTextDraw.text(String)} with a bare family rather than a styled paragraph, and
     * synthesis lives on the span path — so this resolves on them and paints nothing. Stated here rather
     * than left to be discovered, since a property that cascades correctly and does not draw is the
     * hardest kind of gap to find.</p>
     */
    public static final StyleProperty<FontWeight> FONT_WEIGHT =
            create("font-weight", FontWeight.class, FontWeight.NORMAL, FontWeightValue::new)
                    .setInheritable(true)
                    // THE CSS KEYWORD, not the constant. A custom parser means this is not an
                    // EnumProperty, so it had that class's default writer -- String.valueOf -- and
                    // answered BOLD. The parser reads it back, so nothing failed; what it produced was a
                    // row reading "BOLD" and a dropdown of lowercase options that matched none of them.
                    .setWriter(FontWeight::css)
                    .setAllowTransition(true).setInterpolator(FontWeight::interpolate);
    /**
     * CSS {@code font-style}. Inherited, initial {@code normal}. @see FontStyle
     *
     * <p>Same consumer boundary as {@link #FONT_WEIGHT}: {@code UIText} draws it, the two editable
     * widgets do not.</p>
     */
    public static final StyleProperty<FontStyle> FONT_STYLE =
            create("font-style", FontStyle.class, FontStyle.NORMAL, FontStyleValue::new).setInheritable(true)
                    .setWriter(FontStyle::css)
                    .setAllowTransition(true).setInterpolator(FontStyle::interpolate);

    /** CSS {@code text-align} (CSS Text 3). Inherited, initial {@code left}. @see TextAlign */
    public static final StyleProperty<TextAlign> TEXT_ALIGN =
            create("text-align", TextAlign.class, TextAlign.START).setInheritable(true);
    /** CSS {@code white-space}, wrapping half only. Inherited, initial {@code normal}. @see WhiteSpace */
    public static final StyleProperty<WhiteSpace> WHITE_SPACE =
            create("white-space", WhiteSpace.class, WhiteSpace.NORMAL).setInheritable(true);
    /**
     * CSS Fill and Stroke 3's {@code stroke-color}: a colour per stroke layer, the first on top. Inherited, initially
     * {@code transparent}. Text strokes its glyphs with them; an element that draws lines (a scene marker) takes the
     * first. {@code stroke} is the shorthand. @see StrokeColorList
     */
    public static final StyleProperty<StrokeColorList> STROKE_COLOR =
            create("stroke-color", StrokeColorList.class, StrokeColorList.TRANSPARENT, StrokeColorList.Value::new)
                    .setInheritable(true).setWriter(StrokeColorList::css)
                    .setAllowTransition(true).setInterpolator(StrokeColorList::interpolate);
    /** CSS Fill and Stroke 3's {@code stroke-image}: a stroke layer's image, over its colour. Inherited. */
    public static final StyleProperty<CgUiImage> STROKE_IMAGE =
            create(new PaintImageProperty("stroke-image")).setInheritable(true);
    /**
     * CSS Fill and Stroke 3's {@code stroke-width}: a width per stroke layer, repeated; a scene marker's line takes the
     * first. Inherited, initially 1px; a percentage is of the font size. @see StrokeWidthList
     */
    public static final StyleProperty<StrokeWidthList> STROKE_WIDTH =
            create("stroke-width", StrokeWidthList.class, StrokeWidthList.ONE, StrokeWidthList.Value::new)
                    .setInheritable(true).setWriter(StrokeWidthList::css)
                    .setAllowTransition(true).setInterpolator(StrokeWidthList::interpolate);
    /** CSS Fill and Stroke 3's {@code stroke-linejoin}, for text's strokes. Inherited. @see StrokeLinejoin */
    public static final StyleProperty<StrokeLinejoin> STROKE_LINEJOIN =
            create("stroke-linejoin", StrokeLinejoin.class, StrokeLinejoin.MITER).setInheritable(true);
    /** CSS Fill and Stroke 3's {@code stroke-break}: what a stroke's gradient spans. Inherited. @see PaintBreak */
    public static final StyleProperty<PaintBreak> STROKE_BREAK =
            create("stroke-break", PaintBreak.class, PaintBreak.BOUNDING_BOX).setInheritable(true);
    /** CSS Fill and Stroke 3's {@code stroke-opacity}: every stroke layer's own opacity, 0 to 1. Inherited. */
    public static final StyleProperty<Float> STROKE_OPACITY = create("stroke-opacity", 1f).setRange(0f, 1f)
            .setInheritable(true).parsing(CssNumbers::alpha);
    /** {@code stroke-blend-mode}, ours: a blend for each stroke layer. Inherited. @see PaintBlendList */
    public static final StyleProperty<PaintBlendList> STROKE_BLEND_MODE =
            create("stroke-blend-mode", PaintBlendList.class, PaintBlendList.NORMAL, PaintBlendList.Value::new)
                    .setInheritable(true).setWriter(PaintBlendList::css);
    /**
     * CSS Fill and Stroke 3's {@code fill-color}: the glyphs' own colour, under any {@code fill-image}. Inherited,
     * initially {@code currentcolor}; {@code transparent} draws no colour layer at all, so with a stroke it is hollow
     * text.
     */
    public static final StyleProperty<StyleColor> FILL_COLOR =
             create(new StyleColorProperty("fill-color", StyleColor.CURRENT)).setInheritable(true);
    /** CSS Fill and Stroke 3's {@code fill-image}, layers over {@code fill-color}. Inherited. @see PaintImageProperty */
    public static final StyleProperty<CgUiImage> FILL_IMAGE =
            create(new PaintImageProperty("fill-image")).setInheritable(true);
    /** CSS Fill and Stroke 3's {@code fill-break}: what a fill's gradient spans. Inherited. @see PaintBreak */
    public static final StyleProperty<PaintBreak> FILL_BREAK =
            create("fill-break", PaintBreak.class, PaintBreak.BOUNDING_BOX).setInheritable(true);
    /** CSS Fill and Stroke 3's {@code fill-opacity}: every fill layer's own opacity, 0 to 1. Inherited. */
    public static final StyleProperty<Float> FILL_OPACITY = create("fill-opacity", 1f).setRange(0f, 1f)
            .setInheritable(true).parsing(CssNumbers::alpha);
    /** {@code fill-blend-mode}, ours: a blend for each {@code fill-image} layer. Inherited. @see PaintBlendList */
    public static final StyleProperty<PaintBlendList> FILL_BLEND_MODE =
            create("fill-blend-mode", PaintBlendList.class, PaintBlendList.NORMAL, PaintBlendList.Value::new)
                    .setInheritable(true).setWriter(PaintBlendList::css);
    /**
     * CSS {@code paint-order}: SVG's keywords, and ours for the shadows and single layers. Inherited. @see PaintOrder
     *
     * <p><b>Initially {@code normal}, as CSS has it.</b> Defaulting to {@code stroke} was tried, to
     * hide the median's junction errors under the fill -- and it DELETES {@code stroke-align: inset},
     * whose ring lies entirely inside the glyph and is therefore covered in full rather than in part.
     * A default that silently disables another property is not worth the artifact it hides; the
     * artifact is in the generated field itself, and no paint order hides it honestly.</p>
     */
    public static final StyleProperty<PaintOrder> PAINT_ORDER =
            create("paint-order", PaintOrder.class, PaintOrder.NORMAL, PaintOrder.Value::new)
                    .setInheritable(true).setWriter(PaintOrder::css);
    /** Which side of the outline a stroke's width is spent on. Inherited. @see StrokeAlign */
    public static final StyleProperty<StrokeAlign> STROKE_ALIGN =
            create("stroke-align", StrokeAlign.class, StrokeAlign.CENTER).setInheritable(true);
    /**
     * Whether glyphs are drawn from a bitmap rastered at their size or from a distance field; {@code auto} picks by
     * size. Inherited.
     *
     * <pre>{@code
     * .emoji-cell { font-size: 50px; text-raster: bitmap; }   // many glyphs, one size
     * .score:hover { transform: scale(2); text-raster: msdf; }  // text that grows
     * }</pre>
     *
     * <p>{@code bitmap} is a request: a stroke, a skew or a rotation still draws from the field.</p>
     */
    public static final StyleProperty<CgTextStyle.Raster> TEXT_RASTER =
            create("text-raster", CgTextStyle.Raster.class, CgTextStyle.Raster.AUTO).setInheritable(true);
    /**
     * CSS {@code font-palette}: {@code normal}, {@code light}, {@code dark}, or the name of an
     * {@code @font-palette-values} rule. Inherited. @see com.crystalgui.style.sheet.FontPalettes
     */
    public static final StyleProperty<String> FONT_PALETTE =
            create("font-palette", String.class, "normal", raw -> StyleValue.of(raw, paletteName(raw))).setInheritable(true)
                    .setAllowTransition(true).setInterpolator(StylePropertyRegistry::blendPalettes);

    /** As {@code palette-mix()}, held to its ends. In tenths of a percent, so an animation reads a bounded set. */
    private static String blendPalettes(String from, String to, float t) {
        int share = Math.round(t * 1000f);
        if (share <= 0 || from.equals(to)) return from;
        if (share >= 1000) return to;
        return "palette-mix(in oklab, " + from + ", " + to + " " + plainNumber(share / 10f) + "%)";
    }

    private static String paletteName(String raw) {
        String text = raw.trim();
        if (!FontPalettes.isValue(text)) return null;
        // Keywords are kept lowercase, as resolving compares them
        String word = text.toLowerCase(Locale.ROOT);
        return word.equals("normal") || word.equals("light") || word.equals("dark") ? word : text;
    }
    /** CSS {@code font-kerning}, {@code font-feature-settings} and the {@code font-variant-*} features. Inherited. */
    public static final StyleProperty<FontFeatures>
            FONT_KERNING = features("font-kerning", FontFeatures.AUTO, FontFeatures::kerning),
            FONT_FEATURE_SETTINGS = features("font-feature-settings", FontFeatures.NORMAL, FontFeatures::settings),
            FONT_VARIANT_LIGATURES = features("font-variant-ligatures", FontFeatures.NORMAL, FontFeatures::ligatures),
            FONT_VARIANT_CAPS = features("font-variant-caps", FontFeatures.NORMAL, FontFeatures::caps),
            FONT_VARIANT_NUMERIC = features("font-variant-numeric", FontFeatures.NORMAL, FontFeatures::numeric),
            FONT_VARIANT_EAST_ASIAN = features("font-variant-east-asian", FontFeatures.NORMAL, FontFeatures::eastAsian),
            FONT_VARIANT_POSITION = features("font-variant-position", FontFeatures.NORMAL, FontFeatures::position);
    /** CSS {@code font-variation-settings}. Inherited. */
    public static final StyleProperty<FontVariations> FONT_VARIATION_SETTINGS =
            create("font-variation-settings", FontVariations.class, FontVariations.NORMAL,
                    raw -> StyleValue.of(raw, FontVariations.parse(raw))).setInheritable(true)
                    .setWriter(FontVariations::toString)
                    .setAllowTransition(true).setInterpolator(FontVariations::interpolate);
    /** CSS {@code font-width}, a percentage of the normal width. Inherited. */
    public static final StyleProperty<Float> FONT_WIDTH =
            create("font-width", Float.class, 100f, raw -> StyleValue.of(raw, FontWidth.parse(raw)))
                    .setInheritable(true).setWriter(width -> plainNumber(width) + "%")
                    .setAllowTransition(true).setInterpolator((from, to, t) -> Math.max(0f, from + (to - from) * t));
    public static final StyleProperty<FontOpticalSizing> FONT_OPTICAL_SIZING =
            create("font-optical-sizing", FontOpticalSizing.class, FontOpticalSizing.AUTO).setInheritable(true);
    public static final StyleProperty<FontSynthesis>
            FONT_SYNTHESIS_WEIGHT = synthesis("font-synthesis-weight"),
            FONT_SYNTHESIS_STYLE = synthesis("font-synthesis-style"),
            FONT_SYNTHESIS_SMALL_CAPS = synthesis("font-synthesis-small-caps"),
            FONT_SYNTHESIS_POSITION = synthesis("font-synthesis-position");

    public static final StyleProperty<FontAlternates> FONT_VARIANT_ALTERNATES =
            create("font-variant-alternates", FontAlternates.class, FontAlternates.NORMAL,
                    raw -> StyleValue.of(raw, FontAlternates.parse(raw))).setInheritable(true)
                    .setWriter(FontAlternates::toString);
    public static final StyleProperty<FontSizeAdjust> FONT_SIZE_ADJUST =
            create("font-size-adjust", FontSizeAdjust.class, FontSizeAdjust.NONE,
                    raw -> StyleValue.of(raw, FontSizeAdjust.parse(raw))).setInheritable(true)
                    .setWriter(FontSizeAdjust::toString).setAllowTransition(true)
                    .setInterpolator(FontSizeAdjust::interpolate);
    /** CSS {@code font-language-override}: an OpenType language tag, or {@code normal}. Inherited. */
    public static final StyleProperty<String> FONT_LANGUAGE_OVERRIDE =
            create("font-language-override", String.class, "normal",
                    raw -> StyleValue.of(raw, languageTag(raw))).setInheritable(true)
                    .setWriter(tag -> tag.equals("normal") ? tag : "\"" + tag + "\"");
    /** CSS {@code vertical-align}: a table cell's content, or text off its baseline. */
    public static final StyleProperty<VerticalAlign> VERTICAL_ALIGN =
            create("vertical-align", VerticalAlign.class, VerticalAlign.BASELINE,
                    raw -> new FontRelativeValue<>(raw, VerticalAlign::parse)).setWriter(VerticalAlign::toString)
                    .setAllowTransition(true).setInterpolator(VerticalAlign::interpolate);
    public static final StyleProperty<TextBoxTrim> TEXT_BOX_TRIM =
            create("text-box-trim", TextBoxTrim.class, TextBoxTrim.NONE);
    public static final StyleProperty<TextBoxEdge> TEXT_BOX_EDGE =
            create("text-box-edge", TextBoxEdge.class, TextBoxEdge.AUTO,
                    raw -> StyleValue.of(raw, TextBoxEdge.parse(raw))).setInheritable(true)
                    .setWriter(TextBoxEdge::toString);

    /** {@code none}, or names separated by spaces; null when a word cannot name a container. */
    private static String containerNames(String text) {
        if (text.equalsIgnoreCase("none")) return "none";
        for (String name : CssParsingUtil.splitTopLevelSpaces(text)) {
            if (!CssTokenizer.NAME.matcher(name).matches() || CssTokenizer.isReserved(name)
                    || name.matches("(?i)none|and|or|not")) return null;
        }
        return text.isEmpty() ? null : text;
    }

    private static String languageTag(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("normal")) return "normal";
        boolean quoted = text.length() > 2 && (text.startsWith("\"") && text.endsWith("\"")
                || text.startsWith("'") && text.endsWith("'"));
        if (!quoted) return null;
        String tag = text.substring(1, text.length() - 1);
        return tag.matches("[\\x20-\\x7e]{1,4}") && !tag.isBlank() ? tag : null;
    }

    private static StyleProperty<FontFeatures> features(String name, FontFeatures initial,
                                                        Function<String, FontFeatures> parse) {
        return create(name, FontFeatures.class, initial, raw -> StyleValue.of(raw, parse.apply(raw)))
                .setInheritable(true).setWriter(FontFeatures::toString);
    }

    private static StyleProperty<FontSynthesis> synthesis(String name) {
        StyleProperty<FontSynthesis> property = create(name, FontSynthesis.class, FontSynthesis.AUTO).setInheritable(true);
        return name.endsWith("-style") ? property : property.refusing(raw -> raw.trim().equalsIgnoreCase("oblique-only"));
    }

    /** CSS {@code font-variant-emoji}: {@code normal}, {@code text}, {@code emoji} or {@code unicode}. Inherited. */
    public static final StyleProperty<CgFontVariantEmoji> FONT_VARIANT_EMOJI =
            create("font-variant-emoji", CgFontVariantEmoji.class, CgFontVariantEmoji.NORMAL).setInheritable(true);
    /** CSS {@code text-overflow} (CSS UI 4). <b>Not</b> inherited, per spec -- truncation belongs to the
     * box that clips, not to the text flowing through it. @see TextOverflow */
    public static final StyleProperty<TextOverflow> TEXT_OVERFLOW =
            create("text-overflow", TextOverflow.class, TextOverflow.CLIP, raw -> StyleValue.of(raw, TextOverflow.parse(raw)))
                    .setWriter(TextOverflow::toString);
    /**
     * CSS {@code text-decoration-line}, initially empty. Not inherited: {@code UIText} draws its own and every ancestor's,
     * as the web draws a decoration across its element's text.
     *
     * <p>The longhand rather than the {@code text-decoration} shorthand — see
     * {@link TextDecorationLine} for why the other three components are deliberately not offered.</p>
     *
     * <p>Drawn by {@code UIText}, on its own text and through {@code ::highlight()} on a range of it.
     * Text fields and the code editor don't draw it.</p>
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final StyleProperty<Set<TextDecorationLine>> TEXT_DECORATION_LINE =
            create("text-decoration-line", (Class) Set.class, Collections.emptySet(),
                    TextDecorationLineValue::new)
                    // SPACE-SEPARATED KEYWORDS, and `none` for the empty set -- the parser reads the
                    // empty string as the empty set too, but an empty declaration is not something to
                    // write into a stylesheet or onto a clipboard.
                    .setWriter(value -> {
                        // RAW, because the declaration casts Set.class to keep the generics quiet --
                        // so the writer sees the erased type and has to say what it knows.
                        Set<?> lines = (Set<?>) value;
                        if (lines.isEmpty()) return "none";
                        StringBuilder out = new StringBuilder();
                        for (Object line : lines) {
                            if (out.length() > 0) out.append(' ');
                            out.append(((Enum<?>) line).name().toLowerCase(Locale.ROOT).replace('_', '-'));
                        }
                        return out.toString();
                    });

    /**
     * CSS {@code text-decoration-color}, initially {@code currentcolor}.
     *
     * <p>The case that wanted it is a file the compiler has rejected. Recolouring the <b>name</b> is what
     * both references use for version control, so a red filename in a project tree reads as "untracked",
     * not "broken" — the mark has to be a rule under the name rather than the name itself.</p>
     *
     * <p>Not inherited. A rule on a row still reaches the label inside it: the row decorates that text, in its own
     * colour.</p>
     */
    public static final StyleProperty<StyleColor> TEXT_DECORATION_COLOR =
             create(new StyleColorProperty("text-decoration-color", StyleColor.CURRENT));

    // CSS `scroll-behavior`. Purely a paint/animation concern, so no Taffy listener.
    public static final StyleProperty<ScrollBehavior> SCROLL_BEHAVIOR =
            create("scroll-behavior", ScrollBehavior.class, ScrollBehavior.AUTO);
    /** CSS {@code user-select}. Inherited, so {@code auto} means what is around says. @see UserSelect */
    public static final StyleProperty<UserSelect> USER_SELECT =
            create("user-select", UserSelect.class, UserSelect.AUTO).setInheritable(true);
    // CSS `overscroll-behavior`: whether a scroll view at its end chains the wheel outward. Read by ScrollerView.
    // `overscroll-behavior` sets the two. `chain` is CSS's newer word for `auto`.
    public static final StyleProperty<OverscrollBehavior> OVERSCROLL_BEHAVIOR_X =
            create("overscroll-behavior-x", OverscrollBehavior.class, OverscrollBehavior.AUTO)
                    .parsing(StylePropertyRegistry::chaining);
    public static final StyleProperty<OverscrollBehavior> OVERSCROLL_BEHAVIOR_Y =
            create("overscroll-behavior-y", OverscrollBehavior.class, OverscrollBehavior.AUTO)
                    .parsing(StylePropertyRegistry::chaining);
    /** Seconds for a smooth scroll to substantially settle. CSS has no knob for this; browsers hard-code
     * their own curve, and this is ours — exposed so a theme can tune the feel. */
    public static final StyleProperty<Float> SCROLL_DURATION = create(FloatProperty.time("scroll-duration", 0.18f));
    /**
     * Seconds of hovering before a {@code Tooltip} appears.
     *
     * <p>A property rather than a constant in the widget, and the widget's own class doc called this
     * ahead of time: "a delay is a timing value, and timing values belong in the cascade rather than
     * hard-coded here". The same rule that keeps pixel sizes out of Java — and it is genuinely per-place,
     * not one number: a dense rail of icon-only buttons wants a shorter wait than a tab strip whose
     * labels already say most of it.</p>
     *
     * <p>Zero shows instantly, which is what every existing caller got before this existed. Not
     * transitionable: interpolating a delay while it is being waited out has no meaning.</p>
     */
    public static final StyleProperty<Float> TOOLTIP_DELAY =
            create(FloatProperty.time("tooltip-delay", 0f).setRange(0f, Float.MAX_VALUE)).setAllowTransition(false);
    /**
     * CSS {@code interest-delay-start} and {@code -end}, in seconds, on the element a tooltip is attached to: how long
     * the pointer rests on it before the tip shows, and how long the tip stays once the pointer leaves. NaN is
     * {@code normal}: the tooltip's own {@link #TOOLTIP_DELAY}, and gone at once.
     */
    public static final StyleProperty<Float> INTEREST_DELAY_START = create(interestDelay("interest-delay-start"));
    public static final StyleProperty<Float> INTEREST_DELAY_END = create(interestDelay("interest-delay-end"));

    private static StyleProperty<Float> interestDelay(String name) {
        return new StyleProperty<>(name, Float.class, Float.NaN, raw -> {
            if (raw.trim().equalsIgnoreCase("normal")) return StyleValue.of(raw, Float.NaN);
            Float seconds = new TimeValue(raw).compute();
            return StyleValue.of(raw, seconds == null || seconds < 0f ? null : seconds);
        }).setWriter(seconds -> Float.isNaN(seconds) ? "normal" : plainNumber(seconds) + "s");
    }
    /**
     * Seconds an item view shows each alternative of what it holds (a tag, a recipe's choices) before the next, every
     * view in step, as JEI's slots cycle. A property, as {@link #TOOLTIP_DELAY} is: a timing value the sheet owns.
     */
    /**
     * CSS {@code object-fit} for what a game view shows: {@code none} is its natural size ({@code entityview}: as the
     * game's inventory draws its player, 30 units a block where the inventory puts it), the rest fit it to the box.
     */
    public static final StyleProperty<ObjectFit> OBJECT_FIT = create("object-fit", ObjectFit.class, ObjectFit.FILL);
    /** CSS {@code object-position}: where an {@code image}'s fitted picture sits, one of nine places. */
    public static final StyleProperty<DrawableAlign> OBJECT_POSITION =
            create("object-position", DrawableAlign.class, DrawableAlign.CENTER, DrawableAlign.Value::new)
                    .setWriter(DrawableAlign::write)
                    .setAllowTransition(true).setInterpolator(DrawableAlign::interpolate);

    public static final StyleProperty<Float> CYCLE_PERIOD =
            create(FloatProperty.time("cycle-period", 1f).setRange(0.05f, Float.MAX_VALUE)).setAllowTransition(false);
    /** CSS {@code mask-image}: the mask's image layers. {@code mask} is the shorthand over it and its geometry. */
    public static final StyleProperty<CgUiImage> MASK_IMAGE = create(new ImageProperty("mask-image"));
    /** CSS {@code mask-composite}: how each mask layer combines with those below. @see MaskComposite */
    public static final StyleProperty<MaskComposite> MASK_COMPOSITE =
            create("mask-composite", MaskComposite.class, MaskComposite.ADD, MaskComposite.Value::new)
                    .setWriter(MaskComposite::css);
    /** What of a box and its subtree is drawn: {@code none} or {@code inset(...)}. @see ClipPath */
    public static final StyleProperty<ClipPath> CLIP_PATH = create(new ClipPathProperty("clip-path"));
    /** An outline in place of the rectangle. @see BorderShape */
    public static final StyleProperty<BorderShape> BORDER_SHAPE = create(new BorderShapeProperty("border-shape"));
    // Geometry longhands for the `mask` layer, exactly mirroring the `overlay-*` trio above (same
    // types, same defaults, same CgUiImagePainter.fit path). Defaults reproduce the previous
    // behaviour — the mask stretched to the full border box — so this changes nothing until a
    // stylesheet opts in. Like the overlay set, deliberately NOT transition-enabled: enums don't
    // interpolate.
    public static final StyleProperty<LayerList<BoxOrigin>> MASK_ORIGIN = create(LayerList.property("mask-origin",
            BoxOrigin.BORDER_BOX, raw -> StyleValue.of(raw, box(svgBox(raw))), StylePropertyRegistry::keyword));
    /** CSS {@code mask-clip}. @see MaskClip */
    /** CSS {@code overflow-clip-margin}. @see OverflowClipMargin */
    public static final StyleProperty<OverflowClipMargin> OVERFLOW_CLIP_MARGIN = create("overflow-clip-margin",
            OverflowClipMargin.class, OverflowClipMargin.NONE, OverflowClipMarginValue::new);
    public static final StyleProperty<LayerList<MaskClip>> MASK_CLIP = create(LayerList.property("mask-clip",
            MaskClip.BORDER_BOX, raw -> EnumValue.of(MaskClip.class).parse(svgBox(raw)), StylePropertyRegistry::keyword));
    /** CSS {@code mask-mode}. @see MaskMode */
    public static final StyleProperty<LayerList<MaskMode>> MASK_MODE = create(
            keywords("mask-mode", MaskMode.class, MaskMode.MATCH_SOURCE));
    /** CSS {@code mask-border}: nine slices of an image as a mask, beside {@code mask-image}. */
    public static final StyleProperty<CgUiImage> MASK_BORDER_SOURCE =
            create(new ImageProperty("mask-border-source"));
    public static final StyleProperty<BorderImageSlice> MASK_BORDER_SLICE =
            create("mask-border-slice", BorderImageSlice.class, BorderImageSlice.parse("0"), BorderImageSlice.Value::new)
                    .setWriter(BorderImageSlice::write);
    public static final StyleProperty<BorderImageSides> MASK_BORDER_WIDTH =
            create("mask-border-width", BorderImageSides.class, BorderImageSides.parse("auto", false),
                    BorderImageSides.Width::new).setWriter(BorderImageSides::write);
    public static final StyleProperty<BorderImageSides> MASK_BORDER_OUTSET =
            create("mask-border-outset", BorderImageSides.class, BorderImageSides.OUTSET, BorderImageSides.Outset::new)
                    .setWriter(BorderImageSides::write);
    public static final StyleProperty<BorderImageRepeat> MASK_BORDER_REPEAT =
            create("mask-border-repeat", BorderImageRepeat.class, BorderImageRepeat.INITIAL,
                    BorderImageRepeat.Value::new).setWriter(BorderImageRepeat::write);
    public static final StyleProperty<MaskMode> MASK_BORDER_MODE =
            create("mask-border-mode", MaskMode.class, MaskMode.ALPHA);
    /** CSS {@code mask-size}, initially {@code auto}, as {@link #BACKGROUND_SIZE}. */
    public static final StyleProperty<LayerList<DrawableFit>> MASK_SIZE = create(
            LayerList.property("mask-size", DrawableFit.NONE, DrawableFit.Size::new, DrawableFit::write))
            .setAllowTransition(true).setInterpolator(LayerList.interpolating(DrawableFit::interpolate));
    public static final StyleProperty<LayerList<DrawableAlign>> MASK_POSITION = create(
            LayerList.property("mask-position", DrawableAlign.TOP_LEFT, DrawableAlign.Value::new, DrawableAlign::write))
            .setAllowTransition(true).setInterpolator(LayerList.interpolating(DrawableAlign::interpolate));
    /** CSS {@code mask-repeat}, initially {@code repeat}. */
    public static final StyleProperty<LayerList<BackgroundRepeat>> MASK_REPEAT = create(
            LayerList.property("mask-repeat", BackgroundRepeat.REPEAT, BackgroundRepeat.Value::new, String::valueOf));
    // Grows (or, when negative, shrinks) the resolved mask box on all four sides — same shape and
    // LengthPercent model as `outline-offset`. Unlike the enum longhands above this IS transitionable,
    // since a length interpolates: animating it opens/closes the reveal region smoothly.
    public static final StyleProperty<LengthPercent> MASK_OFFSET =
            create(new LengthPercentProperty("mask-offset", LengthPercent.ZERO));
    // Each side's colour, initially currentcolor; `border-color: <1-4 values>` sets them clockwise from the top.
    // Unity's inset text-field bevel (a darker top and left edge) is a side colour. The shader splits the
    // corners on the diagonal.
    public static final StyleProperty<StyleColor> BORDER_TOP_COLOR =
             create(new StyleColorProperty("border-top-color", StyleColor.CURRENT));
    public static final StyleProperty<StyleColor> BORDER_RIGHT_COLOR =
             create(new StyleColorProperty("border-right-color", StyleColor.CURRENT));
    public static final StyleProperty<StyleColor> BORDER_BOTTOM_COLOR =
             create(new StyleColorProperty("border-bottom-color", StyleColor.CURRENT));
    public static final StyleProperty<StyleColor> BORDER_LEFT_COLOR =
             create(new StyleColorProperty("border-left-color", StyleColor.CURRENT));
    // Each side's style, initially none; `none` and `hidden` make the side's width 0. @see BorderStyle
    public static final StyleProperty<BorderStyle> BORDER_TOP_STYLE =
            create("border-top-style", BorderStyle.class, BorderStyle.NONE);
    public static final StyleProperty<BorderStyle> BORDER_RIGHT_STYLE =
            create("border-right-style", BorderStyle.class, BorderStyle.NONE);
    public static final StyleProperty<BorderStyle> BORDER_BOTTOM_STYLE =
            create("border-bottom-style", BorderStyle.class, BorderStyle.NONE);
    public static final StyleProperty<BorderStyle> BORDER_LEFT_STYLE =
            create("border-left-style", BorderStyle.class, BorderStyle.NONE);
    // A third drawable layer, drawn last (above `overlay`) and — unlike `border-width`, which feeds
    // Taffy — completely layout-free. That's exactly why CSS has `outline`: it's the standard way to
    // mark focus without resizing the element. Also frees `overlay` to stay a widget's own
    // decoration (e.g. a checkbox's check mark) instead of being fought over for focus rings.

    // CSS border-image: drawn over the background in place of the border once it loads
    public static final StyleProperty<CgUiImage> BORDER_IMAGE_SOURCE =
            create(new ImageProperty("border-image-source"))
                    .refusing(raw -> CssParsingUtil.splitTopLevelCommas(raw).size() > 1);
    public static final StyleProperty<BorderImageSlice> BORDER_IMAGE_SLICE =
            create("border-image-slice", BorderImageSlice.class, BorderImageSlice.INITIAL, BorderImageSlice.Value::new)
                    .setWriter(BorderImageSlice::write).setAllowTransition(true)
                    .setInterpolator(BorderImageSlice::interpolate);
    public static final StyleProperty<BorderImageSides> BORDER_IMAGE_WIDTH =
            create("border-image-width", BorderImageSides.class, BorderImageSides.WIDTH, BorderImageSides.Width::new)
                    .setWriter(BorderImageSides::write).setAllowTransition(true)
                    .setInterpolator(BorderImageSides::interpolate);
    public static final StyleProperty<BorderImageSides> BORDER_IMAGE_OUTSET =
            create("border-image-outset", BorderImageSides.class, BorderImageSides.OUTSET, BorderImageSides.Outset::new)
                    .setWriter(BorderImageSides::write).setAllowTransition(true)
                    .setInterpolator(BorderImageSides::interpolate);
    public static final StyleProperty<BorderImageRepeat> BORDER_IMAGE_REPEAT =
            create("border-image-repeat", BorderImageRepeat.class, BorderImageRepeat.INITIAL, BorderImageRepeat.Value::new)
                    .setWriter(BorderImageRepeat::write);
    // Ours: border-image's shape over the outline's area. `outline: <image>` sets the source; with no slice the
    // picture stretches whole. No outset: outline-offset moves the area.
    public static final StyleProperty<CgUiImage> OUTLINE_IMAGE_SOURCE =
            create(new ImageProperty("outline-image-source"));
    public static final StyleProperty<BorderImageSlice> OUTLINE_IMAGE_SLICE =
            create("outline-image-slice", BorderImageSlice.class, BorderImageSlice.NONE,
                    BorderImageSlice.OutlineValue::new).setWriter(BorderImageSlice::write);
    public static final StyleProperty<BorderImageSides> OUTLINE_IMAGE_WIDTH =
            create("outline-image-width", BorderImageSides.class, BorderImageSides.WIDTH, BorderImageSides.Width::new)
                    .setWriter(BorderImageSides::write);
    public static final StyleProperty<BorderImageRepeat> OUTLINE_IMAGE_REPEAT =
            create("outline-image-repeat", BorderImageRepeat.class, BorderImageRepeat.INITIAL,
                    BorderImageRepeat.Value::new).setWriter(BorderImageRepeat::write);
    // Positive expands the ring outward, negative insets it. Defaults to 0 (drawn exactly at the
    // border box) — both because that's what every LDLib2 `focus-overlay` does, and because an
    // outward ring is clipped by any ancestor with `overflow: hidden` (the scissor is real
    // GL_SCISSOR_TEST and survives into nested layer FBOs). LengthPercent, not a bare float, so
    // `2px` parses and so it can transition.
    //
    // PER-EDGE, unlike CSS, where `outline-offset` is one value. A sheet writes `outline-offset` with 1-4
    // values over these four, which are not written by name; CSS's one value is the 1-value form. Needed
    // because a 9-slice focus ring
    // has to hug a sprite whose own transparent padding is asymmetric — Ore's selected `tab-on` keeps
    // two empty texel rows at the top to make the tab sit raised, so a symmetric ring floats in that
    // band along one edge while hugging the other three.
    public static final StyleProperty<LengthPercent> OUTLINE_OFFSET_TOP =
            create(new LengthPercentProperty("outline-offset-top", LengthPercent.ZERO))
                    .refusing(CssRefusals.PERCENT)
                    .setAuthoredThrough("outline-offset");
    public static final StyleProperty<LengthPercent> OUTLINE_OFFSET_RIGHT =
            create(new LengthPercentProperty("outline-offset-right", LengthPercent.ZERO))
                    .refusing(CssRefusals.PERCENT)
                    .setAuthoredThrough("outline-offset");
    public static final StyleProperty<LengthPercent> OUTLINE_OFFSET_BOTTOM =
            create(new LengthPercentProperty("outline-offset-bottom", LengthPercent.ZERO))
                    .refusing(CssRefusals.PERCENT)
                    .setAuthoredThrough("outline-offset");
    public static final StyleProperty<LengthPercent> OUTLINE_OFFSET_LEFT =
            create(new LengthPercentProperty("outline-offset-left", LengthPercent.ZERO))
                    .refusing(CssRefusals.PERCENT)
                    .setAuthoredThrough("outline-offset");
    // Stroke form of the outline, drawn as an SDF ring that follows border-radius. Used only when
    // outline-image-source is none — same precedence CSS gives border-image over border.
    // LengthPercent, not Taffy's LengthPercentageAuto: like border-radius, this is a paint-time
    // quantity Taffy must never see (an outline is layout-free by definition).
    public static final StyleProperty<LengthPercent> OUTLINE_WIDTH =
            create(new LengthPercentProperty("outline-width", LengthPercent.px(3f)))
                    .refusing(CssRefusals.PERCENT);
    static {
        OUTLINE_WIDTH.refusing(CssRefusals.NEGATIVE).parsing(LineWidthKeywords::reading);
    }
    public static final StyleProperty<StyleColor> OUTLINE_COLOR =
             create(new StyleColorProperty("outline-color", StyleColor.CURRENT))
                     // `auto`, CSS's initial, is the text's colour here: there is no system focus-ring colour
                     .parsing(parser -> raw -> parser.parse(raw.trim().equalsIgnoreCase("auto") ? "currentcolor" : raw));
    /** CSS {@code outline-style}, initially {@code none}, which draws no stroke ring. @see OutlineStyle */
    public static final StyleProperty<OutlineStyle> OUTLINE_STYLE =
            create("outline-style", OutlineStyle.class, OutlineStyle.NONE);
    public static final StyleProperty<List<TransitionSpec>> TRANSITION =
            create("transition", List.of(), TransitionValue::new)
                    .setWriter(TransitionSpec::write);

    /** Each lays over that part of {@link #TRANSITION}; empty leaves it. @see TransitionLonghand */
    public static final StyleProperty<List<String>> TRANSITION_PROPERTY =
            transitionPart("transition-property", TransitionLonghand::isName, "all");
    public static final StyleProperty<List<String>> TRANSITION_DURATION =
            transitionPart("transition-duration", TransitionLonghand::isDuration, "0s");
    public static final StyleProperty<List<String>> TRANSITION_TIMING_FUNCTION =
            transitionPart("transition-timing-function", TransitionLonghand::isTimingFunction, "ease");
    public static final StyleProperty<List<String>> TRANSITION_DELAY =
            transitionPart("transition-delay", TransitionLonghand::isTime, "0s");

    /** {@code allow-discrete} lets a property that cannot be blended, such as {@code display}, flip at the halfway point. */
    public static final StyleProperty<List<String>> TRANSITION_BEHAVIOR =
            transitionPart("transition-behavior", TransitionLonghand::isBehavior, "normal");

    public static final StyleProperty<InterpolateSize> INTERPOLATE_SIZE =
            create("interpolate-size", InterpolateSize.class, InterpolateSize.NUMERIC_ONLY).setInheritable(true);

    /** {@code unset} is how an empty list, which leaves the shorthand's part, reads: the part's CSS initial. */
    private static StyleProperty<List<String>> transitionPart(String name, Predicate<String> accepts, String unset) {
        return create(name, List.<String>of(), raw -> new TransitionLonghand(raw, accepts))
                .setWriter(items -> items.isEmpty() ? unset : TransitionLonghand.write(items));
    }

    public static final StyleProperty<Float> LETTER_SPACING =
            create("letter-spacing", Float.class, 0f, LetterSpacingValue::new).setInheritable(true)
                    .setAllowTransition(true).setInterpolator((from, to, t) -> from + (to - from) * t)
                    .setWriter(px -> px == 0f ? "normal" : plainNumber(px) + "px");
    /** Read on {@code ::before} and {@code ::after} alone. @see GeneratedContent */
    public static final StyleProperty<GeneratedContent> CONTENT =
            create("content", GeneratedContent.class, GeneratedContent.NONE, GeneratedContent.Value::new)
                    .setWriter(GeneratedContent::toString);
    /** CSS counters. @see CounterChanges */
    public static final StyleProperty<CounterChanges> COUNTER_RESET = counter("counter-reset", 0);
    public static final StyleProperty<CounterChanges> COUNTER_INCREMENT = counter("counter-increment", 1);
    public static final StyleProperty<CounterChanges> COUNTER_SET = counter("counter-set", 0);
    public static final StyleProperty<Quotes> QUOTES =
            create("quotes", Quotes.class, Quotes.AUTO, Quotes.Value::new).setInheritable(true)
                    .setWriter(Quotes::toString);

    private static StyleProperty<CounterChanges> counter(String name, int unsaid) {
        return create(name, CounterChanges.class, CounterChanges.NONE, raw -> new CounterChanges.Value(raw, unsaid))
                .setWriter(CounterChanges::toString);
    }

    /** CSS {@code text-decoration-style}; not inherited, as its siblings are not. */
    public static final StyleProperty<CgDecorationStyle> TEXT_DECORATION_STYLE =
            create("text-decoration-style", CgDecorationStyle.class, CgDecorationStyle.SOLID);
    /** CSS scroll snapping. @see com.crystalgui.ui.box.ScrollSnap */
    public static final StyleProperty<ScrollSnapType> SCROLL_SNAP_TYPE =
            create("scroll-snap-type", ScrollSnapType.class, ScrollSnapType.NONE,
                    raw -> StyleValue.of(raw, ScrollSnapType.parse(raw))).setWriter(ScrollSnapType::toString);
    public static final StyleProperty<ScrollSnapStop> SCROLL_SNAP_STOP =
            create("scroll-snap-stop", ScrollSnapStop.class, ScrollSnapStop.NORMAL);
    public static final StyleProperty<ScrollInitialTarget> SCROLL_INITIAL_TARGET =
            create("scroll-initial-target", ScrollInitialTarget.class, ScrollInitialTarget.NONE);
    public static final StyleProperty<ScrollAxisLock> SCROLL_AXIS_LOCK =
            create("scroll-axis-lock", ScrollAxisLock.class, ScrollAxisLock.AUTO);
    public static final StyleProperty<ScrollMarkerGroup> SCROLL_MARKER_GROUP =
            create("scroll-marker-group", ScrollMarkerGroup.class, ScrollMarkerGroup.NONE,
                    raw -> StyleValue.of(raw, ScrollMarkerGroup.parse(raw))).setWriter(ScrollMarkerGroup::toString);
    public static final StyleProperty<ScrollTargetGroup> SCROLL_TARGET_GROUP =
            create("scroll-target-group", ScrollTargetGroup.class, ScrollTargetGroup.NONE);
    public static final StyleProperty<ScrollbarGutter> SCROLLBAR_GUTTER =
            create("scrollbar-gutter", ScrollbarGutter.class, ScrollbarGutter.AUTO,
                    raw -> StyleValue.of(raw, ScrollbarGutter.parse(raw))).setWriter(ScrollbarGutter::toString);
    /** Whether {@code position} said {@code sticky} or {@code fixed}. @see com.crystalgui.style.property.visual.scroll.PositionShorthand */
    public static final StyleProperty<PositionScheme> POSITION_SCHEME =
            create("position-scheme", PositionScheme.class, PositionScheme.NONE)
                    .webInitial(PositionScheme.STATIC);
    public static final StyleProperty<OverflowAnchor> OVERFLOW_ANCHOR =
            create("overflow-anchor", OverflowAnchor.class, OverflowAnchor.AUTO);
    /** CSS {@code scroll-padding}: how far inside its edges a scroll container snaps and reveals to. */
    public static final StyleProperty<LengthPercentageAuto>
            SCROLL_PADDING_TOP = scrollPadding("scroll-padding-top"),
            SCROLL_PADDING_RIGHT = scrollPadding("scroll-padding-right"),
            SCROLL_PADDING_BOTTOM = scrollPadding("scroll-padding-bottom"),
            SCROLL_PADDING_LEFT = scrollPadding("scroll-padding-left");
    /** CSS {@code scroll-margin}: room kept round an element when a scroll snaps to it or reveals it. */
    public static final StyleProperty<LengthPercentageAuto>
            SCROLL_MARGIN_TOP = scrollMargin("scroll-margin-top"),
            SCROLL_MARGIN_RIGHT = scrollMargin("scroll-margin-right"),
            SCROLL_MARGIN_BOTTOM = scrollMargin("scroll-margin-bottom"),
            SCROLL_MARGIN_LEFT = scrollMargin("scroll-margin-left");

    private static StyleProperty<LengthPercentageAuto> scrollPadding(String name) {
        return create(new LPAProperty(name, LengthPercentageAuto.AUTO))
                .refusing(CssRefusals.NEGATIVE.or(raw -> raw.contains("-content") || raw.equals("stretch")));
    }

    private static StyleProperty<LengthPercentageAuto> scrollMargin(String name) {
        return create(new LPAProperty(name, LengthPercentageAuto.ZERO))
                .refusing(CssRefusals.AUTO.or(raw -> raw.contains("%") || raw.contains("-content") || raw.equals("stretch")));
    }

    public static final StyleProperty<ScrollSnapAlign> SCROLL_SNAP_ALIGN =
            create("scroll-snap-align", ScrollSnapAlign.class, ScrollSnapAlign.NONE,
                    raw -> StyleValue.of(raw, ScrollSnapAlign.parse(raw))).setWriter(ScrollSnapAlign::toString);
    public static final StyleProperty<TextWrapStyle> TEXT_WRAP_STYLE =
            create("text-wrap-style", TextWrapStyle.class, TextWrapStyle.AUTO).setInheritable(true);
    public static final StyleProperty<ContainerType> CONTAINER_TYPE =
            create("container-type", ContainerType.class, ContainerType.NORMAL,
                    raw -> StyleValue.of(raw, ContainerType.parse(raw))).setWriter(ContainerType::css);
    /** CSS {@code container-name}: the names {@code @container name (...)} may ask for, space separated. */
    public static final StyleProperty<String> CONTAINER_NAME =
            create("container-name", String.class, "none", raw -> StyleValue.of(raw, containerNames(raw.trim())))
                    .setWriter(name -> name);
    // ── CSS multi-column. @see com.crystalgui.ui.box.ColumnLayout ──
    /** CSS {@code column-count}; 0 is {@code auto}. */
    public static final StyleProperty<Integer> COLUMN_COUNT = create("column-count", Integer.class, 0, raw -> {
        String text = raw.trim();
        if (text.equalsIgnoreCase("auto")) return StyleValue.of(raw, 0);
        return StyleValue.of(raw, text.matches("[0-9]{1,4}") && Integer.parseInt(text) > 0 ? Integer.valueOf(text) : null);
    }).setWriter(count -> count == 0 ? "auto" : String.valueOf(count))
            .setAllowTransition(true).setInterpolator((from, to, t) -> from == 0 || to == 0 ? t < 0.5f ? from : to
                    : Integer.valueOf(Math.max(1, Math.round(from + (to - from) * t))));
    /** {@code column-width: auto}, a length no sheet can write. */
    public static final CssLength AUTO_COLUMN_WIDTH = new CssLength(-1f, CssLength.Unit.PX);
    /** CSS {@code column-width}: the width a column is at least about, or {@link #AUTO_COLUMN_WIDTH}. */
    public static final StyleProperty<CssLength> COLUMN_WIDTH = create(new StyleProperty<>("column-width", CssLength.class,
            AUTO_COLUMN_WIDTH, raw -> {
        if (raw.trim().equalsIgnoreCase("auto")) return StyleValue.of(raw, AUTO_COLUMN_WIDTH);
        return new FontRelativeValue<>(raw, text -> {
            CssLength length = CssLength.parse(text);
            return length == null || length.unit() == CssLength.Unit.PERCENT || length.value() < 0f ? null : length;
        });
    }).setWriter(length -> length.value() < 0f ? "auto"
            : plainNumber(length.value()) + (length.unit() == CssLength.Unit.EM ? "em" : "px"))
            .setAllowTransition(true).setInterpolator(CssLength::interpolate));
    public static final StyleProperty<ColumnFill> COLUMN_FILL = create("column-fill", ColumnFill.class, ColumnFill.BALANCE);
    public static final StyleProperty<ColumnSpan> COLUMN_SPAN = create("column-span", ColumnSpan.class, ColumnSpan.NONE);
    public static final StyleProperty<ColumnBreak> BREAK_BEFORE = create("break-before", ColumnBreak.class, ColumnBreak.AUTO);
    public static final StyleProperty<ColumnBreak> BREAK_AFTER = create("break-after", ColumnBreak.class, ColumnBreak.AUTO);
    public static final StyleProperty<BreakInside> BREAK_INSIDE = create("break-inside", BreakInside.class, BreakInside.AUTO);
    // column-rule-* and row-rule-*: GapDecoration, loaded here so every name is registered with the rest
    static {
        GapDecoration.register();
        GridLanes.register();
        WebCompat.register();
    }

    // ── CSS tables. @see com.crystalgui.ui.box.TableLayout ──
    /** The table part {@code display} names; written through it. */
    public static final StyleProperty<TableDisplay> TABLE_DISPLAY =
            create("table-display", TableDisplay.class, TableDisplay.NONE).setAuthoredThrough("display");
    public static final StyleProperty<RubyAlign> RUBY_ALIGN =
            create("ruby-align", RubyAlign.class, RubyAlign.SPACE_AROUND).setInheritable(true);
    public static final StyleProperty<RubyOverhang> RUBY_OVERHANG =
            create("ruby-overhang", RubyOverhang.class, RubyOverhang.AUTO).setInheritable(true)
                    .parsing(parser -> raw -> parser.parse(raw.trim().equalsIgnoreCase("none") ? "spaces" : raw));
    public static final StyleProperty<RubyPosition> RUBY_POSITION =
            create("ruby-position", RubyPosition.class, RubyPosition.OVER).setInheritable(true);

    /** The inline level {@code display} names; written through it. */
    public static final StyleProperty<InlineDisplay> INLINE_DISPLAY =
            create("inline-display", InlineDisplay.class, InlineDisplay.NONE).setAuthoredThrough("display")
                    .webKeywordInitial(InlineDisplay.INLINE);
    public static final StyleProperty<BorderCollapse> BORDER_COLLAPSE =
            create("border-collapse", BorderCollapse.class, BorderCollapse.SEPARATE).setInheritable(true);
    public static final StyleProperty<BorderSpacing> BORDER_SPACING = create("border-spacing", BorderSpacing.class,
            BorderSpacing.NONE, raw -> StyleValue.of(raw, BorderSpacing.parse(raw)))
            .setWriter(BorderSpacing::css).setInheritable(true)
            .setAllowTransition(true).setInterpolator(BorderSpacing::interpolate);
    public static final StyleProperty<CaptionSide> CAPTION_SIDE =
            create("caption-side", CaptionSide.class, CaptionSide.TOP).setInheritable(true);
    public static final StyleProperty<EmptyCells> EMPTY_CELLS =
            create("empty-cells", EmptyCells.class, EmptyCells.SHOW).setInheritable(true);
    public static final StyleProperty<TableSizing> TABLE_LAYOUT =
            create("table-layout", TableSizing.class, TableSizing.AUTO);

    // ── CSS anchor positioning. @see com.crystalgui.ui.box.AnchorLayout ──
    /** CSS {@code anchor-name}: names this element is found by, such as {@code --button}. */
    public static final StyleProperty<List<String>> ANCHOR_NAME = create(dashedNames("anchor-name", false));
    /** CSS {@code anchor-scope}: names below this element that are not seen from outside it, or {@code all}. */
    public static final StyleProperty<List<String>> ANCHOR_SCOPE = create(dashedNames("anchor-scope", true));
    /** CSS {@code position-anchor}: the anchor {@code position-area} places against. */
    public static final StyleProperty<String> POSITION_ANCHOR = create("position-anchor", String.class, "auto",
            raw -> {
                String name = raw.trim();
                if (name.startsWith("--")) return StyleValue.of(raw, name.indexOf(' ') < 0 ? name : null);
                String word = name.toLowerCase(Locale.ROOT);
                return StyleValue.of(raw, switch (word) {
                    case "auto", "none", "match-parent" -> word;
                    // With no implicit anchor here, `normal` finds what `auto` does
                    case "normal" -> "auto";
                    default -> null;
                });
            }).setWriter(name -> name);
    /** CSS {@code position-area}. @see PositionArea */
    public static final StyleProperty<PositionArea> POSITION_AREA = create("position-area", PositionArea.class,
            PositionArea.NONE, raw -> StyleValue.of(raw, PositionArea.parse(raw))).setWriter(PositionArea::css);
    /** CSS {@code position-try-fallbacks}. @see PositionTry */
    public static final StyleProperty<PositionTry> POSITION_TRY_FALLBACKS = create("position-try-fallbacks",
            PositionTry.class, PositionTry.NONE, raw -> StyleValue.of(raw, PositionTry.parse(raw))).setWriter(PositionTry::css);
    /** CSS {@code position-try-order}. */
    public static final StyleProperty<TryOrder> POSITION_TRY_ORDER =
            create("position-try-order", TryOrder.class, TryOrder.NORMAL);
    /** CSS {@code position-visibility}. */
    public static final StyleProperty<PositionVisibility> POSITION_VISIBILITY = create("position-visibility",
            PositionVisibility.class, PositionVisibility.ANCHORS_VISIBLE,
            raw -> StyleValue.of(raw, PositionVisibility.parse(raw))).setWriter(PositionVisibility::css);

    public static final StyleProperty<OverflowWrap> OVERFLOW_WRAP =
            create("overflow-wrap", OverflowWrap.class, OverflowWrap.BREAK_WORD).setInheritable(true).webInitial(OverflowWrap.NORMAL);
    /** CSS's old {@code word-break: break-word} is {@code normal}, as {@code overflow-wrap} already breaks. */
    public static final StyleProperty<CgWordBreak> WORD_BREAK =
            create("word-break", CgWordBreak.class, CgWordBreak.NORMAL).setInheritable(true)
                    .parsing(parser -> raw -> parser.parse(switch (raw.trim().toLowerCase(Locale.ROOT)) {
                        // `manual` and `auto-phrase` ask for dictionaries there are none of, and fall back to normal
                        case "break-word", "manual", "auto-phrase" -> "normal";
                        default -> raw;
                    }));
    public static final StyleProperty<CaretShape> CARET_SHAPE =
            create("caret-shape", CaretShape.class, CaretShape.AUTO).setInheritable(true);
    public static final StyleProperty<CaretAnimation> CARET_ANIMATION =
            create("caret-animation", CaretAnimation.class, CaretAnimation.AUTO).setInheritable(true);
    /** CSS {@code field-sizing}. A {@code TextField} sets itself to {@code content}. */
    public static final StyleProperty<FieldSizing> FIELD_SIZING =
            create("field-sizing", FieldSizing.class, FieldSizing.FIXED);
    /** CSS {@code transform-box}: the box a transform, its origin and its percentages are measured in. */
    public static final StyleProperty<TransformBox> TRANSFORM_BOX =
            create("transform-box", TransformBox.class, TransformBox.VIEW_BOX);
    public static final StyleProperty<Interactivity> INTERACTIVITY =
            create("interactivity", Interactivity.class, Interactivity.AUTO).setInheritable(true);
    public static final StyleProperty<Float> WORD_SPACING =
            create("word-spacing", Float.class, 0f, LetterSpacingValue::new).setInheritable(true)
                    .setAllowTransition(true).setInterpolator((from, to, t) -> from + (to - from) * t)
                    .setWriter(px -> px == 0f ? "normal" : plainNumber(px) + "px");
    /** {@code NaN} is {@code auto}, -1 is {@code from-font}. */
    public static final StyleProperty<Float> TEXT_DECORATION_THICKNESS =
            create("text-decoration-thickness", Float.class, Float.NaN, raw -> raw.trim().equalsIgnoreCase("from-font")
                    ? StyleValue.of(raw, -1f) : new DecorationLengthValue(raw))
                    .setWriter(px -> Float.isNaN(px) ? "auto" : px == -1f ? "from-font" : plainNumber(px) + "px")
                    // Neither keyword has anything between it and a length
                    .setAllowTransition(true).setInterpolator((from, to, t) -> from < 0f || to < 0f
                            ? t < 0.5f ? from : to : Math.max(0f, CssNumbers.blendAuto(from, to, t)))
                    .setNegativeCoded(true);
    public static final StyleProperty<Float> TEXT_UNDERLINE_OFFSET =
            create("text-underline-offset", Float.class, Float.NaN, DecorationLengthValue::new).setInheritable(true)
                    .refusing(raw -> raw.trim().equalsIgnoreCase("from-font"))
                    .setWriter(px -> Float.isNaN(px) ? "auto" : plainNumber(px) + "px")
                    .setAllowTransition(true).setInterpolator(CssNumbers::blendAuto);

    public static final StyleProperty<LineClamp> LINE_CLAMP =
            create("line-clamp", LineClamp.class, LineClamp.NONE, raw -> StyleValue.of(raw, LineClamp.parse(raw)))
                    .setWriter(LineClamp::toString);
    /** CSS {@code max-lines}, 0 for {@code none}: {@code line-clamp} with no ellipsis. */
    public static final StyleProperty<Integer> MAX_LINES =
            create("max-lines", Integer.class, 0, LineClampValue::new)
                    .setWriter(lines -> lines == 0 ? "none" : String.valueOf(lines));
    public static final StyleProperty<TextAlignLast> TEXT_ALIGN_LAST =
            create("text-align-last", TextAlignLast.class, TextAlignLast.AUTO).setInheritable(true);
    public static final StyleProperty<CgJustify> TEXT_JUSTIFY =
            create("text-justify", CgJustify.class, CgJustify.AUTO).setInheritable(true)
                    // The old spelling of inter-character
                    .parsing(parser -> raw -> parser.parse(raw.trim().equalsIgnoreCase("distribute") ? "inter-character" : raw));
    public static final StyleProperty<TextIndent> TEXT_INDENT =
            create("text-indent", TextIndent.class, TextIndent.NONE, raw -> new FontRelativeValue<>(raw, TextIndent::parse))
                    .setInheritable(true).setWriter(TextIndent::toString)
                    .setAllowTransition(true).setInterpolator(TextIndent::interpolate);
    /** CSS {@code hyphens}. {@code auto} needs the element's {@code lang}. */
    public static final StyleProperty<CgHyphens.Mode> HYPHENS =
            create("hyphens", CgHyphens.Mode.class, CgHyphens.Mode.MANUAL).setInheritable(true);
    public static final StyleProperty<Hyphenate.Mark> HYPHENATE_CHARACTER =
            create("hyphenate-character", Hyphenate.Mark.class, Hyphenate.Mark.AUTO,
                    raw -> StyleValue.of(raw, Hyphenate.Mark.parse(raw)))
                    .setInheritable(true).setWriter(Hyphenate.Mark::toString);
    public static final StyleProperty<Hyphenate.Limits> HYPHENATE_LIMIT_CHARS =
            create("hyphenate-limit-chars", Hyphenate.Limits.class, Hyphenate.Limits.AUTO,
                    raw -> StyleValue.of(raw, Hyphenate.Limits.parse(raw)))
                    .setInheritable(true).setWriter(Hyphenate.Limits::toString);
    public static final StyleProperty<CgCjkRules.LineBreak> LINE_BREAK =
            create("line-break", CgCjkRules.LineBreak.class, CgCjkRules.LineBreak.AUTO).setInheritable(true);
    /** Off at first, as in Chromium. */
    public static final StyleProperty<CjkValues.Autospace> TEXT_AUTOSPACE =
            create("text-autospace", CjkValues.Autospace.class, CjkValues.Autospace.NONE,
                    raw -> StyleValue.of(raw, CjkValues.Autospace.parse(raw)))
                    .setInheritable(true).setWriter(CjkValues.Autospace::toString);
    public static final StyleProperty<CjkValues.SpacingTrim> TEXT_SPACING_TRIM =
            create("text-spacing-trim", CjkValues.SpacingTrim.class, CjkValues.SpacingTrim.NORMAL).setInheritable(true);
    public static final StyleProperty<CjkValues.Hanging> HANGING_PUNCTUATION =
            create("hanging-punctuation", CjkValues.Hanging.class, CjkValues.Hanging.NONE,
                    raw -> StyleValue.of(raw, CjkValues.Hanging.parse(raw)))
                    .setInheritable(true).setWriter(CjkValues.Hanging::toString);
    public static final StyleProperty<CgDecorationRules.SkipInk> TEXT_DECORATION_SKIP_INK =
            create("text-decoration-skip-ink", CgDecorationRules.SkipInk.class, CgDecorationRules.SkipInk.AUTO)
                    .setInheritable(true);
    public static final StyleProperty<DecorationInset> TEXT_DECORATION_INSET =
            create("text-decoration-inset", DecorationInset.class, DecorationInset.NONE,
                    raw -> new FontRelativeValue<>(raw, DecorationInset::parse)).setWriter(DecorationInset::toString)
                    .setAllowTransition(true).setInterpolator(DecorationInset::interpolate);
    /** {@code under} puts an underline below the descenders; {@code auto} and {@code from-font} where the font says. */
    public static final StyleProperty<String> TEXT_UNDERLINE_POSITION =
            create("text-underline-position", String.class, "auto", raw -> {
                String value = raw.trim().toLowerCase(Locale.ROOT);
                return StyleValue.of(raw, value.matches("auto|(from-font|under)( (left|right))?|(left|right)( (from-font|under))?")
                        ? value : null);
            }).setInheritable(true).setWriter(value -> value);
    public static final StyleProperty<TextEmphasis.Style> TEXT_EMPHASIS_STYLE =
            create("text-emphasis-style", TextEmphasis.Style.class, TextEmphasis.Style.NONE,
                    raw -> StyleValue.of(raw, TextEmphasis.Style.parse(raw)))
                    .setInheritable(true).setWriter(TextEmphasis.Style::toString);
    public static final StyleProperty<TextEmphasis.Position> TEXT_EMPHASIS_POSITION =
            create("text-emphasis-position", TextEmphasis.Position.class, TextEmphasis.Position.INITIAL,
                    raw -> StyleValue.of(raw, TextEmphasis.Position.parse(raw)))
                    .setInheritable(true).setWriter(TextEmphasis.Position::toString);
    public static final StyleProperty<StyleColor> TEXT_EMPHASIS_COLOR =
            create(new StyleColorProperty("text-emphasis-color", StyleColor.CURRENT)).setInheritable(true);
    public static final StyleProperty<TabSize> TAB_SIZE =
            create("tab-size", TabSize.class, TabSize.INITIAL, raw -> new FontRelativeValue<>(raw, TabSize::parse))
                    .setInheritable(true).setWriter(TabSize::toString)
                    .setAllowTransition(true).setInterpolator(TabSize::interpolate);
    public static final StyleProperty<ScrollbarColor> SCROLLBAR_COLOR =
            create("scrollbar-color", ScrollbarColor.class, ScrollbarColor.AUTO, ScrollbarColor.Value::new)
                    .setInheritable(true).setWriter(ScrollbarColor::toString);
    public static final StyleProperty<ScrollbarWidth> SCROLLBAR_WIDTH =
            create("scrollbar-width", ScrollbarWidth.class, ScrollbarWidth.AUTO);
    public static final StyleProperty<TextTransform> TEXT_TRANSFORM =
            create("text-transform", TextTransform.class, TextTransform.NONE,
                    raw -> StyleValue.of(raw, TextTransform.parse(raw))).setWriter(TextTransform::css).setInheritable(true);
    /** CSS {@code order}: where a flex or grid item goes among its siblings, lowest first, ties in document order. */
    public static final StyleProperty<Integer> ORDER = create("order", 0);
    /** CSS {@code reading-flow}: the order Tab walks this container's items in. */
    public static final StyleProperty<ReadingFlow> READING_FLOW =
            create("reading-flow", ReadingFlow.class, ReadingFlow.NORMAL);
    /** CSS {@code reading-order}: an item's place in its container's {@code reading-flow}, lowest first. */
    public static final StyleProperty<Integer> READING_ORDER = create("reading-order", 0);

    public static final StyleProperty<Visibility> VISIBILITY =
            create("visibility", Visibility.class, Visibility.VISIBLE).setInheritable(true)
                    .setAllowTransition(true).setInterpolator(Visibility::interpolate);
    /** SVG's words say what of a shape the pointer hits; on an element that is not SVG only {@code none} differs. */
    public static final StyleProperty<PointerEvents> POINTER_EVENTS =
            create("pointer-events", PointerEvents.class, PointerEvents.AUTO).setInheritable(true);

    // ── animation ────────────────────────────────────────────────────────────
    public static final StyleProperty<List<String>> ANIMATION_NAME = animation("animation-name", "none", AnimationGrammar.NAME);
    public static final StyleProperty<List<String>> ANIMATION_DURATION = animation("animation-duration", "0s", AnimationGrammar.DURATION);
    public static final StyleProperty<List<String>> ANIMATION_TIMING_FUNCTION = animation("animation-timing-function", "ease", AnimationGrammar.TIMING);
    public static final StyleProperty<List<String>> ANIMATION_DELAY = animation("animation-delay", "0s", AnimationGrammar.DELAY);
    /** CrystalGUI's, from CSS Animations 2's draft: time the animation lasts after its active interval; never negative. */
    public static final StyleProperty<List<String>> ANIMATION_DELAY_END = animation("animation-delay-end", "0s", AnimationGrammar.DELAY_END);
    public static final StyleProperty<List<String>> ANIMATION_ITERATION_COUNT = animation("animation-iteration-count", "1", AnimationGrammar.COUNT);
    public static final StyleProperty<List<String>> ANIMATION_DIRECTION = animation("animation-direction", "normal", AnimationGrammar.DIRECTION);
    public static final StyleProperty<List<String>> ANIMATION_FILL_MODE = animation("animation-fill-mode", "none", AnimationGrammar.FILL);
    public static final StyleProperty<List<String>> ANIMATION_PLAY_STATE = animation("animation-play-state", "running", AnimationGrammar.STATE);

    private static StyleProperty<List<String>> animation(String name, String initial, Predicate<String> item) {
        return create(name, List.of(initial), raw -> new AnimationList(raw, item)).setWriter(AnimationList::write);
    }

    /** A range's edges, which are keywords and lengths: read in any case, kept in lower. */
    private static StyleProperty<List<String>> rangeEdges(String name, String initial, Predicate<String> item) {
        return create(name, List.of(initial), raw -> new AnimationList(raw.toLowerCase(Locale.ROOT), item))
                .setWriter(AnimationList::write);
    }

    public static final StyleProperty<List<String>> ANIMATION_COMPOSITION =
            animation("animation-composition", "replace", AnimationGrammar.COMPOSITION);
    // ── Scroll-driven animations. @see com.crystalgui.style.animation.AnimationTimeline ──
    public static final StyleProperty<List<String>> ANIMATION_TIMELINE =
            animation("animation-timeline", "auto", AnimationGrammar.TIMELINE);
    public static final StyleProperty<List<String>> ANIMATION_RANGE_START =
            rangeEdges("animation-range-start", "normal", AnimationGrammar.RANGE_EDGE);
    public static final StyleProperty<List<String>> ANIMATION_RANGE_END =
            rangeEdges("animation-range-end", "normal", AnimationGrammar.RANGE_EDGE);
    public static final StyleProperty<List<String>> SCROLL_TIMELINE_NAME =
            animation("scroll-timeline-name", "none", AnimationGrammar.TIMELINE_NAME);
    public static final StyleProperty<List<String>> SCROLL_TIMELINE_AXIS =
            animation("scroll-timeline-axis", "block", AnimationGrammar.AXIS);
    public static final StyleProperty<List<String>> VIEW_TIMELINE_NAME =
            animation("view-timeline-name", "none", AnimationGrammar.TIMELINE_NAME);
    public static final StyleProperty<List<String>> VIEW_TIMELINE_AXIS =
            animation("view-timeline-axis", "block", AnimationGrammar.AXIS);
    public static final StyleProperty<List<String>> VIEW_TIMELINE_INSET =
            animation("view-timeline-inset", "auto", AnimationGrammar.INSET);
    // ── View transitions. @see com.crystalgui.ui.dom.ViewTransition ──
    /**
     * CSS {@code view-transition-name}: {@code none}, or the name it is followed by from one state to the next.
     * {@code match-element} follows the element itself, and {@code auto} its id, or the element where it has none.
     */
    public static final StyleProperty<String> VIEW_TRANSITION_NAME = create("view-transition-name", String.class, "none",
            raw -> {
                String name = raw.trim();
                if (name.equalsIgnoreCase("none")) return StyleValue.of(raw, "none");
                // Each names the element by itself: `auto` by its id where it has one
                if (name.equalsIgnoreCase("auto") || name.equalsIgnoreCase("match-element")) {
                    return StyleValue.of(raw, name.toLowerCase(Locale.ROOT));
                }
                return StyleValue.of(raw, AnimationGrammar.NAME.test(name) && name.charAt(0) != '"' && name.charAt(0) != '\''
                        ? name : null);
            }).setWriter(name -> name);
    /**
     * CSS {@code view-transition-group}: where this element's group goes in the transition's pseudo-element tree.
     * {@code normal} puts it under {@code ::view-transition}; {@code contain} makes it hold nested groups in its
     * {@code ::view-transition-group-children}; {@code nearest} puts it in the nearest containing group's, and a name
     * in that of the nearest ancestor group with that name.
     */
    public static final StyleProperty<String> VIEW_TRANSITION_GROUP = create("view-transition-group", String.class, "normal",
            raw -> {
                String word = raw.trim();
                String lower = word.toLowerCase(Locale.ROOT);
                if (lower.equals("normal") || lower.equals("contain") || lower.equals("nearest")) return StyleValue.of(raw, lower);
                boolean ident = AnimationGrammar.NAME.test(word) && word.charAt(0) != '"' && word.charAt(0) != '\'';
                return StyleValue.of(raw, ident ? word : null);
            }).setWriter(word -> word);
    /** CSS {@code view-transition-scope}: {@code all} makes an element's contents a scope for its own transitions. */
    public static final StyleProperty<ViewTransitionScope> VIEW_TRANSITION_SCOPE =
            create("view-transition-scope", ViewTransitionScope.class, ViewTransitionScope.NONE);
    /** CSS {@code view-transition-class}: classes {@code ::view-transition-group(.card)} chooses the parts by. */
    public static final StyleProperty<List<String>> VIEW_TRANSITION_CLASS = create(new StyleProperty<List<String>>(
            "view-transition-class", (Class<List<String>>) (Class<?>) List.class, List.<String>of(), raw -> {
        String text = raw.trim();
        if (text.equalsIgnoreCase("none")) return StyleValue.of(raw, List.<String>of());
        List<String> names = List.of(text.split("\\s+"));
        for (String name : names) if (!AnimationGrammar.NAME.test(name) || name.equalsIgnoreCase("none")) return StyleValue.of(raw, null);
        return StyleValue.of(raw, names);
    }).setWriter(names -> names.isEmpty() ? "none" : String.join(" ", names)));

    // ── Triggered animations. @see com.crystalgui.style.animation.AnimationTrigger ──
    public static final StyleProperty<List<String>> ANIMATION_TRIGGER =
            animation("animation-trigger", "none", AnimationGrammar.TRIGGER);
    public static final StyleProperty<List<String>> TIMELINE_TRIGGER_NAME =
            animation("timeline-trigger-name", "none", AnimationGrammar.TIMELINE_NAME);
    public static final StyleProperty<List<String>> TIMELINE_TRIGGER_SOURCE =
            animation("timeline-trigger-source", "auto", AnimationGrammar.TIMELINE);
    public static final StyleProperty<List<String>> ACTIVATION_RANGE_START =
            rangeEdges("timeline-trigger-activation-range-start", "normal", AnimationGrammar.RANGE_EDGE);
    public static final StyleProperty<List<String>> ACTIVATION_RANGE_END =
            rangeEdges("timeline-trigger-activation-range-end", "normal", AnimationGrammar.RANGE_EDGE);
    public static final StyleProperty<List<String>> ACTIVE_RANGE_START =
            rangeEdges("timeline-trigger-active-range-start", "auto", AnimationGrammar.ACTIVE_EDGE);
    public static final StyleProperty<List<String>> ACTIVE_RANGE_END =
            rangeEdges("timeline-trigger-active-range-end", "auto", AnimationGrammar.ACTIVE_EDGE);
    public static final StyleProperty<List<String>> TRIGGER_SCOPE = create(dashedNames("trigger-scope", true));
    /** CSS {@code timeline-scope}: names declared anywhere below this element, seen by all of it. */
    public static final StyleProperty<List<String>> TIMELINE_SCOPE = create(dashedNames("timeline-scope", true));

    // ── transform ────────────────────────────────────────────────────────────
    //
    // CSS's transform, as an ordered function list (see Transform for why the order has to be
    // preserved rather than decomposed into fields). Layout-free: Taffy never sees it, so there is no
    // TaffyBridge listener here — a transform moves pixels and the hit-test matrix, nothing else.
    //
    // The listener below is NOT optional. Every descendant's world matrix derives from this element's,
    // so a change has to dirty the whole subtree or hit-testing keeps inverting the pre-transform
    // matrix. Rendering re-snapshots the pose only when the cell is ALREADY dirty, so nothing else
    // corrects it — the failure mode is clicks landing where the element used to be, with the render
    // looking perfectly correct. TransitionEngine notifies listeners every frame, so an animating
    // transform invalidates correctly for free.
    //
    // Deliberately NOT inheritable, matching CSS. A transform already reaches the whole subtree through
    // the matrix chain, and inheritance here is pull-based — an inherited change does not fire the
    // inheriting element's listeners, which is exactly the invalidation this depends on.
    public static final StyleProperty<Transform> TRANSFORM =
            create(new TransformProperty("transform", Transform.IDENTITY));
    public static final StyleProperty<Transform> TRANSLATE = create(new TransformPartProperty("translate"));
    public static final StyleProperty<Transform> ROTATE = create(new TransformPartProperty("rotate"));
    public static final StyleProperty<Transform> SCALE = create(new TransformPartProperty("scale"));
    public static final StyleProperty<TransformStyle> TRANSFORM_STYLE =
            create("transform-style", TransformStyle.class, TransformStyle.FLAT);
    public static final StyleProperty<BackfaceVisibility> BACKFACE_VISIBILITY =
            create("backface-visibility", BackfaceVisibility.class, BackfaceVisibility.VISIBLE);
    /** CSS {@code perspective}: how far the viewer is from this element's children, in pixels; 0 for {@code none}. */
    public static final StyleProperty<Float> PERSPECTIVE =
            create("perspective", Float.class, 0f, PerspectiveValue::new).setAllowTransition(true)
                    .setInterpolator(PerspectiveValue::lerp)
                    .setWriter(px -> px == 0f ? "none" : plainNumber(px) + "px");
    public static final StyleProperty<DrawableAlign> PERSPECTIVE_ORIGIN =
            create("perspective-origin", DrawableAlign.class, DrawableAlign.CENTER, DrawableAlign.Value::new)
                    .setWriter(DrawableAlign::write)
                    .setAllowTransition(true).setInterpolator(DrawableAlign::interpolate);
    /** The third value of {@code transform-origin}, in pixels toward the viewer. */
    public static final StyleProperty<Float> TRANSFORM_ORIGIN_Z =
            create("transform-origin-z", 0f).setAuthoredThrough("transform-origin");
    /** CSS {@code offset-path}: places the element along a line in its containing block. @see OffsetPath */
    public static final StyleProperty<OffsetPath> OFFSET_PATH =
            create("offset-path", OffsetPath.class, OffsetPath.NONE, raw -> new OffsetValue<>(raw, OffsetPath::parse))
                    .setWriter(OffsetPath::toString).setAllowTransition(true).setInterpolator(OffsetPath::interpolate);
    public static final StyleProperty<LengthPercent> OFFSET_DISTANCE =
            create(new LengthPercentProperty("offset-distance", LengthPercent.ZERO));
    public static final StyleProperty<OffsetRotate> OFFSET_ROTATE =
            create("offset-rotate", OffsetRotate.class, OffsetRotate.AUTO, raw -> StyleValue.of(raw, OffsetRotate.parse(raw)))
                    .setWriter(OffsetRotate::toString).setAllowTransition(true).setInterpolator(OffsetRotate::lerp);
    public static final StyleProperty<OffsetPoint> OFFSET_ANCHOR =
            create("offset-anchor", OffsetPoint.class, OffsetPoint.AUTO, raw -> new OffsetValue<>(raw, OffsetPoint::anchor))
                    .setWriter(OffsetPoint::toString)
                    .setAllowTransition(true).setInterpolator(OffsetPoint::interpolate);
    public static final StyleProperty<OffsetPoint> OFFSET_POSITION =
            create("offset-position", OffsetPoint.class, OffsetPoint.NORMAL, raw -> new OffsetValue<>(raw, OffsetPoint::position))
                    .setWriter(OffsetPoint::toString)
                    .setAllowTransition(true).setInterpolator(OffsetPoint::interpolate);
    // The two axes of `transform-origin`, which is how a sheet writes them; both start at the centre.
    public static final StyleProperty<LengthPercent> TRANSFORM_ORIGIN_X =
            create(new LengthPercentProperty("transform-origin-x", TransformOriginShorthand.CENTER))
                    .setAuthoredThrough("transform-origin");
    public static final StyleProperty<LengthPercent> TRANSFORM_ORIGIN_Y =
            create(new LengthPercentProperty("transform-origin-y", TransformOriginShorthand.CENTER))
                    .setAuthoredThrough("transform-origin");

    // ── Registry infrastructure ──────────────────────────────────────────────

    public static <T> void register(StyleProperty<T> property) {
        var prev = PROPERTIES_BY_NAME.putIfAbsent(property.name, property);
        if (prev != null) {
            throw new IllegalArgumentException("A style property named '" + property.name + "' already exists (id="
                    + prev.id + ")");
        }
        ensureCapacity(property.id);
        var existing = PROPERTIES_BY_ID.get(property.id);
        if (existing != null) {
            PROPERTIES_BY_NAME.remove(property.name, property);
            throw new IllegalArgumentException("A style property with id " + property.id +
                    " already exists: name='" + existing.name + "'");
        }
        PROPERTIES_BY_ID.set(property.id, property);
    }

    public static synchronized void ensureCapacity(int id) {
        int oldLen = PROPERTIES_BY_ID.length();
        if (id < oldLen) return;
        int newLen = oldLen;
        while (newLen <= id) newLen <<= 1;

        var newArr = new AtomicReferenceArray<StyleProperty<?>>(newLen);
        for (int i = 0; i < oldLen; i++) {
            newArr.set(i, PROPERTIES_BY_ID.get(i));
        }
        PROPERTIES_BY_ID = newArr;
    }

    /** Every registered property. @see #ensureDeclaringClasses */
    public static Collection<StyleProperty<?>> all() {
        ensureDeclaringClasses();
        ensureDeclaringClasses();
        return PROPERTIES_BY_NAME.values();
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public static <T> StyleProperty<T> byName(String name) {
        ensureDeclaringClasses();
        StyleProperty<?> own = PROPERTIES_BY_NAME.get(name);
        if (own == null) {
            String target = PropertyAliases.canonical(name);
            if (!target.equals(name)) own = PROPERTIES_BY_NAME.get(target);
        }
        return (StyleProperty<T>) own;
    }

    /** Whether {@link #ensureLayoutProperties} has run. */
    private static volatile boolean layoutForced;

    /**
     * Forces {@code LayoutProperties} to register, once.
     *
     * <p>The ~150 layout properties are {@code static final}s on another class, so they enter this
     * registry when that class is <b>initialised</b> — and nothing here makes that happen. Whoever
     * touches it first wins, which in a running workbench is the user-agent sheet and in anything else
     * may be nobody: {@code byName("height")} answered null and an inline style on a valid document was
     * refused as an unknown property, while {@link #all()} silently omitted every layout property from
     * the computed style.</p>
     *
     * <p>Not a static block on this class. The dependency runs both ways — those fields are created
     * through {@link #create} — so a block here would re-enter a half-initialised {@code
     * LayoutProperties} and register its not-yet-assigned fields as null.</p>
     */
    /**
     * <b>Loads the classes that only DECLARE properties</b>, so the registry is genuinely complete.
     *
     * <p>A property registers itself from its holder's static initialiser, which runs when something
     * touches that holder — and nothing touches a holder whose properties are only ever reached through
     * a shorthand. The eight corner radii are that case: {@code border-radius} is parse-time syntax
     * expanding into them, so they loaded whenever a sheet mentioned one and were simply absent from
     * anything that asked the registry first. A document carrying a saved corner radius therefore had
     * it dropped on load — {@code byName} answered null and the declaration was skipped, silently.</p>
     *
     * <p>This existed for {@code LayoutProperties} already and was right; the radii were just not in
     * it. Idempotent, and a field read after the first call.</p>
     */
    private static void ensureDeclaringClasses() {
        if (layoutForced) return;
        layoutForced = true;
        LayoutProperties.init();
        LegacyBoxProperties.init();
        WebkitInertProperties.init();
        WebkitAxisProperties.init();
        BoxReflect.init();
        TextSecurity.init();
        AcceptedProperties.init();
        SvgProperties.init();
        Objects.requireNonNull(
                BorderRadiusProperties.TOP_LEFT_X);
        Objects.requireNonNull(
                CornerShapeProperties.TOP_LEFT);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public static <T> StyleProperty<T> byId(int id) {
        if (id < 0 || id >= PROPERTIES_BY_ID.length()) return null;
        return (StyleProperty<T>) PROPERTIES_BY_ID.get(id);
    }

    // ── Factory helpers ──────────────────────────────────────────────────────

    public static <T, P extends StyleProperty<T>> P create(P property) {
        register(property);
        return property;
    }

    public static FloatProperty create(String name, float initialValue) {
        return create(new FloatProperty(name, initialValue));
    }

    public static <T extends Enum<T>> EnumProperty<T> create(String name, Class<T> clazz, T initialValue) {
        return create(new EnumProperty<>(name, clazz, initialValue));
    }

    public static <T extends Enum<T>> EnumProperty<T> create(String name, Class<T> clazz, T initialValue, List<T> candidates) {
        return create(new EnumProperty<>(name, clazz, initialValue, candidates));
    }

    public static <T> StyleProperty<T> create(String name, T initialValue, StyleProperty.ValueParser<T> valueParser) {
        var handler = StyleProperty.of(name, initialValue, valueParser);
        register(handler);
        return handler;
    }

    public static <T> StyleProperty<T> create(String name, Class<T> clazz, T initialValue, StyleProperty.ValueParser<T> valueParser) {
        var handler = StyleProperty.of(name, clazz, initialValue, valueParser);
        register(handler);
        return handler;
    }


    /** An image property: {@code none} until set. */
    public static ImageProperty image(String name) {
        return create(new ImageProperty(name));
    }

    public static StyleProperty<Boolean> create(String name, boolean initialValue) {
        return create(name, Boolean.class, initialValue, BoolValue::new);
    }

//    public static TooltipsProperty create(String name, Tooltips initialValue) {
//        return create(new TooltipsProperty(name, initialValue));
//    }
//
//    public static TransitionProperty create(String name, Transition initialValue) {
//        return create(new TransitionProperty(name, initialValue));
//    }
//
//    public static Transform2DProperty create(String name, Transform2D initialValue) {
//        return create(new Transform2DProperty(name, initialValue));
//    }

    public static IntProperty create(String name, int initialValue) {
        return create(new IntProperty(name, initialValue));
    }

    public static ColorProperty createColor(String name, int initialValue) {
        return create(new ColorProperty(name, initialValue));
    }


    public static StyleProperty<String> create(String name, String initialValue) {
        return create(name, String.class, initialValue, StringValue::new);
    }


    private static StyleProperty.ValueParser<OverscrollBehavior> chaining(
            StyleProperty.ValueParser<OverscrollBehavior> parser) {
        return raw -> parser.parse(raw.trim().equalsIgnoreCase("chain") ? "auto" : raw);
    }

    /** SVG's box names as the boxes they are for an element that is not SVG. */
    /** {@code none}, a list of {@code --names}, or with {@code all} that keyword. */
    @SuppressWarnings("unchecked")
    private static StyleProperty<List<String>> dashedNames(String name, boolean all) {
        return new StyleProperty<>(name, (Class<List<String>>) (Class<?>) List.class, List.<String>of(), raw -> {
            String text = raw.trim();
            if (text.equalsIgnoreCase("none")) return StyleValue.of(raw, List.<String>of());
            if (all && text.equalsIgnoreCase("all")) return StyleValue.of(raw, List.of("all"));
            List<String> names = new ArrayList<>();
            for (String part : text.split(",", -1)) {
                String one = part.trim();
                if (!one.startsWith("--") || one.length() < 3 || one.indexOf(' ') >= 0) return StyleValue.of(raw, null);
                names.add(one);
            }
            return StyleValue.of(raw, List.copyOf(names));
        }).setWriter(names -> names.isEmpty() ? "none" : String.join(", ", names));
    }

    private static <T extends Enum<T>> StyleProperty<LayerList<T>> keywords(String name, Class<T> type, T initial) {
        return LayerList.property(name, initial, EnumValue.of(type), StylePropertyRegistry::keyword);
    }

    /** As any box keyword, and {@code text} beside {@code border-area} comes to the text. */
    private static StyleValue<BoxOrigin> clip(String raw) {
        List<String> words = List.of(raw.trim().toLowerCase(Locale.ROOT).split("\\s+"));
        if (words.size() == 2 && words.contains("text") && words.contains("border-area")) {
            return StyleValue.of(raw, BoxOrigin.TEXT);
        }
        return StyleValue.of(raw, EnumValue.of(BoxOrigin.class).parse(raw.trim()).compute());
    }

    /** A box keyword where {@code text} is not one: only {@code background-clip} takes that. */
    @Nullable
    private static BoxOrigin box(String raw) {
        BoxOrigin box = EnumValue.of(BoxOrigin.class).parse(raw.trim()).compute();
        return box == BoxOrigin.TEXT || box == BoxOrigin.BORDER_AREA ? null : box;
    }

    /** A constant as CSS spells it: {@code PADDING_BOX} is {@code padding-box}. */
    private static String keyword(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static String svgBox(String raw) {
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "fill-box" -> "content-box";
            case "stroke-box", "view-box" -> "border-box";
            default -> raw;
        };
    }
}
