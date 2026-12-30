package com.crystalgui.style.property.visual.svg;

import com.crystalgui.style.property.CssNumbers;
import com.crystalgui.style.property.FontRelativeValue;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.color.StyleColorProperty;
import java.util.Locale;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.border.LengthPercentValue;
import com.crystalgui.style.property.visual.border.LengthPercentProperty;

/**
 * The properties SVG's elements are styled with: their geometry ({@code x}, {@code cx}, {@code r}, {@code d}...), how
 * their outlines draw ({@code stroke-linecap}, {@code stroke-dasharray}...) and the settings the painting servers,
 * markers and text of an SVG read. All of them cascade, inherit and animate as the web's do; a length animates in
 * pixels or in percentages.
 *
 * <pre>{@code
 * circle { cx: 50px; cy: 50px; r: 40px; stroke-dasharray: 251px; stroke-dashoffset: 251px; animation: draw 2s forwards }
 * @keyframes draw { to { stroke-dashoffset: 0px } }
 * }</pre>
 *
 * {@code rx} and {@code ry} are {@code auto} until set, held as a NaN length.
 */
public final class SvgProperties {

    public enum FillRule { NONZERO, EVENODD }

    public enum LineCap { BUTT, ROUND, SQUARE }

    public enum ShapeRendering { AUTO, OPTIMIZESPEED, CRISPEDGES, GEOMETRICPRECISION }

    public enum VectorEffect { NONE, NON_SCALING_STROKE, NON_SCALING_SIZE, NON_ROTATION, FIXED_POSITION }

    public enum Interpolation { AUTO, SRGB, LINEARRGB }

    public enum TextAnchor { START, MIDDLE, END }

    public enum DominantBaseline {
        AUTO, TEXT_BOTTOM, ALPHABETIC, IDEOGRAPHIC, MIDDLE, CENTRAL, MATHEMATICAL, HANGING, TEXT_TOP
    }

    public enum AlignmentBaseline {
        BASELINE, TEXT_BOTTOM, HANGING, ALPHABETIC, IDEOGRAPHIC, MIDDLE, CENTRAL, MATHEMATICAL, TEXT_TOP, BOTTOM, CENTER, TOP
    }

    public enum MaskType { LUMINANCE, ALPHA }

    // -- geometry
    public static final StyleProperty<LengthPercent> X = length("x", LengthPercent.ZERO);
    public static final StyleProperty<LengthPercent> Y = length("y", LengthPercent.ZERO);
    public static final StyleProperty<LengthPercent> CX = length("cx", LengthPercent.ZERO);
    public static final StyleProperty<LengthPercent> CY = length("cy", LengthPercent.ZERO);
    public static final StyleProperty<LengthPercent> R = nonNegative("r", LengthPercent.ZERO, false);
    public static final StyleProperty<LengthPercent> RX = nonNegative("rx", LengthPercent.px(Float.NaN), true);
    public static final StyleProperty<LengthPercent> RY = nonNegative("ry", LengthPercent.px(Float.NaN), true);
    public static final StyleProperty<SvgPath> D = StylePropertyRegistry.create("d", SvgPath.class, SvgPath.NONE,
            raw -> StyleValue.of(raw, SvgPath.parse(raw))).setWriter(SvgPath::css)
            .setAllowTransition(true).setInterpolator(SvgPath::interpolate);
    /** {@code path-length}: the length a dash pattern is scaled to; NaN for the path's own. */
    public static final StyleProperty<Float> PATH_LENGTH = StylePropertyRegistry.create("path-length", Float.class,
            Float.NaN, raw -> {
                String text = raw.trim();
                if (text.equalsIgnoreCase("none")) return StyleValue.of(raw, Float.NaN);
                try {
                    float value = Float.parseFloat(text);
                    return StyleValue.of(raw, value >= 0f ? value : null);
                } catch (NumberFormatException wrong) {
                    return StyleValue.of(raw, null);
                }
            }).setWriter(value -> value.isNaN() ? "none" : Float.toString(value)).setAllowTransition(true)
            // none is NaN, which has no halfway
            .setInterpolator((from, to, t) -> from.isNaN() || to.isNaN() ? (t < 0.5f ? from : to) : from + (to - from) * t);

    // -- the outline
    public static final StyleProperty<FillRule> FILL_RULE =
            StylePropertyRegistry.create("fill-rule", FillRule.class, FillRule.NONZERO).setInheritable(true);
    public static final StyleProperty<FillRule> CLIP_RULE =
            StylePropertyRegistry.create("clip-rule", FillRule.class, FillRule.NONZERO).setInheritable(true);
    public static final StyleProperty<LineCap> STROKE_LINECAP =
            StylePropertyRegistry.create("stroke-linecap", LineCap.class, LineCap.BUTT).setInheritable(true);
    public static final StyleProperty<Float> STROKE_MITERLIMIT = StylePropertyRegistry.create("stroke-miterlimit", 4f)
            .setInheritable(true).setAllowTransition(true);
    public static final StyleProperty<DashArray> STROKE_DASHARRAY = StylePropertyRegistry.create("stroke-dasharray",
            DashArray.class, DashArray.NONE, raw -> StyleValue.of(raw, DashArray.parse(raw)))
            .setInheritable(true).setWriter(DashArray::css).setAllowTransition(true).setInterpolator(DashArray::interpolate);
    public static final StyleProperty<LengthPercent> STROKE_DASHOFFSET =
            StylePropertyRegistry.create(new LengthPercentProperty("stroke-dashoffset", LengthPercent.ZERO,
                    raw -> StyleValue.of(raw, LengthPercent.parseOrNumber(raw)))).setInheritable(true);
    public static final StyleProperty<ShapeRendering> SHAPE_RENDERING =
            StylePropertyRegistry.create("shape-rendering", ShapeRendering.class, ShapeRendering.AUTO).setInheritable(true);
    public static final StyleProperty<VectorEffect> VECTOR_EFFECT =
            StylePropertyRegistry.create("vector-effect", VectorEffect.class, VectorEffect.NONE);

    // -- what the painting servers, filters, markers and text read (WP28)
    public static final StyleProperty<Interpolation> COLOR_INTERPOLATION =
            StylePropertyRegistry.create("color-interpolation", Interpolation.class, Interpolation.SRGB).setInheritable(true);
    public static final StyleProperty<Interpolation> COLOR_INTERPOLATION_FILTERS =
            StylePropertyRegistry.create("color-interpolation-filters", Interpolation.class, Interpolation.LINEARRGB)
                    .setInheritable(true);
    public static final StyleProperty<TextAnchor> TEXT_ANCHOR =
            StylePropertyRegistry.create("text-anchor", TextAnchor.class, TextAnchor.START).setInheritable(true);
    public static final StyleProperty<DominantBaseline> DOMINANT_BASELINE =
            StylePropertyRegistry.create("dominant-baseline", DominantBaseline.class, DominantBaseline.AUTO).setInheritable(true)
                    // SVG 1.1's names for text-top and text-bottom, which a browser still takes
                    .parsing(parser -> raw -> parser.parse(switch (raw.trim().toLowerCase(Locale.ROOT)) {
                        case "text-before-edge" -> "text-top";
                        case "text-after-edge" -> "text-bottom";
                        default -> raw;
                    }));
    public static final StyleProperty<AlignmentBaseline> ALIGNMENT_BASELINE =
            StylePropertyRegistry.create("alignment-baseline", AlignmentBaseline.class, AlignmentBaseline.BASELINE)
                    // SVG 1.1's other three words, which CSS refuses
                    .refusing(raw -> raw.trim().toLowerCase(Locale.ROOT).matches("bottom|center|top"));
    /** {@code baseline-shift}: a length, {@code sub}, {@code super}, {@code top}, {@code center} or {@code bottom}. */
    public static final StyleProperty<String> BASELINE_SHIFT = StylePropertyRegistry.create("baseline-shift", String.class,
            "0px", raw -> {
                String text = raw.trim().toLowerCase(Locale.ROOT);
                if (FontRelative.mentionsEm(text)
                        && LengthPercent.parse(FontRelative.inPixels(text, FontRelative.REFERENCE_FONT_SIZE)) != null) {
                    return new FontRelativeValue<>(text, pixels -> pixels);
                }
                boolean ok = text.matches("sub|super|top|center|bottom") || LengthPercent.parse(text) != null;
                return StyleValue.of(raw, ok ? text : null);
            }).setAllowTransition(true).setInterpolator(SvgProperties::blendShift);

    /** Two lengths in pixels blend; a keyword or a percentage swaps halfway. */
    private static String blendShift(String from, String to, float t) {
        LengthPercent a = LengthPercent.parse(from), b = LengthPercent.parse(to);
        if (a == null || b == null || a.percent || b.percent) return t < 0.5f ? from : to;
        float mixed = a.value + (b.value - a.value) * t;
        return (mixed == (int) mixed ? String.valueOf((int) mixed) : String.valueOf(mixed)) + "px";
    }
    public static final StyleProperty<MaskType> MASK_TYPE =
            StylePropertyRegistry.create("mask-type", MaskType.class, MaskType.LUMINANCE);
    public static final StyleProperty<StyleColor> STOP_COLOR = StylePropertyRegistry.create(
            new StyleColorProperty("stop-color", StyleColor.of(0xFF000000)));
    public static final StyleProperty<Float> STOP_OPACITY = opacity("stop-opacity");
    public static final StyleProperty<StyleColor> FLOOD_COLOR = StylePropertyRegistry.create(
            new StyleColorProperty("flood-color", StyleColor.of(0xFF000000)));
    public static final StyleProperty<Float> FLOOD_OPACITY = opacity("flood-opacity");
    public static final StyleProperty<StyleColor> LIGHTING_COLOR = StylePropertyRegistry.create(
            new StyleColorProperty("lighting-color", StyleColor.of(0xFFFFFFFF)));
    /** {@code marker-start}, {@code -mid}, {@code -end}: {@code none} or a {@code url()}; kept as written. */
    public static final StyleProperty<String> MARKER_START = marker("marker-start");
    public static final StyleProperty<String> MARKER_MID = marker("marker-mid");
    public static final StyleProperty<String> MARKER_END = marker("marker-end");

    private SvgProperties() {
    }

    /** Forces the class, so its properties register. */
    public static void init() {
    }

    private static StyleProperty<LengthPercent> length(String name, LengthPercent initial) {
        return StylePropertyRegistry.create(new LengthPercentProperty(name, initial));
    }

    /** A length that may not be negative, and {@code auto} where {@code auto} is allowed. */
    private static StyleProperty<LengthPercent> nonNegative(String name, LengthPercent initial, boolean allowAuto) {
        return StylePropertyRegistry.create(new LengthPercentProperty(name, initial, raw -> {
            String text = raw.trim();
            if (allowAuto && text.equalsIgnoreCase("auto")) return StyleValue.of(raw, LengthPercent.px(Float.NaN));
            LengthPercentValue ofFont = new LengthPercentValue(text);
            if (ofFont.isFontRelative()) return ofFont;
            LengthPercent length = LengthPercent.parse(text);
            // A calc() that mixes is only negative or not once it has a size
            return StyleValue.of(raw, length == null || !length.isCalc() && length.value < 0f ? null : length);
        })).setWriter(length -> Float.isNaN(length.value) ? "auto" : length.toString());
    }

    private static StyleProperty<Float> opacity(String name) {
        return StylePropertyRegistry.create(name, 1f).setRange(0f, 1f).parsing(CssNumbers::alpha);
    }

    private static StyleProperty<String> marker(String name) {
        return StylePropertyRegistry.create(name, String.class, "none", raw -> {
            String text = raw.trim();
            return StyleValue.of(raw, text.equalsIgnoreCase("none") ? "none"
                    : text.matches("(?i)url\\(\\s*(\"[^\"]*\"|'[^']*'|[^)\"'\\s]*)\\s*\\)") ? text : null);
        }).setInheritable(true);
    }
}
