package com.crystalgui.style.property.visual.text;

/**
 * CSS {@code font-weight}: how heavy the text is drawn, a number from 1 to 1000. {@code normal} is 400 and
 * {@code bold} 700.
 *
 * <pre>{@code
 * label.getStyle().getGeneralGroup().fontWeight(FontWeight.BOLD);
 * label.getStyle().getGeneralGroup().fontWeight(FontWeight.of(550));   // between regular and bold
 * }</pre>
 *
 * <p>A variable font draws every weight, on its {@code wght} axis: the IBM Plex Sans that ships does, from 100 to
 * 700. A family with only regular and bold faces draws 600 and above bold and the rest regular, as CSS's matching
 * does, and a family with no bold face is emboldened from 600 up.</p>
 *
 * <ul>
 *   <li>It animates as a number, so a {@code transition: font-weight} goes through every weight between.</li>
 *   <li>A sheet's {@code bolder} and {@code lighter} are worked out from the parent's weight; there is no constant for
 *       them.</li>
 * </ul>
 *
 * @param value from 1 to 1000
 */
public record FontWeight(float value) {

    public static final FontWeight NORMAL = new FontWeight(400f);
    public static final FontWeight BOLD = new FontWeight(700f);

    public FontWeight {
        if (!(value >= 1f && value <= 1000f)) {
            throw new IllegalArgumentException("font-weight is from 1 to 1000: " + value);
        }
    }

    /** The weight {@code value}, 1 to 1000. */
    public static FontWeight of(float value) {
        return value == 400f ? NORMAL : value == 700f ? BOLD : new FontWeight(value);
    }

    /** Whether a family with only regular and bold faces draws this weight bold: 600 and above. */
    public boolean isBold() {
        return value >= 600f;
    }

    /** As CSS writes it: {@code normal}, {@code bold}, else the number. */
    public String css() {
        if (value == 400f) return "normal";
        if (value == 700f) return "bold";
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
    }

    /** Between two weights, as CSS animates one: by number, and past an end only as far as 1 or 1000. */
    public static FontWeight interpolate(FontWeight from, FontWeight to, float t) {
        return of(Math.max(1f, Math.min(1000f, from.value + (to.value - from.value) * t)));
    }
}
