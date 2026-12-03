package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.text.render.CgTextDraw;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgui.style.property.visual.paint.PaintBlendList;
import com.crystalgui.style.property.visual.paint.PaintBreak;
import com.crystalgui.style.property.visual.paint.PaintImageProperty;
import com.crystalgui.style.property.visual.paint.StrokeColorList;
import com.crystalgui.style.property.visual.paint.StrokeLinejoin;
import com.crystalgui.style.property.visual.paint.StrokeWidthList;
import com.crystalgui.style.property.visual.shadow.Shadow;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.text.PaintOrder;
import com.crystalgui.style.property.visual.text.StrokeAlign;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The cascade's {@code color}, the fills ({@code fill-color}, {@code fill-image}, {@code fill-break},
 * {@code fill-opacity}, {@code fill-blend-mode}), the strokes ({@code stroke-color}, {@code stroke-image},
 * {@code stroke-width}, {@code stroke-linejoin}, {@code stroke-break}, {@code stroke-opacity}, {@code stroke-blend-mode},
 * and the web's {@code text-stroke}), {@code stroke-align}, {@code paint-order} and {@code text-shadow} as one
 * CrystalGraphics {@link CgTextStyle}, put on a text draw. A widget holds one and calls it between building a
 * draw and submitting it:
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
 * return CssTextStyle.inkOverflow(general.textShadow(), CssTextStyle.outwardPx(general));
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

    /** A picture's style rather than text's: its shadows are {@code picture-shadow}, its one fill the picture. */
    private final boolean picture;
    private CgTextStyle style = CgTextStyle.PLAIN;
    /** Per layer of {@link #style}, the highlight it is scoped to, or -1. */
    private int[] layerScopes = new int[0];

    private int builtPx = -1;
    private int builtColor;
    /** The computed style and colour the last call was asked with: the same again, with no highlight, is the same style. */
    private ComputedStyle askedComputed;
    private int askedColor;
    private float builtFontSize = -1f;
    private int builtCurrentColor;
    private float builtWebkitPx;
    private int builtWebkitColor;
    private StrokeColorList builtStrokeColors;
    private CgUiImage builtStrokeImage;
    private StrokeWidthList builtStrokeWidths;
    private StrokeLinejoin builtJoin;
    private PaintBreak builtStrokeBreak;
    private float builtStrokeOpacity;
    private PaintBlendList builtStrokeBlend;
    private StrokeAlign builtAlign;
    private CgTextStyle.Raster builtRaster;
    private PaintOrder builtOrder;
    private ShadowList builtShadows;
    private CgUiImage builtFillImage;
    private PaintBreak builtFillBreak;
    private float builtFillOpacity;
    private PaintBlendList builtFillBlend;
    private final List<ShadowList> builtHighlightShadows = new ArrayList<>();
    private int[] builtHighlightColors = new int[0];

    /** Text's style: a widget that paints glyphs holds one. */
    public CssTextStyle() {
        this(false);
    }

    private CssTextStyle(boolean picture) {
        this.picture = picture;
    }

    /**
     * A picture's: the stroke list, {@code picture-shadow} and {@code paint-order} as an effect whose first fill is the
     * picture itself, for CrystalGraphics' {@code CgCanvas.pictureEffects}. One per element, as text's.
     *
     * <pre>{@code
     * CgEffect effect = pictureStyle.pictureEffectFor(general, computedStyle(), color);
     * canvas.pictureEffects(field, x, y, w, h, effect, 0xFFFFFFFF, false);   // then the picture, then over
     * }</pre>
     *
     * <ul>
     *   <li>Colours and materials paint a picture's effects; a gradient {@code stroke-image} can't, and is left out,
     *       logged once.</li>
     *   <li>{@link #isPlain} says whether there is anything to draw besides the picture.</li>
     * </ul>
     */
    public static CssTextStyle forPictures() {
        return new CssTextStyle(true);
    }

    /** A picture's effect ({@link #forPictures}): rebuilt only when an input changed. */
    public CgEffect pictureEffectFor(GeneralGroup general, ComputedStyle computed, int color) {
        if (!picture) throw new IllegalStateException("text's CssTextStyle: CssTextStyle.forPictures() draws pictures");
        return styleFor(null, general, computed, color, List.of()).effect();
    }

    /**
     * Whether {@code computed} strokes anything: a {@code stroke-image}, or a stroke colour that can be seen (or is
     * {@code currentcolor}). The initial {@code stroke-width} is {@code 1px}, so a width alone strokes nothing.
     */
    public static boolean strokes(ComputedStyle computed) {
        if (computed.get(StylePropertyRegistry.STROKE_IMAGE) != CgUiImage.NONE) return true;
        StrokeColorList colors = computed.get(StylePropertyRegistry.STROKE_COLOR);
        if (colors == null) return false;
        for (StyleColor c : colors.colors()) if (c.isCurrentColor() || (c.resolve(0) >>> 24) != 0) return true;
        return false;
    }

    /** Whether {@code effect} draws the picture alone, with no stroke or shadow around it. */
    public static boolean isPlain(CgEffect effect) {
        return effect.steps().size() == 1 && effect.steps().get(0).kind() == CgEffect.Kind.FILL;
    }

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
        draw.style(styleFor(family, general, computed, color, highlights)).color(0xFFFFFFFF).contained(false);
        if (scopeByGlyph == null || highlights.isEmpty()) return;
        draw.scopes(scopeByGlyph);
        for (int i = 0; i < layerScopes.length; i++) if (layerScopes[i] >= 0) draw.layerScope(i, layerScopes[i]);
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
        // A ComputedStyle is immutable and remade on any change, so the same one asks for the same style: skip the
        // fifteen reads a full comparison costs per label per frame
        if (computed == askedComputed && color == askedColor && highlights.isEmpty() && builtHighlightShadows.isEmpty()) {
            return style;
        }
        askedComputed = computed;
        askedColor = color;
        float fontSize = general.fontSize();
        int px = Math.max(1, Math.round(fontSize));
        int currentColor = color;
        // -webkit-text-stroke's width and colour start at 0 and `currentcolor`: a width alone outlines in the text's
        // colour. The spec's stroke-color starts transparent, so the two stay separate properties.
        LengthPercent webkit = general.textStrokeWidth();
        float webkitPx = webkit == null || fontSize <= 0f ? 0f : Math.max(0f, webkit.resolve(fontSize));
        int webkitColor = computed.get(StylePropertyRegistry.TEXT_STROKE_COLOR).resolve(currentColor);
        if ((webkitColor >>> 24) == 0 || picture) webkitPx = 0f;
        if (!picture) color = computed.get(StylePropertyRegistry.FILL_COLOR).resolve(color);
        ShadowList shadows = picture ? orNone(computed.get(StylePropertyRegistry.PICTURE_SHADOW))
                : general.textShadow() == null ? ShadowList.NONE : general.textShadow();
        CgUiImage fillImage = computed.get(StylePropertyRegistry.FILL_IMAGE);
        PaintBreak fillBreak = computed.get(StylePropertyRegistry.FILL_BREAK);
        float fillOpacity = computed.get(StylePropertyRegistry.FILL_OPACITY);
        PaintBlendList fillBlend = computed.get(StylePropertyRegistry.FILL_BLEND_MODE);
        StrokeColorList strokeColors = computed.get(StylePropertyRegistry.STROKE_COLOR);
        CgUiImage strokeImage = computed.get(StylePropertyRegistry.STROKE_IMAGE);
        StrokeWidthList strokeWidths = computed.get(StylePropertyRegistry.STROKE_WIDTH);
        StrokeLinejoin join = computed.get(StylePropertyRegistry.STROKE_LINEJOIN);
        PaintBreak strokeBreak = computed.get(StylePropertyRegistry.STROKE_BREAK);
        float strokeOpacity = computed.get(StylePropertyRegistry.STROKE_OPACITY);
        PaintBlendList strokeBlend = computed.get(StylePropertyRegistry.STROKE_BLEND_MODE);

        // Objects.equals tests identity first: a computed value that held is the same instance, so nothing allocates
        if (px != builtPx || fontSize != builtFontSize || color != builtColor || currentColor != builtCurrentColor
                || webkitPx != builtWebkitPx || webkitColor != builtWebkitColor
                || general.textRaster() != builtRaster
                || general.strokeAlign() != builtAlign || !Objects.equals(general.paintOrder(), builtOrder)
                || !Objects.equals(shadows, builtShadows) || !sameHighlights(highlights, color)
                || !Objects.equals(fillImage, builtFillImage) || fillBreak != builtFillBreak
                || fillOpacity != builtFillOpacity || !Objects.equals(fillBlend, builtFillBlend)
                || !Objects.equals(strokeColors, builtStrokeColors) || !Objects.equals(strokeImage, builtStrokeImage)
                || !Objects.equals(strokeWidths, builtStrokeWidths) || join != builtJoin
                || strokeBreak != builtStrokeBreak || strokeOpacity != builtStrokeOpacity
                || !Objects.equals(strokeBlend, builtStrokeBlend)) {
            builtFontSize = fontSize;
            builtRaster = general.textRaster();
            builtCurrentColor = currentColor;
            builtWebkitPx = webkitPx;
            builtWebkitColor = webkitColor;
            builtFillImage = fillImage;
            builtFillBreak = fillBreak;
            builtFillOpacity = fillOpacity;
            builtFillBlend = fillBlend;
            builtStrokeColors = strokeColors;
            builtStrokeImage = strokeImage;
            builtStrokeWidths = strokeWidths;
            builtJoin = join;
            builtStrokeBreak = strokeBreak;
            builtStrokeOpacity = strokeOpacity;
            builtStrokeBlend = strokeBlend;
            build(px, color, general.strokeAlign(), general.paintOrder(), shadows, highlights);
        }
        return style;
    }

    /**
     * Bottom to top, as {@code paint-order} names it; by default the highlights' outer shadows (the last highlight
     * lowest), the element's outer shadows, the fill and outline, then every inset shadow. CSS paints a list's first
     * shadow on top, so each list goes in reversed.
     */
    private void build(int px, int color, StrokeAlign align, PaintOrder order, ShadowList shadows,
                       List<HighlightStyle> highlights) {
        builtPx = px;
        builtColor = color;
        builtAlign = align;
        builtOrder = order;
        builtShadows = shadows;
        builtHighlightShadows.clear();
        builtHighlightColors = new int[highlights.size()];
        for (int h = 0; h < highlights.size(); h++) {
            builtHighlightShadows.add(highlights.get(h).textShadow());
            builtHighlightColors[h] = highlights.get(h).color(color);
        }

        List<Part> strokes = strokes(align);
        boolean stroked = !strokes.isEmpty();
        List<Part> outer = new ArrayList<>(), inner = new ArrayList<>();
        for (int h = highlights.size() - 1; h >= 0; h--) {
            addShadows(outer, "highlight" + h + ".", builtHighlightShadows.get(h), builtHighlightColors[h], false, stroked, h);
        }
        addShadows(outer, "shadow", shadows, color, false, stroked, -1);
        addShadows(inner, "inset", shadows, color, true, stroked, -1);
        for (int h = highlights.size() - 1; h >= 0; h--) {
            addShadows(inner, "highlight" + h + ".inset", builtHighlightShadows.get(h), builtHighlightColors[h], true,
                    stroked, h);
        }
        // A picture's one fill is the picture itself, which the canvas draws between what is under it and over it
        List<Part> fills = picture ? List.of(new Part(CgEffect.fill("picture").paint(0xFFFFFFFF), -1, 1)) : fills(color);

        List<Part> stack = new ArrayList<>(outer);
        if (order.classic()) {
            // `paint-order: stroke` puts the stroke under the fill; `normal` and `fill` paint it over. An outset stroke
            // goes under an opaque fill too: it never covers its own letter, so over the fill it could only cover a
            // neighbour's. Under the fill it is the grown glyph, so a fill that can be seen through keeps the ring over.
            boolean under = order == PaintOrder.STROKE
                    || (align == StrokeAlign.OUTSET && (picture || (color >>> 24) == 0xFF));
            if (under) stack.addAll(strokes);
            stack.addAll(fills);
            if (!under) stack.addAll(strokes);
            stack.addAll(inner);
        } else {
            stack = ordered(order, outer, fills, strokes, inner);
        }

        CgTextStyle.Builder b = CgTextStyle.builder(null).size(px * 72f / 96f).raster(builtRaster);
        List<Integer> scopes = new ArrayList<>();
        for (Part part : stack) {
            b.effect(part.layer());
            scopes.add(part.scope());
        }

        if (scopes.isEmpty()) {
            // A style with no layers draws CrystalGraphics' default white fill; CSS asked for nothing
            b.effect(CgEffect.fill("fill").paint(0));
            scopes.add(-1);
        }
        style = b.build();
        layerScopes = new int[scopes.size()];
        for (int i = 0; i < layerScopes.length; i++) layerScopes[i] = scopes.get(i);
    }

    /**
     * One layer on its way into the style: which highlight it belongs to (-1 for the element's own), and its place in
     * its list from the top, from 1, for {@code fill(n)} and {@code stroke(n)}; 0 for one {@code paint-order} can only
     * reach as part of its group.
     */
    private record Part(CgEffect.Step.Builder layer, int scope, int n) {
    }

    /**
     * A {@code paint-order} that names a shadow or a layer: each step in turn, bottom first. Outer shadows that aren't
     * named stay at the bottom, inset ones at the top, and any fill or stroke not named goes after what is written,
     * fills first, as SVG puts an omitted keyword after the ones given.
     */
    private static List<Part> ordered(PaintOrder order, List<Part> outer, List<Part> fills, List<Part> strokes,
                                      List<Part> inner) {
        List<Part> out = new ArrayList<>();
        boolean outerNamed = false, innerNamed = false;
        for (PaintOrder.Item item : order.items()) {
            if (item.step() == PaintOrder.Step.SHADOW) outerNamed = true;
            if (item.step() == PaintOrder.Step.INSET_SHADOW) innerNamed = true;
        }
        if (!outerNamed) out.addAll(outer);
        List<Part> fillsLeft = new ArrayList<>(fills), strokesLeft = new ArrayList<>(strokes);
        for (PaintOrder.Item item : order.items()) {
            switch (item.step()) {
                case SHADOW -> out.addAll(outer);
                case INSET_SHADOW -> out.addAll(inner);
                case FILL -> take(out, fillsLeft, item.layer());
                case STROKE -> take(out, strokesLeft, item.layer());
            }
        }
        out.addAll(fillsLeft);
        out.addAll(strokesLeft);
        if (!innerNamed) out.addAll(inner);
        return out;
    }

    /** Moves layer {@code n} of {@code left} to {@code out}, or all that is left for 0, keeping their order. */
    private static void take(List<Part> out, List<Part> left, int n) {
        for (int i = 0; i < left.size(); ) {
            if (n == 0 || left.get(i).n() == n) {
                out.add(left.remove(i));
            } else {
                i++;
            }
        }
    }

    private static ShadowList orNone(ShadowList shadows) {
        return shadows == null ? ShadowList.NONE : shadows;
    }

    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private static void warnOnce(String message) {
        if (WARNED.size() < 64 && WARNED.add(message)) CrystalGuiCore.LOGGER.warn("[cgui] " + message);
    }

    /**
     * The stroke layers, bottom to top: the spec's list (the first on top), then {@code -webkit-text-stroke}'s one
     * stroke over them. Each list layer's colour, then its image over it at the same width; colours and images line up
     * from the end, as background layers do, and the widths and blends repeat.
     */
    private List<Part> strokes(StrokeAlign align) {
        CgEffect.Align edge = align == StrokeAlign.CENTER ? CgEffect.Align.CENTRE
                : align == StrokeAlign.INSET ? CgEffect.Align.INSIDE : CgEffect.Align.OUTSIDE;
        CgEffect.Join join = builtJoin == StrokeLinejoin.ROUND ? CgEffect.Join.ROUND : CgEffect.Join.MITRE;
        List<StyleColor> colors = builtStrokeColors.colors();
        List<CgUiImage> images = builtStrokeImage instanceof CgUiImage.Layers l ? l.layers() : List.of(builtStrokeImage);
        int n = Math.max(colors.size(), images.size());
        List<Part> out = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            float width = builtStrokeWidths.at(i).resolve(builtFontSize);
            if (width <= 0f) continue;
            CgEffect.Blend blend = builtStrokeBlend.at(i) == PaintBlend.PLUS_LIGHTER ? CgEffect.Blend.ADDITIVE
                    : CgEffect.Blend.ALPHA;
            int c = i - (n - colors.size()), m = i - (n - images.size());
            int argb = c >= 0 ? colors.get(c).resolve(builtCurrentColor) : 0;
            if ((argb >>> 24) != 0) {
                out.add(new Part(CgEffect.stroke("stroke" + (i + 1)).width(width).paint(argb).join(join).align(edge)
                        .opacity(builtStrokeOpacity).blend(blend), -1, i + 1));
            }
            CgEffectPaint paint = m >= 0 ? paint(images.get(m), builtStrokeBreak) : null;
            if (paint != null && picture && paint.kind() == CgEffectPaint.Kind.GRADIENT) {
                warnOnce("a picture's effects paint in a colour or a material: its stroke-image " + images.get(m).css()
                        + " is left out");
                paint = null;
            }
            if (paint != null) {
                out.add(new Part(CgEffect.stroke("stroke" + (i + 1) + "image").width(width).paint(paint).join(join)
                        .align(edge).opacity(builtStrokeOpacity).blend(blend), -1, i + 1));
            }
        }
        if (builtWebkitPx > 0f) {
            out.add(new Part(CgEffect.stroke("stroke").width(builtWebkitPx).paint(builtWebkitColor).join(join)
                    .align(edge), -1, 0));
        }
        return out;
    }

    /**
     * The fill layers, bottom to top: {@code fill-color} unless transparent, then each {@code fill-image} layer, the
     * first on top, each at {@code fill-opacity} and blended as {@code fill-blend-mode} says. {@code fill(n)} counts
     * the images from the top, then the colour.
     */
    private List<Part> fills(int color) {
        List<Part> out = new ArrayList<>();
        List<CgUiImage> images = PaintImageProperty.layers(builtFillImage);
        if ((color >>> 24) != 0) {
            out.add(new Part(CgEffect.fill("fill").paint(color).opacity(builtFillOpacity), -1, images.size() + 1));
        }
        for (int i = images.size() - 1; i >= 0; i--) {
            CgEffectPaint paint = paint(images.get(i), builtFillBreak);
            if (paint == null) continue;
            out.add(new Part(CgEffect.fill("fill" + (i + 1)).paint(paint).opacity(builtFillOpacity)
                    .blend(builtFillBlend.at(i) == PaintBlend.PLUS_LIGHTER ? CgEffect.Blend.ADDITIVE
                            : CgEffect.Blend.ALPHA), -1, i + 1));
        }
        return out;
    }

    /** A {@code <paint>} layer as text paints it; null for {@code none}. */
    private static CgEffectPaint paint(CgUiImage image, PaintBreak span) {
        return switch (image) {
            // CSS's 0deg points up and 90deg right; a text gradient's 0 runs left to right and 90 down
            case CgUiImage.Gradient g -> CgEffectPaint.gradient(space(span), g.angle() - 90f, g.positions(), g.colours());
            case CgUiImage.Material m -> CgEffectPaint.material(m.id());
            default -> null;
        };
    }

    private static CgEffectPaint.Space space(PaintBreak span) {
        return switch (span) {
            case BOUNDING_BOX -> CgEffectPaint.Space.RUN;
            case CLONE -> CgEffectPaint.Space.LINE;
            case GLYPH -> CgEffectPaint.Space.GLYPH;
        };
    }

    private static void addShadows(List<Part> out, String prefix, ShadowList shadows, int currentColor, boolean inset,
                                   boolean stroked, int scope) {
        for (int i = shadows.size() - 1; i >= 0; i--) {
            Shadow s = shadows.get(i);
            if (s.inset() != inset) continue;
            // A shadow with no offset is a glow, as Photoshop's layer styles name it
            String id = prefix + i;
            CgEffect.Step.Builder layer = s.x() == 0f && s.y() == 0f
                    ? inset ? CgEffect.innerGlow(id) : CgEffect.outerGlow(id)
                    : (inset ? CgEffect.innerShadow(id) : CgEffect.dropShadow(id)).offset(s.x(), s.y());
            // `fill` casts from the glyph alone; without it a shadow includes the stroke, as browsers draw it
            layer.blur(s.sigma()).spread(s.spread()).outlined(stroked && !s.fromFill())
                    .blend(s.blend() == PaintBlend.PLUS_LIGHTER ? CgEffect.Blend.ADDITIVE : CgEffect.Blend.ALPHA);
            out.add(new Part(s.material() != null ? layer.paint(CgEffectPaint.material(s.material()))
                    : layer.paint(s.color().resolve(currentColor)), scope, 0));
        }
    }

    private boolean sameHighlights(List<HighlightStyle> highlights, int color) {
        if (highlights.size() != builtHighlightShadows.size()) return false;
        for (int h = 0; h < highlights.size(); h++) {
            HighlightStyle style = highlights.get(h);
            if (!Objects.equals(style.textShadow(), builtHighlightShadows.get(h))) return false;
            if (style.color(color) != builtHighlightColors[h]) return false;
        }
        return true;
    }

    /**
     * How far the stroke reaches outside the glyph outline, in local pixels: all of an outset stroke, half of a
     * centred one, none of an inset one. For a widget's {@code inkOverflow}, and the reach of a shadow, which includes
     * the stroke.
     */
    public static float outwardPx(GeneralGroup general) {
        float fontSize = general.fontSize();
        if (fontSize <= 0f) return 0f;
        LengthPercent webkit = general.textStrokeWidth();
        float px = webkit == null ? 0f : Math.max(0f, webkit.resolve(fontSize));
        List<StyleColor> colors = general.strokeColor().colors();
        CgUiImage image = general.strokeImage();
        int images = image instanceof CgUiImage.Layers l ? l.layers().size() : 1;
        int n = Math.max(colors.size(), images);
        // The widest list layer that can draw: one with a colour, or with an image
        boolean anyImage = !(image instanceof CgUiImage.None);
        for (int i = 0; i < n; i++) {
            int c = i - (n - colors.size());
            boolean visible = anyImage || c >= 0 && (colors.get(c).literalArgb() >>> 24 != 0 || colors.get(c).isCurrentColor());
            if (visible) px = Math.max(px, general.strokeWidths().at(i).resolve(fontSize));
        }
        StrokeAlign align = general.strokeAlign();
        return align == StrokeAlign.INSET ? 0f : align == StrokeAlign.CENTER ? px * 0.5f : px;
    }

    /**
     * How far the text paints past its box, per side: the stroke's outward reach, and for each outer shadow its offset
     * plus {@code ceil(3 * sigma)} plus its spread plus that same reach, Blink's {@code ShadowData::RectOutsets}. Inset
     * shadows stay inside the glyphs and add nothing.
     *
     * @param strokeOutwardPx {@link #outwardPx}, since a shadow's shape includes the stroke
     */
    public static InkOverflow inkOverflow(ShadowList shadows, float strokeOutwardPx) {
        float stroke = Math.max(0f, strokeOutwardPx);
        float left = stroke, top = stroke, right = stroke, bottom = stroke;
        int count = shadows == null ? 0 : shadows.size();
        for (int i = 0; i < count; i++) {
            Shadow s = shadows.get(i);
            if (s.inset()) continue;
            float blurAndSpread = (float) Math.ceil(3.0 * s.sigma()) + Math.max(0f, s.spread()) + stroke;
            left = Math.max(left, blurAndSpread - s.x());
            right = Math.max(right, blurAndSpread + s.x());
            top = Math.max(top, blurAndSpread - s.y());
            bottom = Math.max(bottom, blurAndSpread + s.y());
        }
        return left == 0f && top == 0f && right == 0f && bottom == 0f
                ? InkOverflow.NONE : new InkOverflow(left, top, right, bottom);
    }
}
