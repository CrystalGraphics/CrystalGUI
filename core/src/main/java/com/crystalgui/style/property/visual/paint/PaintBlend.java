package com.crystalgui.style.property.visual.paint;

import com.crystalgraphics.api.material.CgBlendMode;

import java.util.Locale;

import javax.annotation.Nullable;

/**
 * How one paint lands on what is under it, written with Compositing 2's {@code <blend-mode>} names and, ours,
 * Photoshop's: on a fill or stroke layer, a shadow, an element ({@code mix-blend-mode}) and its background layers.
 *
 * <pre>{@code
 * .tinted { stroke-color: #6A3FA0; stroke-width: 3px; stroke-blend-mode: multiply; }
 * .leak   { text-shadow: 0 0 8px #FF9040 screen; }
 * .recolour { mix-blend-mode: color; }
 * }</pre>
 *
 * <ul>
 *   <li>It blends with what the UI has drawn into the same layer. Over a see-through part, such as the game behind a
 *       page, the paint draws as {@code normal}.</li>
 * </ul>
 */
public enum PaintBlend {
    /** Over what is under it, by its alpha. */
    NORMAL(CgBlendMode.ALPHA),
    /** Added to what is under it: a glow, a hologram. */
    PLUS_LIGHTER(CgBlendMode.ADDITIVE),
    MULTIPLY(CgBlendMode.MULTIPLY),
    SCREEN(CgBlendMode.SCREEN),
    OVERLAY(CgBlendMode.OVERLAY),
    DARKEN(CgBlendMode.DARKEN),
    LIGHTEN(CgBlendMode.LIGHTEN),
    COLOR_DODGE(CgBlendMode.COLOR_DODGE),
    COLOR_BURN(CgBlendMode.COLOR_BURN),
    HARD_LIGHT(CgBlendMode.HARD_LIGHT),
    SOFT_LIGHT(CgBlendMode.SOFT_LIGHT),
    DIFFERENCE(CgBlendMode.DIFFERENCE),
    EXCLUSION(CgBlendMode.EXCLUSION),
    HUE(CgBlendMode.HUE),
    SATURATION(CgBlendMode.SATURATION),
    COLOR(CgBlendMode.COLOR),
    LUMINOSITY(CgBlendMode.LUMINOSITY),
    LINEAR_BURN(CgBlendMode.LINEAR_BURN),
    LINEAR_DODGE(CgBlendMode.LINEAR_DODGE),
    VIVID_LIGHT(CgBlendMode.VIVID_LIGHT),
    LINEAR_LIGHT(CgBlendMode.LINEAR_LIGHT),
    PIN_LIGHT(CgBlendMode.PIN_LIGHT),
    HARD_MIX(CgBlendMode.HARD_MIX),
    SUBTRACT(CgBlendMode.SUBTRACT_COLOUR),
    DIVIDE(CgBlendMode.DIVIDE),
    DARKER_COLOR(CgBlendMode.DARKER_COLOR),
    LIGHTER_COLOR(CgBlendMode.LIGHTER_COLOR);

    private final CgBlendMode mode;
    private final String css = name().toLowerCase(Locale.ROOT).replace('_', '-');

    PaintBlend(CgBlendMode mode) {
        this.mode = mode;
    }

    /** The engine's mode a step draws with. */
    public CgBlendMode mode() {
        return mode;
    }

    /** As CSS writes it: {@code plus-lighter}. */
    public String css() {
        return css;
    }

    /** {@code css} as a blend, or null when it names none. */
    @Nullable
    public static PaintBlend parse(String css) {
        String name = css.trim().toLowerCase(Locale.ROOT);
        for (PaintBlend blend : values()) {
            if (blend.css.equals(name)) return blend;
        }
        return null;
    }
}
