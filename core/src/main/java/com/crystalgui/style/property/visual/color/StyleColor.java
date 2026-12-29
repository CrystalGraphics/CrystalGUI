package com.crystalgui.style.property.visual.color;

import com.crystalgraphics.api.paint.CgColor;

import java.util.regex.Pattern;

/**
 * A computed CSS {@code <color>} that may be {@code currentcolor}, including part-way through a transition
 * between the two.
 *
 * <pre>{@code
 * StyleColor black = StyleColor.of(0xFF000000);
 * StyleColor half = StyleColor.lerp(black, StyleColor.CURRENT, 0.5f);   // half black, half currentcolor
 * int argb = half.resolve(elementColor);                                 // paint time, never earlier
 * }</pre>
 *
 * <p>Blink's {@code StyleColor} and {@code InterpolableColor} in one value: premultiplied channels on a
 * 0-255 scale, plus a weight of {@code currentcolor}. CSS keeps {@code currentcolor} unresolved in the
 * computed value, so an inherited colour takes the colour of the element that paints it; and a transition
 * between {@code black} and {@code currentcolor} is a mix of the two, which no single ARGB can hold. The
 * resolved colour is {@code (red, green, blue, alpha) + currentColor * premultiplied(element colour)},
 * clamped when painted. Channels are doubles so a transition lands on a whole level where CSS says it
 * does.</p>
 */
public record StyleColor(double red, double green, double blue, double alpha, double currentColor, boolean modern) {

    /** A colour of the legacy sRGB forms: {@code rgb()}, {@code hsl()}, a hex or a name. */
    public StyleColor(double red, double green, double blue, double alpha, double currentColor) {
        this(red, green, blue, alpha, currentColor, false);
    }

    private static final Pattern MODERN = Pattern.compile(
            "(?i)\\s*(?:(?:(?:ok)?(?:lab|lch)|color|color-mix)\\(|(?:rgb|hsl|hwb)a?\\(\\s*from\\s).*");

    /** {@code currentcolor}. */
    public static final StyleColor CURRENT = new StyleColor(0.0, 0.0, 0.0, 0.0, 1.0);

    /** {@code transparent}: transparent black, and no share of {@code currentcolor}. */
    public static final StyleColor TRANSPARENT = new StyleColor(0.0, 0.0, 0.0, 0.0, 0.0);

    /**
     * A transition's progress arrives as a float, which is up to 1.2e-8 off the decimal progress CSS
     * resolves at; on a level exactly half way that flips the rounding. A hundred-thousandth of a level
     * absorbs it and moves nothing else.
     */
    private static final double PROGRESS_SLOP = 1.0e-5;

    /** A literal colour, straight ARGB. */
    public static StyleColor of(int argb) {
        double a = (argb >>> 24) & 0xFF;
        return new StyleColor(
                ((argb >>> 16) & 0xFF) * a / 255.0,
                ((argb >>> 8) & 0xFF) * a / 255.0,
                (argb & 0xFF) * a / 255.0,
                a, 0.0);
    }

    /**
     * The colour {@code css} came to. One written as {@code lab()}, {@code lch()}, {@code oklab()}, {@code oklch()},
     * {@code color()} or {@code color-mix()}, or as a relative colour, blends in OKLab, as CSS Color 4 has it:
     *
     * <pre>{@code
     * StyleColor white = StyleColor.written("color(srgb 1 1 1)", 0xFFFFFFFF);
     * StyleColor.lerp(StyleColor.of(0xFF000000), white, 0.3f);   // #2e2e2e, where two legacy colours give #4d4d4d
     * }</pre>
     */
    public static StyleColor written(String css, int argb) {
        StyleColor colour = of(argb);
        if (!MODERN.matcher(css).matches()) return colour;
        return new StyleColor(colour.red, colour.green, colour.blue, colour.alpha, 0.0, true);
    }

    /** The colour to paint, straight ARGB, with {@code currentcolor} resolved against {@code currentArgb}. */
    public int resolve(int currentArgb) {
        double ca = (currentArgb >>> 24) & 0xFF;
        double r = red + currentColor * ((currentArgb >>> 16) & 0xFF) * ca / 255.0;
        double g = green + currentColor * ((currentArgb >>> 8) & 0xFF) * ca / 255.0;
        double b = blue + currentColor * (currentArgb & 0xFF) * ca / 255.0;
        return pack(r, g, b, alpha + currentColor * ca);
    }

    /** Whether this is exactly {@code currentcolor}. */
    public boolean isCurrentColor() {
        return currentColor == 1.0 && red == 0.0 && green == 0.0 && blue == 0.0 && alpha == 0.0;
    }

    /** The literal part, straight ARGB; {@code currentcolor}'s share is left out. */
    public int literalArgb() {
        return pack(red, green, blue, alpha);
    }

    /**
     * One colour added to another, premultiplied, as {@code animation-composition: add} sums them: null where either
     * holds {@code currentcolor}, which has no channels to add yet.
     *
     * <pre>{@code
     * StyleColor.addArgb(0xFF808080, 0x66FF0000);   // 0xFFE68080: 40% red on grey
     * }</pre>
     */
    public static StyleColor add(StyleColor under, StyleColor over) {
        if (under.currentColor != 0.0 || over.currentColor != 0.0) return null;
        return of(addArgb(under.literalArgb(), over.literalArgb()));
    }

    /** {@link #add} of two ARGB colours. */
    public static int addArgb(int under, int over) {
        int underAlpha = under >>> 24, overAlpha = over >>> 24;
        int alpha = Math.min(255, underAlpha + overAlpha);
        if (alpha == 0) return 0;
        int sum = alpha << 24;
        for (int shift = 0; shift < 24; shift += 8) {
            int premultiplied = ((under >>> shift) & 0xFF) * underAlpha + ((over >>> shift) & 0xFF) * overAlpha;
            sum |= Math.min(255, Math.round(premultiplied / (float) alpha)) << shift;
        }
        return sum;
    }

    /** CSS Color 4 interpolation: premultiplied, with {@code currentcolor}'s weight carried alongside. */
    public static StyleColor lerp(StyleColor from, StyleColor to, float t) {
        boolean modern = from.modern || to.modern;
        // A share of currentcolor has no colour yet to take to OKLab
        if (modern && from.currentColor == 0.0 && to.currentColor == 0.0) return oklab(from, to, t);
        return new StyleColor(
                lerp(from.red, to.red, t),
                lerp(from.green, to.green, t),
                lerp(from.blue, to.blue, t),
                lerp(from.alpha, to.alpha, t),
                lerp(from.currentColor, to.currentColor, t), modern);
    }

    private static StyleColor oklab(StyleColor from, StyleColor to, float t) {
        double alpha = Math.max(0.0, Math.min(255.0, lerp(from.alpha, to.alpha, t)));
        if (alpha <= 0.0) return new StyleColor(0.0, 0.0, 0.0, 0.0, 0.0, true);
        float[] a = CgColor.argb(from.literalArgb()).toOklab(), b = CgColor.argb(to.literalArgb()).toOklab();
        float[] mixed = new float[3];
        for (int i = 0; i < 3; i++) mixed[i] = (float) (lerp(a[i] * from.alpha, b[i] * to.alpha, t) / alpha);
        int argb = CgColor.oklabArgb(mixed[0], mixed[1], mixed[2], (float) (alpha / 255.0));
        StyleColor colour = of(argb);
        return new StyleColor(colour.red, colour.green, colour.blue, colour.alpha, 0.0, true);
    }

    /** The literal part as CSS that reads back as this colour; {@code currentcolor}'s share is left out. */
    public String css() {
        int argb = literalArgb();
        if (!modern) return CgColor.toHex(argb);
        float a = (argb >>> 24) / 255f;
        return "color(srgb " + (argb >> 16 & 0xFF) / 255f + " " + (argb >> 8 & 0xFF) / 255f + " " + (argb & 0xFF) / 255f
                + (a == 1f ? ")" : " / " + a + ")");
    }

    /**
     * Alpha is clamped BEFORE dividing, as CSS resolves an extrapolated colour: a transition run past its
     * end brightens rather than holding still.
     */
    private static int pack(double r, double g, double b, double a) {
        double alpha = Math.max(0.0, Math.min(255.0, a));
        if (alpha <= 0.0) return 0;
        return ((int) Math.round(alpha + PROGRESS_SLOP) << 24)
                | (channel(r * 255.0 / alpha) << 16)
                | (channel(g * 255.0 / alpha) << 8)
                | channel(b * 255.0 / alpha);
    }

    private static int channel(double level) {
        return (int) Math.max(0, Math.min(255, Math.round(level + PROGRESS_SLOP)));
    }

    private static double lerp(double from, double to, double t) {
        return from + (to - from) * t;
    }
}
