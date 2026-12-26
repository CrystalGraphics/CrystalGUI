package com.crystalgui.style.animation;

import com.crystalgui.style.sheet.StyleRule;

import com.crystalgraphics.easing.CgEasing;
import org.jetbrains.annotations.Nullable;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * One {@code @keyframes}: its frames by offset, 0 to 1, lowest first.
 *
 * <pre>{@code
 * @keyframes pulse { from { opacity: 1; } 50% { opacity: 0.4; } to { opacity: 1; } }
 * }</pre>
 */
public record Keyframes(String name, List<Frame> frames) {

    /** Whether a frame is placed by a timeline's range, such as {@code entry 25%}. */
    public boolean ranged() {
        for (Frame frame : frames) if (frame.phase() != null) return true;
        return false;
    }

    /**
     * One frame: its offset, its declarations, and the {@code animation-timing-function} (null for the animation's own)
     * and {@code animation-composition} (null for the animation's own) written in it. They apply from this frame to the
     * next.
     */
    public record Frame(float offset, List<StyleRule.Declaration> declarations,
                        @Nullable CgEasing easing, @Nullable String composition,
                        @Nullable AnimationRange.Phase phase) {

        public Frame(float offset, List<StyleRule.Declaration> declarations) {
            this(offset, declarations, null, null, null);
        }

        public Frame(float offset, List<StyleRule.Declaration> declarations, @Nullable CgEasing easing,
                     @Nullable String composition) {
            this(offset, declarations, easing, composition, null);
        }

        /**
         * A frame from what its block declared: the last {@code animation-timing-function} and
         * {@code animation-composition} become the frame's own, and the rest are the values it sets.
         */
        @SuppressWarnings("unchecked")
        public static Frame of(float offset, List<StyleRule.Declaration> written) {
            return of(offset, null, written);
        }

        /** As {@link #of(float, List)}, at {@code offset} of a timeline's {@code phase} ({@code entry 25%}) when that is set. */
        @SuppressWarnings("unchecked")
        public static Frame of(float offset, @Nullable AnimationRange.Phase phase, List<StyleRule.Declaration> written) {
            List<StyleRule.Declaration> values = new ArrayList<>(written.size());
            CgEasing easing = null;
            String composition = null;
            for (StyleRule.Declaration declaration : written) {
                StyleProperty<?> property = declaration.property();
                // Not valid in a keyframe, as every animation timing longhand but these two
                if (property == StylePropertyRegistry.ANIMATION_DELAY_END || property.name.startsWith("transition-")) continue;
                if (property != StylePropertyRegistry.ANIMATION_TIMING_FUNCTION
                        && property != StylePropertyRegistry.ANIMATION_COMPOSITION) {
                    values.add(declaration);
                    continue;
                }
                Object computed = declaration.value() == null ? null : declaration.value().compute();
                if (!(computed instanceof List<?> list) || list.isEmpty()) continue;
                String first = String.valueOf(list.get(0));
                if (property == StylePropertyRegistry.ANIMATION_COMPOSITION) {
                    composition = first;
                } else {
                    CgEasing parsed = AnimationSpec.easing(first);
                    // `auto` in a keyframe is the animation's own easing, as it is in the animation list
                    if (parsed != null) easing = parsed;
                }
            }
            return new Frame(offset, List.copyOf(values), easing, composition, phase);
        }
    }
}
