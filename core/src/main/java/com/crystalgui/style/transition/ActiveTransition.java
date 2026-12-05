package com.crystalgui.style.transition;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;

import javax.annotation.Nullable;

/** One in-flight state transition for a single (element, property) pair. Retargeting (e.g. rapid
 * hover on/off) replaces the map entry wholesale rather than mutating in place. */
public record ActiveTransition<T>(
        StyleProperty<T> property,
        T fromValue,
        T toValue,
        long startNanos,
        long delayNanos,
        long durationNanos,
        CgEasing easing,
        @Nullable CgUiImage.Material material
) {
    /** One with no material. */
    public ActiveTransition(StyleProperty<T> property, T fromValue, T toValue, long startNanos, long delayNanos,
                            long durationNanos, CgEasing easing) {
        this(property, fromValue, toValue, startNanos, delayNanos, durationNanos, easing, null);
    }

    /** Progress in [0,1]. 0 while still within the delay window; a zero-duration transition is
     * instantly done (1.0) the moment the delay elapses. */
    public double progress(long nowNanos) {
        long elapsed = nowNanos - startNanos - delayNanos;
        if (elapsed < 0) return 0.0;
        if (durationNanos <= 0) return 1.0;
        return Math.min(1.0, elapsed / (double) durationNanos);
    }

    public boolean isFinished(long nowNanos) {
        return progress(nowNanos) >= 1.0;
    }

    /** The value this transition should currently be showing, given the wall-clock time. */
    @SuppressWarnings("unchecked")
    public T currentValue(long nowNanos) {
        double progress = progress(nowNanos);
        float easedT = (float) easing.ease(progress);
        // Only an image property is given a material
        if (material != null) {
            if (progress <= 0.0) return fromValue;
            if (progress >= 1.0) return toValue;
            return (T) new CgUiImage.Change((CgUiImage) fromValue, (CgUiImage) toValue, easedT, material);
        }
        return property.getInterpolator().interpolate(fromValue, toValue, easedT);
    }
}
