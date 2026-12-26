package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code font-style}: upright, {@code italic}, or {@code oblique} at an angle.
 *
 * <pre>{@code
 * .note  { font-style: italic; }            // the family's italic face, else the upright one leaned 14 degrees
 * .wind  { font-style: oblique 20deg; }      // the upright face leaned 20 degrees to the right
 * .back  { font-style: oblique -10deg; }     // to the left
 * }</pre>
 *
 * <p>{@code italic} asks for the family's italic face, a separately drawn design. {@code oblique} asks for the upright
 * one leaned: a variable font with a {@code slnt} axis leans it itself, and any other face is sheared at that angle.
 * A face with no italic is sheared too, by Chromium's 14 degrees.</p>
 *
 * <ul>
 *   <li>Angles go from -90 to 90 degrees, positive leaning right; {@code oblique} alone is 14.</li>
 *   <li>It animates as Blink does: between {@code normal} and angles the lean changes smoothly, {@code normal}
 *       being 0 degrees, and {@code italic} changes halfway.</li>
 * </ul>
 *
 * @param italic whether this is {@code italic}
 * @param angle  {@code oblique}'s angle in degrees; 0 for {@code normal} and {@code italic}
 */
public record FontStyle(boolean italic, float angle) {

    /** {@code oblique} with no angle: 14 degrees. */
    public static final float DEFAULT_OBLIQUE = 14f;

    public static final FontStyle NORMAL = new FontStyle(false, 0f);
    public static final FontStyle ITALIC = new FontStyle(true, 0f);
    public static final FontStyle OBLIQUE = new FontStyle(false, DEFAULT_OBLIQUE);

    public FontStyle {
        if (!(angle >= -90f && angle <= 90f)) throw new IllegalArgumentException("an oblique angle is -90 to 90: " + angle);
        if (italic && angle != 0f) throw new IllegalArgumentException("italic has no angle");
    }

    /** {@code oblique angle}; 0 is {@link #NORMAL}. */
    public static FontStyle oblique(float angle) {
        return angle == 0f ? NORMAL : angle == DEFAULT_OBLIQUE ? OBLIQUE : new FontStyle(false, angle);
    }

    /** Whether the text leans at all. */
    public boolean isSlanted() {
        return italic || angle != 0f;
    }

    /** As CSS writes it: {@code normal}, {@code italic}, {@code oblique} or {@code oblique <angle>deg}. */
    public String css() {
        if (italic) return "italic";
        if (angle == 0f) return "normal";
        if (angle == DEFAULT_OBLIQUE) return "oblique";
        return "oblique " + (angle == Math.rint(angle) ? String.valueOf((int) angle) : String.valueOf(angle)) + "deg";
    }

    /**
     * Between two styles, as Blink animates them ({@code CSSFontStyleInterpolationType}, BSD-3-Clause): angles, and
     * {@code normal} as 0 degrees, change smoothly; anything with {@code italic} changes halfway.
     */
    public static FontStyle interpolate(FontStyle from, FontStyle to, float t) {
        if (from.italic || to.italic) return t < 0.5f ? from : to;
        // An easing that overshoots stops at the angles there are
        return oblique(Math.max(-90f, Math.min(90f, from.angle + (to.angle - from.angle) * t)));
    }
}
