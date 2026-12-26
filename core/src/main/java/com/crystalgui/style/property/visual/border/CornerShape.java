package com.crystalgui.style.property.visual.border;

import java.util.Locale;

/**
 * The curve of one rounded corner, CSS's {@code corner-shape}: a superellipse, over the size
 * {@code border-radius} gives the corner.
 *
 * <pre>{@code
 * .card  { border-radius: 24px; corner-shape: squircle; }
 * .ticket { border-radius: 12px; corner-shape: scoop; }
 * .tag   { border-radius: 0 16px; corner-shape: bevel; }
 * }</pre>
 *
 * <p>{@code k} is CSS's {@code superellipse()} argument: 1 is {@code round}, 2 {@code squircle}, 0 {@code bevel},
 * -1 {@code scoop}, and the infinities {@code square} and {@code notch}.</p>
 */
public record CornerShape(float k) {

    public static final CornerShape ROUND = new CornerShape(1f);
    public static final CornerShape SQUIRCLE = new CornerShape(2f);
    public static final CornerShape SQUARE = new CornerShape(Float.POSITIVE_INFINITY);
    public static final CornerShape BEVEL = new CornerShape(0f);
    public static final CornerShape SCOOP = new CornerShape(-1f);
    public static final CornerShape NOTCH = new CornerShape(Float.NEGATIVE_INFINITY);

    /** Past this a superellipse is within a thousandth of a radius of the square or the notch. */
    private static final float SHARP = 10f;

    /** A keyword or {@code superellipse(<number> | infinity | -infinity)}, or null. */
    public static CornerShape parse(String raw) {
        String s = raw.trim().toLowerCase(Locale.ROOT);
        switch (s) {
            case "round": return ROUND;
            case "squircle": return SQUIRCLE;
            case "square": return SQUARE;
            case "bevel": return BEVEL;
            case "scoop": return SCOOP;
            case "notch": return NOTCH;
        }
        if (!s.startsWith("superellipse(") || !s.endsWith(")")) return null;
        String inner = s.substring("superellipse(".length(), s.length() - 1).trim();
        if (inner.equals("infinity")) return SQUARE;
        if (inner.equals("-infinity")) return NOTCH;
        if (!inner.matches("[+-]?(\\d+(\\.\\d+)?|\\.\\d+)(e[+-]?\\d+)?")) return null;
        return new CornerShape(Float.parseFloat(inner));
    }

    /** The corner's own square edge: nothing curves. */
    public boolean square() {
        return k >= SHARP;
    }

    /** Whether the corner is cut into the box rather than out of it. */
    public boolean concave() {
        return k < 0f;
    }

    /** The superellipse's exponent, {@code 2^|k|}. */
    public double exponent() {
        return Math.pow(2.0, Math.min(Math.abs(k), SHARP));
    }

    /**
     * A point of the quarter curve at {@code t} from 0 to 1, as fractions of the corner's radii in from the corner:
     * from {@code (0, 1)}, on the side below it, to {@code (1, 0)}, on the side beside it.
     */
    public void point(double t, float[] into) {
        double angle = t * Math.PI / 2.0, power = 2.0 / exponent();
        double along = Math.pow(Math.max(0.0, Math.sin(angle)), power);
        // cos(90 degrees) is not quite 0, and a notch's tiny power would make most of 1 of it
        double back = t >= 1.0 ? 0.0 : Math.pow(Math.max(0.0, Math.cos(angle)), power);
        if (concave()) {
            into[0] = (float) along;
            into[1] = (float) back;
        } else {
            into[0] = (float) (1.0 - back);
            into[1] = (float) (1.0 - along);
        }
    }

    /** Whether the point {@code x, y}, as fractions of the radii in from the corner and below 1, is inside the box. */
    public boolean contains(float x, float y) {
        if (square()) return true;
        if (k <= -SHARP) return false;
        double n = exponent();
        if (concave()) return Math.pow(Math.max(0f, x), n) + Math.pow(Math.max(0f, y), n) >= 1.0;
        return Math.pow(1f - x, n) + Math.pow(1f - y, n) <= 1.0;
    }

    /**
     * How much of a border's width the curve inside it loses from its radius: all of it for round, less for a bevel,
     * whose edge is slanted, and none for a concave corner, which moves in with the border.
     */
    public float innerShrink() {
        if (concave()) return 0f;
        float bevel = 2f - (float) Math.sqrt(2.0);
        return k >= 1f ? 1f : bevel + (1f - bevel) * k;
    }

    /** CSS's interpolation: linearly in how far along the corner's diagonal the curve passes. */
    public static CornerShape lerp(CornerShape from, CornerShape to, float t) {
        // An easing that overshoots carries on past either end
        if (t == 0f) return from;
        if (t == 1f) return to;
        double s = diagonal(from.k) + (diagonal(to.k) - diagonal(from.k)) * t;
        // An overshoot past the sharpest corners stops at them
        if (s <= 0.0) return NOTCH;
        if (s >= 1.0) return SQUARE;
        double m = Math.max(1e-9, Math.min(1 - 1e-9, s >= 0.5 ? s : 1 - s));
        double k = Math.log(Math.log(0.5) / Math.log(m)) / Math.log(2.0);
        return new CornerShape((float) (s >= 0.5 ? k : -k));
    }

    private static double diagonal(float k) {
        if (k >= SHARP) return 1.0;
        if (k <= -SHARP) return 0.0;
        double s = Math.pow(0.5, 1.0 / Math.pow(2.0, Math.abs(k)));
        return k >= 0f ? s : 1.0 - s;
    }

    /** The CSS that reads back to this. */
    @Override
    public String toString() {
        if (equals(ROUND)) return "round";
        if (equals(SQUIRCLE)) return "squircle";
        if (equals(SQUARE)) return "square";
        if (equals(BEVEL)) return "bevel";
        if (equals(SCOOP)) return "scoop";
        if (equals(NOTCH)) return "notch";
        return "superellipse(" + k + ")";
    }
}
