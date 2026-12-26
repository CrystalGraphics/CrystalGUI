package com.crystalgui.style;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One CSS {@code <length-percentage>} token: {@code px}, {@code %}, {@code em}, an absolute unit ({@code pt},
 * {@code pc}, {@code in}, {@code cm}, {@code mm}, {@code q}, read as pixels), a bare {@code 0}, and {@code calc()},
 * {@code min()}, {@code max()} or {@code clamp()} that comes to one of those ({@link CssMath}).
 *
 * <p>Every length-valued property parses through here, so the units a sheet may write are decided once.
 * A non-zero number with no unit is not a length, exactly as in CSS: {@code gap: 6} is dropped with a
 * warning, and {@code gap: 6px} is meant.</p>
 *
 * <pre>{@code
 * CssLength.parse("12px");    // 12 PX
 * CssLength.parse("50%");     // 50 PERCENT -- the number as written, not a fraction
 * CssLength.parse("1.5em");   // 1.5 EM, resolved per element (see FontRelative)
 * CssLength.parse("0");       // 0 PX
 * CssLength.parse("6");       // null: a unit is required
 * CssLength.parse("auto");    // null: keywords are the caller's
 * }</pre>
 *
 * <p>Easy to get wrong: {@link #value} of a percentage is {@code 50} for {@code 50%}. A caller wanting
 * Taffy's 0–1 fraction calls {@link #fraction()}.</p>
 */
public record CssLength(float value, Unit unit) {

    public enum Unit { PX, PERCENT, EM }

    public static final CssLength ZERO = new CssLength(0f, Unit.PX);

    // A CSS <number> then its unit. Float.parseFloat alone also takes "10f", "10d", "NaN" and "0x1p3".
    private static final Pattern TOKEN =
            Pattern.compile("([+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:e[+-]?\\d+)?)(px|%|em|ex|ch|cap|ic|lh|pt|pc|in|cm|mm|q)?");

    /** The token as a length, or null when it is not one. */
    public static @Nullable CssLength parse(@Nullable String raw) {
        if (raw == null) return null;
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (CssMath.is(text)) return CssMath.of(text);
        Matcher m = TOKEN.matcher(text);
        if (!m.matches()) return null;
        float number = Float.parseFloat(m.group(1));
        String unit = m.group(2);
        if (unit == null) return number == 0f ? ZERO : null;
        return of(number, unit);
    }

    /** {@code number} of {@code unit}, lower case, or null for a unit there is none of. */
    @Nullable
    static CssLength of(float number, String unit) {
        return switch (unit) {
            case "px" -> new CssLength(number, Unit.PX);
            case "%" -> new CssLength(number, Unit.PERCENT);
            case "em", "ic" -> new CssLength(number, Unit.EM);
            // CSS's fallbacks for units of the font's own measures
            case "ex", "ch" -> new CssLength(number * 0.5f, Unit.EM);
            case "cap" -> new CssLength(number * 0.7f, Unit.EM);
            // A normal line: a sheet's is rewritten per element first (FontUnits)
            case "lh" -> new CssLength(number * 1.2f, Unit.EM);
            // CSS's absolute units, at its 96 pixels to the inch
            case "pt" -> new CssLength(number * 96f / 72f, Unit.PX);
            case "pc" -> new CssLength(number * 16f, Unit.PX);
            case "in" -> new CssLength(number * 96f, Unit.PX);
            case "cm" -> new CssLength(number * 96f / 2.54f, Unit.PX);
            case "mm" -> new CssLength(number * 96f / 25.4f, Unit.PX);
            case "q" -> new CssLength(number * 96f / 101.6f, Unit.PX);
            default -> null;
        };
    }

    /** A percentage as Taffy's 0–1 fraction. */
    public float fraction() {
        return value / 100f;
    }

    /** {@code 12px}, {@code 50%}, {@code 1.5em}; whole numbers without a decimal point. */
    @Override
    public String toString() {
        String number = value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
        return number + switch (unit) {
            case PX -> "px";
            case PERCENT -> "%";
            case EM -> "em";
        };
    }

    /**
     * Partway between two lengths of one unit, never below zero.
     *
     * <pre>{@code CssLength.interpolate(CssLength.parse("10px"), CssLength.parse("30px"), 0.5f); // 20px}</pre>
     *
     * <p>Lengths in different units, or a negative one standing for a keyword, change halfway.
     */
    public static CssLength interpolate(CssLength from, CssLength to, float t) {
        if (from.value() < 0f || to.value() < 0f || from.unit() != to.unit()) return t < 0.5f ? from : to;
        return new CssLength(Math.max(0f, from.value() + (to.value() - from.value()) * t), from.unit());
    }
}
