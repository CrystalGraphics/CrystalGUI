package com.crystalgui.style.property.visual.shadow;

/**
 * Which shadow syntax a property accepts — Blink's {@code AllowInsetAndSpread}, with the one range CSS
 * gives text that it gives nothing else.
 *
 * <pre>{@code
 * ShadowList.parse("1px 1px 2px red", ShadowGrammar.TEXT_LEVEL_3);         // valid
 * ShadowList.parse("1px 1px 2px 3px red", ShadowGrammar.TEXT_LEVEL_3);     // null: no spread in Level 3
 * ShadowList.parse("1px 1px 2px 3px inset", ShadowGrammar.TEXT_LEVEL_4);   // valid
 * }</pre>
 */
public enum ShadowGrammar {
    /** CSS Text Decoration 3: {@code none | [ <color>? && <length>{2,3} ]#}. */
    TEXT_LEVEL_3(true, false, false, false, true, false, false),
    /**
     * CSS Text Decoration 4: {@code none | <shadow>#}, with a spread that may not be negative; and, ours, {@code fill},
     * {@code plus-lighter} and {@code material(<id>)} in place of the colour.
     */
    TEXT_LEVEL_4(true, true, true, true, true, true, true),
    /**
     * CSS Backgrounds 3 {@code box-shadow}: {@code none | <shadow>#}, spread of any sign; and, ours,
     * {@code material(<id>)} in place of the colour.
     */
    BOX(true, true, true, false, true, false, true),
    /**
     * Filter Effects 1 {@code drop-shadow()}: one shadow, no {@code inset}, no {@code none}; and, ours, a spread of any
     * sign. Its third length is a Gaussian's sigma, not the blur radius the others take.
     */
    DROP_SHADOW(false, false, true, false, false, false, false);

    /** Whether {@code none} and a comma-separated list are accepted. */
    public final boolean list;
    /** Whether {@code inset} is accepted, and with it a fourth length. */
    public final boolean insetAndSpread;
    /** Whether a fourth length, the spread, is accepted: also where {@code inset} is not. */
    public final boolean spread;
    /** Whether a negative spread is invalid, as CSS Text Decoration 4 makes it for text. */
    public final boolean spreadNonNegative;
    /** Whether a number with no unit is a pixel length. CSS takes only 0 without one. */
    public final boolean bareNumbers;
    /** Whether {@code fill} and a blend mode are accepted: text's alone. */
    public final boolean textPaint;
    /** Whether {@code material(<id>)} may stand where the colour does. */
    public final boolean material;

    ShadowGrammar(boolean list, boolean insetAndSpread, boolean spread, boolean spreadNonNegative, boolean bareNumbers,
                  boolean textPaint, boolean material) {
        this.bareNumbers = bareNumbers;
        this.textPaint = textPaint;
        this.material = material;
        this.list = list;
        this.insetAndSpread = insetAndSpread;
        this.spread = spread;
        this.spreadNonNegative = spreadNonNegative;
    }
}
