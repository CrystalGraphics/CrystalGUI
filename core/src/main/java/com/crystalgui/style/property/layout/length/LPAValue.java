package com.crystalgui.style.property.layout.length;

import java.util.Locale;
import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.AnchorExpression;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;

import javax.annotation.Nullable;

public class LPAValue extends StyleValue<LengthPercentageAuto>
        implements FontRelative<LengthPercentageAuto> {

    /** The {@code em} multiple, or {@code NaN} for every other kind of value. @see FontRelative */
    private final float emMultiple;

    public LPAValue(String rawValue) {
        super(rawValue);
        this.emMultiple = FontRelative.multipleIn(rawValue);
        this.mixesEm = Float.isNaN(emMultiple) && rawValue.indexOf('(') >= 0 && FontRelative.mentionsEm(rawValue)
                && CssMath.is(rawValue.trim().toLowerCase(Locale.ROOT));
    }

    /** {@code em} inside a mix, as in {@code calc(100% - 2em)}: pixels first, then the mix. Asked every frame. */
    private final boolean mixesEm;

    @Override
    public boolean isFontRelative() {
        return !Float.isNaN(emMultiple) || mixesEm;
    }

    @Override
    public LengthPercentageAuto resolveAgainst(float fontSize) {
        return mixesEm ? parse(FontRelative.inPixels(rawValue, fontSize))
                : LengthPercentageAuto.length(emMultiple * fontSize);
    }

    @Override
    protected @Nullable LengthPercentageAuto doCompute(String rawValue) {
        // With no element, an `em` in a mix is the reference size's, as one alone is
        return parse(mixesEm ? FontRelative.inPixels(rawValue, FontRelative.REFERENCE_FONT_SIZE) : rawValue);
    }

    public static LengthPercentageAuto parse(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return LengthPercentageAuto.auto();
        }

        // Before lowercasing, which an anchor's name may not be
        if (AnchorExpression.mentions(rawValue)) {
            AnchorExpression anchored = AnchorExpression.parse(rawValue);
            return anchored == null ? null : LengthPercentageAuto.calc(anchored);
        }

        String trimmed = rawValue.trim().toLowerCase();

        try {
            // Check for keywords
            return switch (trimmed) {
                case "auto" -> LengthPercentageAuto.auto();
                case "min-content" -> LengthPercentageAuto.minContent();
                case "max-content" -> LengthPercentageAuto.maxContent();
                case "fit-content" -> LengthPercentageAuto.fitContent();
                case "stretch" -> LengthPercentageAuto.stretch();
                default -> {
                    CssLength length = CssLength.parse(trimmed);
                    if (length == null) {
                        CalcExpression mixed = CssMath.mixed(trimmed);
                        yield mixed == null ? null : LengthPercentageAuto.calc(mixed);
                    }
                    yield switch (length.unit()) {
                        case PX -> LengthPercentageAuto.length(length.value());
                        case PERCENT -> LengthPercentageAuto.percent(length.fraction());
                        // Against the reference size; the per-element answer is resolveAgainst, from StyleEngine.
                        case EM -> LengthPercentageAuto.length(length.value() * FontRelative.REFERENCE_FONT_SIZE);
                    };
                }
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ==================== Serialization to CSS String ====================

    public static String toString(LengthPercentageAuto value) {
        if (value == null) {
            return "auto";
        }

        return switch (value.getType()) {
            case AUTO -> "auto";
            case LENGTH -> value.getValue() + "px";
            case PERCENT -> (value.getValue() * 100) + "%";  // Convert 0.0-1.0 to 0-100
            case CALC -> value.getCalcExpression().toString();
            case MIN_CONTENT -> "min-content";
            case MAX_CONTENT -> "max-content";
            case FIT_CONTENT -> "fit-content";
            case STRETCH -> "stretch";
        };
    }
}