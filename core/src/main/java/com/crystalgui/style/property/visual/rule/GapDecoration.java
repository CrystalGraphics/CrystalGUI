package com.crystalgui.style.property.visual.rule;

import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.LineWidthKeywords;
import com.crystalgui.style.property.FontRelativeValue;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.general.enums.EnumProperty;
import com.crystalgui.style.property.visual.OutlineStyle;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.color.StyleColor;

import java.util.Locale;

/**
 * The properties of gap decorations (CSS Gaps 1): the lines drawn in the gaps between columns and rows of a flex, grid or
 * multi-column container. One {@link Axis} a direction, each holding that direction's properties.
 *
 * <pre>{@code
 * .board { display: grid; gap: 12px; column-rule: 2px solid gold; row-rule: 1px dashed gray; rule-break: intersection; }
 * .menu  { display: flex; column-rule: repeat(auto, 1px solid gray, 1px dotted gray); }
 * }</pre>
 *
 * <p>Width, style and colour are {@link RuleList}s: the first gap takes the first entry, and a list shorter than the
 * gaps starts again. Read them with {@link #width}, {@link #style} and {@link #color} through {@code RuleList#at}.</p>
 */
public final class GapDecoration {

    private GapDecoration() {
    }

    /** One direction's properties. {@code column} rules run along the gaps between columns, {@code row} between rows. */
    public static final class Axis {
        public final StyleProperty<RuleList<CssLength>> width;
        public final StyleProperty<RuleList<OutlineStyle>> style;
        public final StyleProperty<RuleList<StyleColor>> color;
        public final StyleProperty<RuleBreak> ruleBreak;
        public final StyleProperty<RuleVisibility> visibility;
        public final StyleProperty<RuleInset> capStart, capEnd, junctionStart, junctionEnd;

        private Axis(String axis) {
            String p = axis + "-rule-";
            width = StylePropertyRegistry.create(p + "width", widthInitial(), raw -> list(raw, GapDecoration::oneWidth))
                    .setAllowTransition(true)
                    // Whole pixels are the element's to ask for: wholeWidths
                    .setInterpolator(GapDecoration::blendWidths);
            style = StylePropertyRegistry.create(p + "style", styleInitial(), raw -> list(raw, GapDecoration::oneStyle));
            color = StylePropertyRegistry.create(p + "color", colorInitial(), raw -> list(raw, GapDecoration::oneColor))
                    .setAllowTransition(true).setInterpolator(GapDecoration::blendColors);
            ruleBreak = StylePropertyRegistry.create(p + "break", RuleBreak.class, RuleBreak.NORMAL);
            visibility = StylePropertyRegistry.create(p + "visibility-items", RuleVisibility.class, RuleVisibility.NORMAL);
            capStart = inset(p + "inset-cap-start");
            capEnd = inset(p + "inset-cap-end");
            junctionStart = inset(p + "inset-junction-start");
            junctionEnd = inset(p + "inset-junction-end");
        }
    }

    /** Loads the class: the registry calls it, so these names register with every other property. */
    public static void register() {
    }

    public static final Axis COLUMN = new Axis("column");
    public static final Axis ROW = new Axis("row");

    public static final StyleProperty<RuleOverlap> OVERLAP =
            StylePropertyRegistry.create("rule-overlap", RuleOverlap.class, RuleOverlap.ROW_OVER_COLUMN);

    private static StyleProperty<RuleInset> inset(String name) {
        return StylePropertyRegistry.create(name, RuleInset.class, RuleInset.ZERO,
                        raw -> new FontRelativeValue<>(raw, RuleInset::parse))
                .setAllowTransition(true).setInterpolator(GapDecoration::blend);
    }

    private static RuleList<CssLength> blendWidths(RuleList<CssLength> from, RuleList<CssLength> to, float t) {
        RuleList<CssLength> mixed = RuleList.blend(from, to, (a, b) -> a.unit() != b.unit() && a.value() != 0f
                && b.value() != 0f ? null : new CssLength(Math.max(0f, a.value() + (b.value() - a.value()) * t),
                a.value() == 0f ? b.unit() : a.unit()), CssLength::toString);
        return mixed != null ? mixed : t < 0.5f ? from : to;
    }

    /**
     * One rule list added to another, entry by entry, for {@code animation-composition}; {@code over} where the two
     * have nothing to add.
     *
     * <pre>{@code
     * GapDecoration.add(oneWidthList("10px"), oneWidthList("10px"));   // 20px
     * }</pre>
     */
    @SuppressWarnings("unchecked")
    public static RuleList<?> add(RuleList<?> under, RuleList<?> over) {
        if (over.first() instanceof CssLength) {
            RuleList<CssLength> sum = RuleList.blend((RuleList<CssLength>) under, (RuleList<CssLength>) over,
                    (a, b) -> a.unit() == b.unit() ? new CssLength(a.value() + b.value(), b.unit()) : null,
                    CssLength::toString);
            return sum != null ? sum : over;
        }
        if (over.first() instanceof StyleColor) {
            RuleList<StyleColor> sum = RuleList.blend((RuleList<StyleColor>) under, (RuleList<StyleColor>) over,
                    StyleColor::add, GapDecoration::written);
            return sum != null ? sum : over;
        }
        return over;
    }

    private static boolean listed(RuleList<?> list) {
        return list.items().size() > 1 || list.items().get(0).values().size() > 1;
    }

    /**
     * A blended rule width in the whole pixels a browser computes it in, one for anything between none and one; any other
     * value as it is. A row rule's widths and a list's are, a lone column rule's is not.
     *
     * <pre>{@code
     * if (element.getStyle().wholePixels()) value = GapDecoration.wholeWidths(property, value);
     * }</pre>
     */
    @SuppressWarnings("unchecked")
    public static <T> T wholeWidths(StyleProperty<?> property, T value) {
        boolean row = property == ROW.width;
        if (!row && property != COLUMN.width) return value;
        RuleList<CssLength> widths = (RuleList<CssLength>) value;
        if (!row && !listed(widths)) return value;
        RuleList<CssLength> whole = RuleList.blend(widths, widths, (a, b) -> whole(a), CssLength::toString);
        return whole != null ? (T) whole : value;
    }

    private static CssLength whole(CssLength width) {
        if (width.unit() != CssLength.Unit.PX) return width;
        float value = width.value();
        // Half a hundredth below a whole pixel is that pixel, not the one under it
        return new CssLength(value <= 0f ? 0f : value < 1f ? 1f : (float) Math.floor(value + 0.005f), width.unit());
    }

    private static RuleList<StyleColor> blendColors(RuleList<StyleColor> from, RuleList<StyleColor> to, float t) {
        RuleList<StyleColor> mixed = RuleList.blend(from, to, (a, b) -> StyleColor.lerp(a, b, t), GapDecoration::written);
        return mixed != null ? mixed : t < 0.5f ? from : to;
    }

    private static String written(StyleColor color) {
        if (color.isCurrentColor()) return "currentcolor";
        int argb = color.literalArgb(), alpha = argb >>> 24;
        String rgb = (argb >> 16 & 0xFF) + ", " + (argb >> 8 & 0xFF) + ", " + (argb & 0xFF);
        return alpha == 0xFF ? "rgb(" + rgb + ")" : "rgba(" + rgb + ", " + alpha / 255f + ")";
    }

    /** As a length and a percentage blend; {@code overlap-join} changes halfway. */
    private static RuleInset blend(RuleInset from, RuleInset to, float t) {
        if (from.overlapJoin() || to.overlapJoin()) return t < 0.5f ? from : to;
        // A plain zero takes the other end's unit, so 0 towards -40% starts at 0%
        LengthPercent a = from.length(), b = to.length();
        if (a.equals(LengthPercent.ZERO) && b.percent) a = LengthPercent.percent(0f);
        if (b.equals(LengthPercent.ZERO) && a.percent) b = LengthPercent.percent(0f);
        return new RuleInset(LengthPercent.lerp(a, b, t), false);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> StyleValue<RuleList<T>> list(String raw, java.util.function.Function<String, T> one) {
        return StyleValue.of(raw, RuleList.parse(raw, one));
    }

    private static RuleList<CssLength> widthInitial() {
        return RuleList.of(new CssLength(3f, CssLength.Unit.PX), "3px");
    }

    private static RuleList<OutlineStyle> styleInitial() {
        return RuleList.of(OutlineStyle.NONE, "none");
    }

    private static RuleList<StyleColor> colorInitial() {
        return RuleList.of(StyleColor.CURRENT, "currentcolor");
    }

    /** A {@code <line-width>}: {@code thin}, {@code medium}, {@code thick} or a non-negative length. */
    public static CssLength oneWidth(String raw) {
        CssLength length = CssLength.parse(LineWidthKeywords.pixels(raw));
        return length == null || length.unit() == CssLength.Unit.PERCENT || length.value() < 0f ? null : length;
    }

    /** A {@code <line-style>}: {@code hidden} is {@code none}, {@code auto} is not one. */
    public static OutlineStyle oneStyle(String raw) {
        String word = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (word.equals("hidden")) return OutlineStyle.NONE;
        if (word.equals("auto")) return null;
        try {
            return OutlineStyle.valueOf(word.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    /** A {@code <color>} or {@code currentcolor}. */
    public static StyleColor oneColor(String raw) {
        if (raw.trim().equalsIgnoreCase("currentcolor")) return StyleColor.CURRENT;
        Integer argb = ColorValue.parseCssColor(raw);
        return argb == null ? null : StyleColor.of(argb);
    }
}
