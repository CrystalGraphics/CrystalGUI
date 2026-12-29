package com.crystalgui.style.property.visual.shadow;

import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgui.render.image.MaterialArguments;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.paint.PaintBlend;

import javax.annotation.Nullable;

/**
 * One computed CSS shadow: offsets, blur radius and spread in pixels, a colour or a material in its place
 * ({@code material(<id>)}), and {@code inset}; on text, also whether it casts from the glyph alone ({@code fill}) and
 * adds light ({@code plus-lighter}).
 *
 * <pre>{@code
 * Shadow s = Shadow.of(2f, 3f, 4f, 0f, 0xFF000000, false);     // black 2px 3px 4px
 * Shadow c = Shadow.currentColor(0f, 0f, 8f, 0f, false);        // 0 0 8px, in the element's colour
 * int argb = c.color().resolve(elementColor);                   // paint time, never earlier
 * }</pre>
 *
 * <p>Easy to get wrong: {@code blur} is the CSS blur <b>radius</b>. What a renderer blurs with is
 * {@link #sigma()}, half of it. Only in {@code drop-shadow()} is it the sigma already.</p>
 *
 * <pre>{@code
 * text-shadow: 0 0 24px 3px #FF2AA0C0 plus-lighter;        // a neon haze that adds light
 * text-shadow: -10px 0 #50A0FF99 fill;                     // cast from the glyph, not from its stroke
 * text-shadow: 0 0 12px material(mymod:aura);    // painted by a material
 * box-shadow: 0 0 12px 6px material(mymod:aura, _Speed 2);   // the same, around a box
 * }</pre>
 *
 * @param fromFill  {@code fill}: cast from the glyph's fill area alone, even where a stroke grows it
 * @param blend     how it lands on what is under it: {@code plus-lighter} adds it, {@code screen}, {@code multiply}, ...
 * @param material  {@code material(...)} paints it in place of {@link #color}, arguments and all; mid-transition, the
 *                  {@code cross-fade()} of two of one id, drawn as that material with mixed values; null for none
 */
public record Shadow(float x, float y, float blur, float spread, StyleColor color, boolean inset, boolean fromFill,
                     PaintBlend blend, @Nullable CgUiImage material, @Nullable Falloff falloff) {

    /**
     * Ours, on text's and pictures' shadows: the curve the shadow fades by ({@code contour()}), its speckle
     * ({@code noise()}) and how far it is cast from the light ({@code light()}, in place of x and y).
     *
     * <pre>{@code
     * new Shadow.Falloff(CgContour.RING, false, 0f, Float.NaN);     // contour(ring)
     * new Shadow.Falloff(null, false, 0.3f, 6f);                    // light(6px) ... noise(30%)
     * }</pre>
     */
    public record Falloff(@Nullable CgContour contour, boolean antiAliased, float noise, float lightDistance,
                          float range, float jitter, boolean precise, boolean fromCentre, boolean knockout) {

        public Falloff(@Nullable CgContour contour, boolean antiAliased, float noise, float lightDistance) {
            this(contour, antiAliased, noise, lightDistance, 1f, 0f, false, false, false);
        }

        public boolean cast() {
            return !Float.isNaN(lightDistance);
        }
    }

    public Shadow(float x, float y, float blur, float spread, StyleColor color, boolean inset, boolean fromFill,
                  PaintBlend blend, @Nullable CgUiImage material) {
        this(x, y, blur, spread, color, inset, fromFill, blend, material, null);
    }

    /** A shadow as box-shadow and drop-shadow() write it: from the whole shape, blended normally, in a colour. */
    public Shadow(float x, float y, float blur, float spread, StyleColor color, boolean inset) {
        this(x, y, blur, spread, color, inset, false, PaintBlend.NORMAL, null);
    }

    /** A shadow in a literal colour, straight ARGB. */
    public static Shadow of(float x, float y, float blur, float spread, int argb, boolean inset) {
        return new Shadow(x, y, blur, spread, StyleColor.of(argb), inset);
    }

    /** A shadow in the painting element's {@code color}, which is what an omitted colour means. */
    public static Shadow currentColor(float x, float y, float blur, float spread, boolean inset) {
        return new Shadow(x, y, blur, spread, StyleColor.CURRENT, inset);
    }

    /**
     * What a shorter shadow list is padded with: {@code transparent 0 0 0 0}, keeping the counterpart's
     * {@code inset} so the pair can still interpolate. Blink's {@code InterpolableShadow::RawCloneAndZero}. Its material
     * is kept too: at no size it is hidden, and grows rather than appearing halfway.
     */
    public static Shadow neutralLike(Shadow counterpart) {
        Falloff f = counterpart.falloff();
        return new Shadow(0f, 0f, 0f, 0f, StyleColor.TRANSPARENT, counterpart.inset(), counterpart.fromFill(),
                counterpart.blend(), counterpart.material(), f == null ? null
                : new Falloff(f.contour(), f.antiAliased(), 0f, f.cast() ? 0f : Float.NaN, f.range(), 0f, f.precise(),
                f.fromCentre(), f.knockout()));
    }

    /**
     * The Gaussian's standard deviation: exactly half the blur radius, as CSS Backgrounds 3 defines a
     * shadow's blur. Blink's {@code ShadowData::BlurAsSigma}, which is also where Blink converts: a renderer
     * is handed a sigma, never a radius.
     */
    public float sigma() {
        return blur * 0.5f;
    }

    /** {@code a} accumulated with {@code b} (the same {@code inset}): offsets, blur and spread added; {@code b}'s paint. */
    public static Shadow accumulate(Shadow a, Shadow b) {
        // `currentcolor` has no channels yet, so the colour over stands
        StyleColor color = b.color;
        if (a.color.currentColor() == 0.0 && b.color.currentColor() == 0.0) {
            int under = a.color.literalArgb(), over = b.color.literalArgb(), sum = 0;
            for (int shift = 0; shift < 32; shift += 8) {
                sum |= Math.min(255, ((under >>> shift) & 0xFF) + ((over >>> shift) & 0xFF)) << shift;
            }
            color = StyleColor.of(sum);
        }
        return new Shadow(a.x + b.x, a.y + b.y, Math.max(0f, a.blur + b.blur), a.spread + b.spread, color, b.inset,
                b.fromFill, b.blend, b.material, b.falloff);
    }

    /**
     * Pairwise linear, colour included; the caller has already checked {@code inset} matches. A material of one id
     * mixes its arguments and a gradient of one shape its stops; two other materials or two other gradients cross-fade.
     * {@code fill}, the blend and any other paint swap at halfway.
     */
    public static Shadow lerp(Shadow from, Shadow to, float t) {
        return new Shadow(
                lerp(from.x, to.x, t),
                lerp(from.y, to.y, t),
                // Blink resolves the blur through Length::ValueRange::kNonNegative; the spread is not.
                Math.max(0f, lerp(from.blur, to.blur, t)),
                lerp(from.spread, to.spread, t),
                StyleColor.lerp(from.color, to.color, t),
                from.inset,
                t < 0.5f ? from.fromFill : to.fromFill,
                t < 0.5f ? from.blend : to.blend,
                lerp(from.material, to.material, t),
                lerp(from.falloff, to.falloff, t));
    }

    @Nullable
    private static CgUiImage lerp(@Nullable CgUiImage from, @Nullable CgUiImage to, float t) {
        // A cross-fade is drawn as both by a picture's or text's effect, and a box's shadow, which holds only materials,
        // takes the nearer (Box.moved)
        if (from instanceof CgUiImage.Gradient && to instanceof CgUiImage.Gradient
                || from != null && to != null && MaterialArguments.id(from) != null && MaterialArguments.id(to) != null) {
            return CgUiImage.interpolate(from, to, t);
        }
        return t < 0.5f ? from : to;
    }

    // Numbers blend; the curve, and a cast beside an offset of its own, change over halfway
    @Nullable
    private static Falloff lerp(@Nullable Falloff from, @Nullable Falloff to, float t) {
        if (from == null && to == null) return null;
        Falloff near = t < 0.5f ? from : to;
        float noise = lerp(from == null ? 0f : from.noise(), to == null ? 0f : to.noise(), t);
        boolean both = from != null && to != null && from.cast() && to.cast();
        float distance = both ? lerp(from.lightDistance(), to.lightDistance(), t)
                : near == null ? Float.NaN : near.lightDistance();
        float range = lerp(from == null ? 1f : from.range(), to == null ? 1f : to.range(), t);
        float jitter = lerp(from == null ? 0f : from.jitter(), to == null ? 0f : to.jitter(), t);
        return new Falloff(near == null ? null : near.contour(), near != null && near.antiAliased(), noise, distance,
                range, jitter, near != null && near.precise(), near != null && near.fromCentre(),
                near != null && near.knockout());
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
