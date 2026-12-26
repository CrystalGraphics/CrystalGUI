package com.crystalgui.render.text;

import javax.annotation.Nullable;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.text.render.CgTextDraw;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.HighlightStyle;

import java.util.List;

/**
 * An element's text as one CrystalGraphics {@link CgTextStyle}, put on a text draw: its size and {@code text-raster},
 * and the effect its glyphs are painted with, which {@link CssEffects} builds from the fills, strokes,
 * {@code paint-order} and {@code text-shadow}. A widget holds one and calls it between building a draw and submitting
 * it:
 *
 * <pre>{@code
 * private final CssTextStyle textStyle = new CssTextStyle();
 *
 * CgTextDraw draw = ctx.canvas().textDraw().layout(layout).family(family).at(x, y);
 * textStyle.applyTo(draw, family, general, computedStyle(), color);
 * draw.submit();
 * }</pre>
 *
 * <p>With {@code ::highlight}s that cast shadows from their own glyphs, pass them and each glyph's index into them:</p>
 *
 * <pre>{@code
 * textStyle.applyTo(draw, family, general, computedStyle(), color, scopedHighlights, scopeByGlyph);
 * }</pre>
 *
 * <p>And from the widget's {@code inkOverflow}, so the outline and shadows inside a layer are not clipped at the box:</p>
 *
 * <pre>{@code
 * return CssEffects.inkOverflow(general.textShadow(), CssEffects.outwardPx(general));
 * }</pre>
 *
 * <ul>
 *   <li><b>Every widget that paints its own glyphs calls it.</b> The properties inherit, so a draw that skips it leaves
 *       them computing correctly and doing nothing.</li>
 *   <li>Pass the colour actually drawn: an unset stroke colour and a {@code currentcolor} shadow take it, so a dimmed
 *       placeholder outlines in its dimmed colour.</li>
 *   <li>The text's colour is the fill's paint and the draw's tint stays white, so a span's colour replaces it alone.</li>
 *   <li>Stroke widths go to CrystalGraphics as written: it decides what each outline can draw (a round, outside colour
 *       outline under a fill at any width; others no wider than the glyph's distance field carries).</li>
 *   <li>One instance per widget: it keeps the style it last built, and rebuilds only when an input changes.</li>
 * </ul>
 */
public final class CssTextStyle {

    private CgTextStyle style = CgTextStyle.PLAIN;
    /** Per step of {@link #style}'s effect, the highlight it is scoped to, or -1. */
    private int[] stepScopes = new int[0];
    /** The computed style and colour the last call was asked with: the same again, with no highlight, is the same style. */
    private ComputedStyle askedComputed;
    private ComputedStyle askedBehind;
    private int askedColor;
    private CssEffects.Inputs built;
    private int builtPx = -1;
    private CgTextStyle.Raster builtRaster;

    /** As {@link #applyTo(CgTextDraw, CgFontFamily, GeneralGroup, ComputedStyle, int, List, int[])} with no highlight. */
    public void applyTo(CgTextDraw draw, CgFontFamily family, GeneralGroup general, ComputedStyle computed, int color) {
        applyTo(draw, family, general, computed, color, List.of(), null);
    }

    /**
     * Puts the style on {@code draw}, its tint white and its outline and shadows overflowing the box, as CSS's do.
     *
     * @param highlights   the {@code ::highlight}s whose shadows apply to their own glyphs alone, painted beneath the
     *                     element's; empty for none
     * @param scopeByGlyph per glyph of the draw's layout, its index into {@code highlights}, -1 for none; null when
     *                     {@code highlights} is empty
     */
    public void applyTo(CgTextDraw draw, CgFontFamily family, GeneralGroup general, ComputedStyle computed, int color,
                        List<HighlightStyle> highlights, int[] scopeByGlyph) {
        applyTo(draw, family, general, computed, color, highlights, scopeByGlyph, null);
    }

    /** The same for text whose letters also draw {@code behind}'s background: {@code background-clip: text} above it. */
    public void applyTo(CgTextDraw draw, CgFontFamily family, GeneralGroup general, ComputedStyle computed, int color,
                        List<HighlightStyle> highlights, int[] scopeByGlyph, @Nullable ComputedStyle behind) {
        draw.style(styleFor(family, general, computed, color, highlights, behind)).color(0xFFFFFFFF).contained(false);
        if (scopeByGlyph == null || highlights.isEmpty()) return;
        draw.scopes(scopeByGlyph);
        for (int i = 0; i < stepScopes.length; i++) if (stepScopes[i] >= 0) draw.layerScope(i, stepScopes[i]);
    }

    /**
     * The style {@link #applyTo} puts on a draw, without a draw: rebuilt only when an input changed, as there.
     *
     * <pre>{@code
     * CgTextStyle style = textStyle.styleFor(family, general, computedStyle(), color, List.of());
     * style.effect().steps();                         // bottom to top: shadows, fill and stroke, inner shadows
     * }</pre>
     */
    public CgTextStyle styleFor(CgFontFamily family, GeneralGroup general, ComputedStyle computed, int color,
                                List<HighlightStyle> highlights) {
        return styleFor(family, general, computed, color, highlights, null);
    }

    private CgTextStyle styleFor(CgFontFamily family, GeneralGroup general, ComputedStyle computed, int color,
                                 List<HighlightStyle> highlights, @Nullable ComputedStyle behind) {
        // A ComputedStyle is immutable and remade on any change, so the same one asks for the same style: skip reading
        // every input a label per frame
        if (computed == askedComputed && behind == askedBehind && color == askedColor && highlights.isEmpty() && built != null
                && built.highlightShadows().isEmpty()) {
            return style;
        }
        askedComputed = computed;
        askedBehind = behind;
        askedColor = color;
        int px = Math.max(1, Math.round(general.fontSize()));
        CssEffects.Inputs in = CssEffects.Inputs.text(general, computed, color, highlights, behind);
        if (px != builtPx || general.textRaster() != builtRaster || !in.equals(built)) {
            built = in;
            builtPx = px;
            builtRaster = general.textRaster();
            CssEffects.Layers layers = CssEffects.layers(in);
            CgTextStyle.Builder b = CgTextStyle.builder(null).size(px * 72f / 96f).raster(builtRaster);
            for (var step : layers.steps()) b.effect(step);
            style = b.build();
            stepScopes = layers.scopes();
        }
        return style;
    }
}
