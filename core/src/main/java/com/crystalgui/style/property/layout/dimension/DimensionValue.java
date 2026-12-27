package com.crystalgui.style.property.layout.dimension;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.AnchorExpression;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import dev.vfyjxf.taffy.style.TaffyDimension;

import javax.annotation.Nullable;

/**
 * Parses CSS TaffyDimension syntax.
 *
 * Supported syntax:
 * <pre>
 * auto                  // Auto sizing
 * 100px or 100          // Absolute length
 * 50%                   // Percentage
 * 1.5em                 // Multiple of the element's own font size — see FontRelative
 * </pre>
 */
public class DimensionValue extends StyleValue<TaffyDimension> implements FontRelative<TaffyDimension> {

    /** The {@code em} multiple, or {@code NaN} for every other kind of value. @see FontRelative */
    private final float emMultiple;

    public DimensionValue(String rawValue) {
        super(rawValue);
        this.emMultiple = FontRelative.multipleIn(rawValue);
        this.mixesEm = Float.isNaN(emMultiple) && rawValue.indexOf('(') >= 0 && FontRelative.mentionsEm(rawValue)
                && isMath(rawValue.trim().toLowerCase(Locale.ROOT));
    }

    private static boolean isMath(String value) {
        return value.startsWith("calc-size(") || CssMath.is(value);
    }

    /** {@code em} inside a mix, as in {@code calc(100% - 2em)}: pixels first, then the mix. Asked every frame. */
    private final boolean mixesEm;

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(emMultiple) || mixesEm;
    }

    @Override
    public TaffyDimension resolveAgainst(float fontSize) {
        return mixesEm ? parse(FontRelative.inPixels(rawValue, fontSize))
                : TaffyDimension.length(emMultiple * fontSize);
    }

    @Override
    protected @Nullable TaffyDimension doCompute(String rawValue) {
        // With no element, an `em` in a mix is the reference size's, as one alone is
        return parse(mixesEm ? FontRelative.inPixels(rawValue, FontRelative.REFERENCE_FONT_SIZE) : rawValue);
    }

    public static TaffyDimension parse(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return TaffyDimension.AUTO;
        }

        // A size takes anchor-size() alone; before lowercasing, which an anchor's name may not be
        if (AnchorExpression.mentions(rawValue)) {
            AnchorExpression anchored = AnchorExpression.parse(rawValue);
            return anchored == null || !anchored.onlySizes() ? null : TaffyDimension.calc(anchored);
        }

        String trimmed = rawValue.trim().toLowerCase();
        if (trimmed.startsWith("calc-size(") && trimmed.endsWith(")")) return calcSize(trimmed);

        try {
            // Check for auto keyword
            switch (trimmed) {
                case "auto" -> {
                    return TaffyDimension.AUTO;
                }
                case "fit-content" -> {
                    return TaffyDimension.FIT_CONTENT;
                }
                case "stretch" -> {
                    return TaffyDimension.STRETCH;
                }
                case "max-content" -> {
                    return TaffyDimension.MAX_CONTENT;
                }
                case "min-content" -> {
                    return TaffyDimension.MIN_CONTENT;
                }
            }

            CssLength length = CssLength.parse(trimmed);
            if (length == null) {
                CalcExpression mixed = CssMath.mixed(trimmed);
                return mixed == null ? null : TaffyDimension.calc(mixed);
            }
            return switch (length.unit()) {
                case PX -> TaffyDimension.length(length.value());
                case PERCENT -> TaffyDimension.percent(length.fraction());
                // Against the reference size; the per-element answer is resolveAgainst, from StyleEngine.
                case EM -> TaffyDimension.length(length.value() * FontRelative.REFERENCE_FONT_SIZE);
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * {@code calc-size(<basis>, <calc>)}; null for anything else. {@code size} stands for the basis. A basis of
     * {@code any} has no size to name, and one that is itself a {@code calc-size()} is worked out first and handed to
     * the outer calculation.
     */
    @Nullable
    private static TaffyDimension calcSize(String text) {
        String[] parts = arguments(text);
        if (parts == null) return null;
        String basisText = parts[0], written = parts[1];
        boolean nested = basisText.startsWith("calc-size(") && basisText.endsWith(")");
        // A bare number is no size, `0` included
        if (BARE.matcher(basisText).matches()) return null;
        boolean any = basisText.equals("any");
        if (any && SIZE.matcher(written).find()) return null;
        // Always: `sign(size) * size` starts with a function and is more than it
        CalcSize.Calculation calculation = CssMath.ofSize("calc(" + written + ")");
        if (calculation == null) return null;
        int spread = occurrences(written);
        if (any) return TaffyDimension.calc(new CalcSize(text, null, calculation, spread));
        // Never by putting the inner text where `size` stands: that doubles with every level that says it twice
        TaffyDimension basis = nested ? calcSize(basisText)
                : basisText.equals("content") ? TaffyDimension.content() : parse(basisText);
        if (basis == null) return null;
        if (CalcSize.is(basis)) {
            CalcSize inner = (CalcSize) basis.getCalcExpression();
            CalcSize.Calculation size = inner.calculation();
            return TaffyDimension.calc(new CalcSize(text, inner.basis(),
                    (px, container) -> calculation.resolve(size.resolve(px, container), container),
                    (int) Math.min((long) spread * inner.spread(), Integer.MAX_VALUE)));
        }
        // Nothing to measure, `size` is known from the containing block. A length is `any`; a percentage keeps no keyword
        if (basis.isLength() || basis.isPercent() || basis.isCalc()) {
            return TaffyDimension.calc(new CalcSize(text, basis.isLength() ? null : basis,
                    (px, container) -> calculation.resolve(sizeOf(basis, container), container), spread));
        }
        return TaffyDimension.calc(new CalcSize(text, basis, calculation, spread));
    }

    private static float sizeOf(TaffyDimension definite, float container) {
        if (definite.isLength()) return definite.getValue();
        return definite.isPercent() ? definite.getValue() * container : definite.getCalcExpression().resolve(container);
    }

    /** How often {@code size} stands in {@code written}; at least once, so nesting one multiplies. */
    private static int occurrences(String written) {
        int count = 0;
        for (Matcher found = SIZE.matcher(written); found.find(); ) count++;
        return Math.max(1, count);
    }

    private static final Pattern BARE = Pattern.compile("[+-]?[\\d.]+");

    private static final Pattern SIZE = Pattern.compile("\\bsize\\b");

    /** The two arguments of a {@code calc-size()}, or null. */
    @Nullable
    private static String[] arguments(String text) {
        String inner = text.substring("calc-size(".length(), text.length() - 1);
        int comma = -1, depth = 0;
        for (int i = 0; i < inner.length() && comma < 0; i++) {
            char c = inner.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth == 0) comma = i;
        }
        if (comma < 0) return null;
        String basis = inner.substring(0, comma).trim(), written = inner.substring(comma + 1).trim();
        return basis.isEmpty() || written.isEmpty() ? null : new String[] {basis, written};
    }

    // ==================== Serialization to CSS String ====================

    public static String toString(TaffyDimension value) {
        if (value == null || value.isAuto()) {
            return "auto";
        }
        if (value.isContent()) return "content"; // flex-basis alone takes it, so parse() doesn't

        if (value.isLength()) {
            return value.getValue() + "px";
        }

        if (value.isPercent()) {
            // Convert 0.0-1.0 to 0-100
            return (value.getValue() * 100) + "%";
        }

        if (value.isCalc()) return value.getCalcExpression().toString();

        return "auto";
    }
}
