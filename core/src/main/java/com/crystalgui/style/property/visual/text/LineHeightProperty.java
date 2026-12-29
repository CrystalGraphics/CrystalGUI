package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleProperty;

/**
 * {@code line-height}: {@code normal}, a multiplier or a height — see {@link LineHeightValue} for how each is kept.
 *
 * <p>Transitionable, with the interpolator guarded against the {@code normal} sentinel: {@code NaN}
 * poisons arithmetic, so blending into or out of it would produce a {@code NaN} line box for the whole
 * transition rather than a smooth one. Snapping at the halfway point is the same fallback the engine
 * uses everywhere two values have no meaningful intermediate, and it matches
 * {@code AutoFloatProperty}, which faced this exact problem for {@code flex} and {@code aspect-ratio}.</p>
 */
public class LineHeightProperty extends StyleProperty<Float> {

    public LineHeightProperty(String name, float initialValue) {
        super(name, Float.class, initialValue, LineHeightValue::new);
        setAllowTransition(true);
        setInterpolator(LineHeightProperty::interpolate);
        setNegativeCoded(true);
    }

    private static float interpolate(float from, float to, float interpolation) {
        // `normal` is font-derived and a number is font-size-derived; there is no continuum between
        // them, and NaN would contaminate every intermediate anyway.
        // Nor between a multiplier and pixels, without a font size
        // Pixels are kept negative, none of them as -0
        boolean pixels = Math.copySign(1f, from) < 0f;
        if (LineHeightValue.isNormal(from) || LineHeightValue.isNormal(to) || pixels != Math.copySign(1f, to) < 0f) {
            return interpolation < 0.5f ? from : to;
        }
        float mixed = from + (to - from) * interpolation;
        // An overshoot stops at no height, on whichever side of zero this kind is kept
        return pixels ? Math.min(-0f, mixed) : Math.max(0f, mixed);
    }
}
