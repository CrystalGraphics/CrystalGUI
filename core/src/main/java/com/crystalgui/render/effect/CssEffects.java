package com.crystalgui.render.effect;

import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.paint.Satin;
import com.crystalgui.style.property.visual.paint.Bevel;
import com.crystalgraphics.api.paint.effect.CgBevel;
import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgui.render.image.MaterialArguments;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColor;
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

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CSS's paint around a shape as one CrystalGraphics {@link CgEffect}, bottom to top: the fills ({@code fill-color},
 * {@code fill-image}, {@code fill-break}, {@code fill-opacity}, {@code fill-blend-mode}), the strokes
 * ({@code stroke-color}, {@code stroke-image}, {@code stroke-width}, {@code stroke-linejoin}, {@code stroke-break},
 * {@code stroke-opacity}, {@code stroke-blend-mode}), {@code stroke-align},
 * {@code paint-order} and the shadows. A shadow with no offset is a glow. Text's shape is its glyphs
 * ({@code CssTextStyle} puts this effect in a {@code CgTextStyle}); a picture's is its silhouette, and its one fill the
 * picture itself.
 *
 * <p>A picture's, for CrystalGraphics' {@code CgCanvas.pictureEffects}: one per element, kept between paints.</p>
 *
 * <pre>{@code
 * private final CssEffects effects = new CssEffects();
 *
 * CgEffect effect = effects.pictureEffectOrNull(general, computedStyle(), WHITE);   // null: the picture alone
 * if (effect != null) canvas.pictureEffects(picture, 0, 0, w, h, 1f, effect, WHITE, false);
 * canvas.picture(picture, 0, 0, w, h);
 * if (effect != null) canvas.pictureEffects(picture, 0, 0, w, h, 1f, effect, WHITE, true);
 * }</pre>
 *
 * <p>Text's, through {@code CssTextStyle}, which builds its style from {@link #layers}:</p>
 *
 * <pre>{@code
 * CssEffects.Layers layers = CssEffects.layers(CssEffects.Inputs.text(general, computed, color, highlights));
 * }</pre>
 *
 * <ul>
 *   <li>A picture's shadows are {@code picture-shadow}, text's {@code text-shadow} and each {@code ::highlight}'s.
 *       {@code fill-*} is text's alone.</li>
 *   <li>A colour, a gradient, a picture, a {@code pattern()} or a material paints an effect; any other image is left
 *       out, logged once.</li>
 *   <li>Pass the colour actually drawn: an unset stroke colour and a {@code currentcolor} shadow take it.</li>
 * </ul>
 */
public final class CssEffects {

    private ComputedStyle askedComputed;
    private int askedColor;
    private Inputs built;
    private CgEffect effect = CgEffect.NONE;

    /** A picture's effect, its first fill the picture; rebuilt only when an input changed. */
    public CgEffect pictureEffect(GeneralGroup general, ComputedStyle computed, int color) {
        // A ComputedStyle is immutable and remade on any change: the same one asks for the same effect
        if (computed == askedComputed && color == askedColor) return effect;
        askedComputed = computed;
        askedColor = color;
        Inputs in = Inputs.picture(general, computed, color);
        if (!in.equals(built)) {
            built = in;
            effect = CgEffect.of(layers(in).steps().toArray(new CgEffect.Step.Builder[0]));
        }
        return effect;
    }

    /**
     * {@link #pictureEffect}, or null where nothing is drawn around or over the picture: no stroke, no
     * {@code picture-shadow} and no {@code fill-image} (an overlay on a picture; inherited, as {@code stroke-image} is),
     * which is most elements, and which this checks before building anything.
     */
    @Nullable
    public CgEffect pictureEffectOrNull(GeneralGroup general, ComputedStyle computed, int color) {
        if (!affectsPictures(computed)) return null;
        CgEffect e = pictureEffect(general, computed, color);
        return isPlain(e) ? null : e;
    }

    /** Whether {@code computed} may draw anything round or over a picture: what to check before building an effect. */
    public static boolean affectsPictures(ComputedStyle computed) {
        ShadowList shadows = computed.get(StylePropertyRegistry.PICTURE_SHADOW);
        return shadows != null && shadows.size() > 0 || strokes(computed)
                || !computed.get(StylePropertyRegistry.BEVEL).isNone()
                || !computed.get(StylePropertyRegistry.SATIN).isNone()
                || computed.get(StylePropertyRegistry.FILL_IMAGE) != CgUiImage.NONE;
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

    /**
     * Everything an effect is built from, resolved: two equal inputs build equal effects. Read from an element's style
     * by {@link #text} or {@link #picture}.
     *
     * @param fill            the fill's colour (text: {@code fill-color} over {@code color}); a picture's is unused
     * @param currentColor    what {@code currentcolor} is
     * @param highlightShadows each scoped {@code ::highlight}'s {@code text-shadow}, beside its colour
     * @param picture         a picture's: its one fill is the picture
     */
    public record Inputs(float fontSize, int fill, int currentColor, StrokeAlign align,
                         PaintOrder order, ShadowList shadows, List<ShadowList> highlightShadows,
                         List<Integer> highlightColors, CgUiImage fillImage, PaintBreak fillBreak, float fillOpacity,
                         PaintBlendList fillBlend, StrokeColorList strokeColors, CgUiImage strokeImage,
                         StrokeWidthList strokeWidths, StrokeLinejoin join, PaintBreak strokeBreak,
                         float strokeOpacity, PaintBlendList strokeBlend, boolean picture, float lightAngle, Bevel bevel,
                         float lightAltitude, Satin satin, int clippedColor, CgUiImage clippedImage,
                         CgEffectPaint.Space clippedSpan) {

        /** Text's: its fills, strokes, {@code text-shadow} and the highlights' shadows. */
        public static Inputs text(GeneralGroup general, ComputedStyle computed, int color, List<HighlightStyle> highlights) {
            return text(general, computed, color, highlights, null);
        }

        /** The same, the letters also drawing {@code behind}'s background, where an ancestor clips its own to them. */
        public static Inputs text(GeneralGroup general, ComputedStyle computed, int color, List<HighlightStyle> highlights,
                                  @Nullable ComputedStyle behind) {
            float fontSize = general.fontSize();
            int fill = computed.get(StylePropertyRegistry.FILL_COLOR).resolve(color);
            List<ShadowList> hs = new ArrayList<>(highlights.size());
            List<Integer> hc = new ArrayList<>(highlights.size());
            for (HighlightStyle h : highlights) {
                hs.add(orNone(h.textShadow()));
                hc.add(h.color(fill));
            }
            return of(general, computed, behind, fontSize, fill, color, orNone(general.textShadow()), hs, hc, false);
        }

        /** A picture's: its strokes and {@code picture-shadow}; its fill is the picture. */
        public static Inputs picture(GeneralGroup general, ComputedStyle computed, int color) {
            return of(general, computed, null, general.fontSize(), color, color,
                    orNone(computed.get(StylePropertyRegistry.PICTURE_SHADOW)), List.of(), List.of(), true);
        }

        private static Inputs of(GeneralGroup general, ComputedStyle computed, @Nullable ComputedStyle behind,
                                 float fontSize, int fill, int currentColor,
                                 ShadowList shadows, List<ShadowList> hs,
                                 List<Integer> hc, boolean picture) {
            // The element's own clipped background wins over one above it
            ComputedStyle clip = !picture && computed.get(StylePropertyRegistry.BACKGROUND_CLIP).at(0) == BoxOrigin.TEXT
                    ? computed : behind;
            return new Inputs(fontSize, fill, currentColor, general.strokeAlign(),
                    general.paintOrder(), shadows, hs, hc, computed.get(StylePropertyRegistry.FILL_IMAGE),
                    computed.get(StylePropertyRegistry.FILL_BREAK), computed.get(StylePropertyRegistry.FILL_OPACITY),
                    computed.get(StylePropertyRegistry.FILL_BLEND_MODE), computed.get(StylePropertyRegistry.STROKE_COLOR),
                    computed.get(StylePropertyRegistry.STROKE_IMAGE), computed.get(StylePropertyRegistry.STROKE_WIDTH),
                    computed.get(StylePropertyRegistry.STROKE_LINEJOIN), computed.get(StylePropertyRegistry.STROKE_BREAK),
                    computed.get(StylePropertyRegistry.STROKE_OPACITY),
                    computed.get(StylePropertyRegistry.STROKE_BLEND_MODE), picture,
                    computed.get(StylePropertyRegistry.LIGHT_ANGLE), computed.get(StylePropertyRegistry.BEVEL),
                    computed.get(StylePropertyRegistry.LIGHT_ALTITUDE),
                    computed.get(StylePropertyRegistry.SATIN),
                    clip != null ? clip.get(StylePropertyRegistry.BACKGROUND_COLOR) : 0,
                    clip != null ? clip.get(StylePropertyRegistry.BACKGROUND_IMAGE) : CgUiImage.NONE,
                    // One from above spreads over the box it came from
                    clip != computed ? CgEffectPaint.Space.BOX : CgEffectPaint.Space.RUN);
        }
    }

    /**
     * An effect's steps, bottom to top, and per step the highlight it is scoped to (an index into the highlights its
     * inputs were read with), or -1 for the element's own. Text puts them in a style and scopes each step on its draw.
     */
    public record Layers(List<CgEffect.Step.Builder> steps, int[] scopes) {
    }

    /**
     * {@code in}'s steps, bottom to top, as {@code paint-order} names them; by default the highlights' outer shadows
     * (the last highlight lowest), the element's outer shadows, the fill and stroke, then every inset shadow. CSS paints
     * a list's first shadow on top, so each list goes in reversed. Nothing to draw is one transparent fill: an empty
     * stack would draw a default.
     */
    public static Layers layers(Inputs in) {
        List<Part> strokes = strokes(in);
        boolean stroked = !strokes.isEmpty();
        List<Part> outer = new ArrayList<>(), inner = new ArrayList<>();
        int highlights = in.highlightShadows().size();
        for (int h = highlights - 1; h >= 0; h--) {
            addShadows(outer, "highlight" + h + ".", in.highlightShadows().get(h), in.highlightColors().get(h), false,
                    stroked, h, in.lightAngle());
        }
        addShadows(outer, "shadow", in.shadows(), in.fill(), false, stroked, -1, in.lightAngle());
        addShadows(inner, "inset", in.shadows(), in.fill(), true, stroked, -1, in.lightAngle());
        for (int h = highlights - 1; h >= 0; h--) {
            addShadows(inner, "highlight" + h + ".inset", in.highlightShadows().get(h), in.highlightColors().get(h), true,
                    stroked, h, in.lightAngle());
        }
        // A picture's own fill is the picture itself, which the canvas draws between what is under it and over it; its
        // fill-image layers are overlays on it
        List<Part> fills = fills(in);
        if (in.picture()) fills.add(0, new Part(CgEffect.fill("picture").paint(0xFFFFFFFF), -1, 1));

        List<Part> stack = new ArrayList<>(outer);
        PaintOrder order = in.order();
        if (order.classic()) {
            // `paint-order: stroke` puts the stroke under the fill; `normal` and `fill` paint it over. An outset stroke
            // goes under an opaque fill too: it never covers its own shape, so over the fill it could only cover a
            // neighbour's. Under the fill it is the grown shape, so a fill that can be seen through keeps the ring over.
            boolean under = order == PaintOrder.STROKE
                    || (in.align() == StrokeAlign.OUTSET && (in.picture() || (in.fill() >>> 24) == 0xFF));
            if (under) stack.addAll(strokes);
            stack.addAll(fills);
            if (!under) stack.addAll(strokes);
            stack.addAll(inner);
        } else {
            stack = ordered(order, outer, fills, strokes, inner);
        }
        if (!in.satin().isNone()) {
            if (stack.isEmpty() && !in.picture()) stack.add(new Part(CgEffect.fill("fill").paint(in.fill()), -1, 0));
            Satin satin = in.satin();
            double radians = Math.toRadians(satin.angle());
            stack.add(new Part(CgEffect.satin("satin")
                    .offset((float) (Math.cos(radians) * satin.distance()), (float) (-Math.sin(radians) * satin.distance()))
                    .blur(satin.size() * 0.4f).paint(satin.argb()).opacity(satin.opacity()).blend(satin.blend().mode())
                    .contour(satin.contour()).invert(satin.invert()), -1, 0));
        }
        // A bevel lights everything under it, as Photoshop stacks it: over the fills, strokes and inner shadows
        if (!in.bevel().isNone()) {
            if (stack.isEmpty() && !in.picture()) stack.add(new Part(CgEffect.fill("fill").paint(in.fill()), -1, 0));
            CgBevel bevel = in.bevel().engine(in.fontSize());
            stack.add(new Part(side(CgEffect.bevelHighlight("bevel-highlight"), in.bevel().highlight(), bevel, in), -1, 0));
            stack.add(new Part(side(CgEffect.bevelShadow("bevel-shadow"), in.bevel().shadow(), bevel, in), -1, 0));
        }
        if (stack.isEmpty()) stack.add(new Part(CgEffect.fill("fill").paint(0), -1, 0));   // CSS asked for nothing

        List<CgEffect.Step.Builder> steps = new ArrayList<>(stack.size());
        int[] scopes = new int[stack.size()];
        for (int i = 0; i < stack.size(); i++) {
            steps.add(stack.get(i).layer());
            scopes[i] = stack.get(i).scope();
        }
        return new Layers(steps, scopes);
    }

    /**
     * One step on its way into the effect: which highlight it belongs to (-1 for the element's own), and its place in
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
     * The stroke steps, bottom to top, the list's first on top. Each list layer's colour, then its image over it at the same width; colours and images line up from the
     * end, as background layers do, and the widths and blends repeat.
     */
    private static List<Part> strokes(Inputs in) {
        CgEffect.Align edge = in.align() == StrokeAlign.CENTER ? CgEffect.Align.CENTRE
                : in.align() == StrokeAlign.INSET ? CgEffect.Align.INSIDE : CgEffect.Align.OUTSIDE;
        CgEffect.Join join = in.join() == StrokeLinejoin.ROUND ? CgEffect.Join.ROUND : CgEffect.Join.MITRE;
        List<StyleColor> colors = in.strokeColors().colors();
        List<CgUiImage> images = in.strokeImage() instanceof CgUiImage.Layers l ? l.layers() : List.of(in.strokeImage());
        int n = Math.max(colors.size(), images.size());
        List<Part> out = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            float width = in.strokeWidths().at(i).resolve(in.fontSize());
            if (width <= 0f) continue;
            CgBlendMode blend = in.strokeBlend().at(i).mode();
            int c = i - (n - colors.size()), m = i - (n - images.size());
            int argb = c >= 0 ? colors.get(c).resolve(in.currentColor()) : 0;
            if ((argb >>> 24) != 0) {
                out.add(new Part(CgEffect.stroke("stroke" + (i + 1)).width(width).paint(argb).join(join).align(edge)
                        .opacity(in.strokeOpacity()).blend(blend), -1, i + 1));
            }
            List<Weighted> paints = new ArrayList<>(2);
            if (m >= 0) weighted(images.get(m), in.strokeBreak(), CgEffectPaint.Space.RUN, 1f, paints);
            for (int k = 0; k < paints.size(); k++) {
                CgEffectPaint paint = paints.get(k).paint();
                out.add(new Part(CgEffect.stroke("stroke" + (i + 1) + "image" + (k == 0 ? "" : "-" + k)).width(width)
                        .paint(paint).join(join).align(edge).opacity(in.strokeOpacity() * paints.get(k).weight())
                        .blend(blend), -1, i + 1));
            }
        }
        return out;
    }

    /**
     * The fill steps, bottom to top: under {@code background-clip: text} the background's colour and images, then
     * {@code fill-color} unless transparent, then each {@code fill-image} layer, the
     * first on top, each at {@code fill-opacity} and blended as {@code fill-blend-mode} says. {@code fill(n)} counts the
     * images from the top, then the colour.
     */
    private static List<Part> fills(Inputs in) {
        List<Part> out = new ArrayList<>();
        List<CgUiImage> images = PaintImageProperty.layers(in.fillImage());
        // Under the text's own colour, as CSS paints text over the background it clipped
        if ((in.clippedColor() >>> 24) != 0) {
            out.add(new Part(CgEffect.fill("background").paint(in.clippedColor()), -1, 0));
        }
        List<CgUiImage> clipped = PaintImageProperty.layers(in.clippedImage());
        for (int i = clipped.size() - 1; i >= 0; i--) {
            List<Weighted> paints = new ArrayList<>(2);
            weighted(clipped.get(i), in.fillBreak(), in.clippedSpan(), 1f, paints);
            for (int k = 0; k < paints.size(); k++) {
                out.add(new Part(CgEffect.fill("background" + (i + 1) + (k == 0 ? "" : "-" + k))
                        .paint(paints.get(k).paint()).opacity(paints.get(k).weight()), -1, 0));
            }
        }
        if (!in.picture() && (in.fill() >>> 24) != 0) {
            out.add(new Part(CgEffect.fill("fill").paint(in.fill()).opacity(in.fillOpacity()), -1, images.size() + 1));
        }
        for (int i = images.size() - 1; i >= 0; i--) {
            List<Weighted> paints = new ArrayList<>(2);
            weighted(images.get(i), in.fillBreak(), CgEffectPaint.Space.RUN, 1f, paints);
            for (int k = 0; k < paints.size(); k++) {
                out.add(new Part(CgEffect.fill("fill" + (i + 1) + (k == 0 ? "" : "-" + k)).paint(paints.get(k).paint())
                        .opacity(in.fillOpacity() * paints.get(k).weight())
                        .blend(in.fillBlend().at(i).mode()), -1, i + 1));
            }
        }
        return out;
    }

    /** One paint of a layer and how much of it shows: a transition's cross-fade is two, the one going out first. */
    private record Weighted(CgEffectPaint paint, float weight) {
    }

    /**
     * {@code image}'s paints, bottom to top, each at its share. A cross-fade of two materials (a transition between
     * different ones) is {@code from} at {@code 1 - t} under {@code to} at {@code t}, which an alpha-blended pair
     * shows as a dissolve; one of a single material's arguments is that material, drawn once.
     */
    private static void weighted(CgUiImage image, PaintBreak span, CgEffectPaint.Space whole, float weight,
                                 List<Weighted> out) {
        if (weight <= 0f) return;
        if (image instanceof CgUiImage.CrossFade f && MaterialArguments.id(f) == null) {
            weighted(f.from(), span, whole, weight * (1f - f.t()), out);
            weighted(f.to(), span, whole, weight * f.t(), out);
            return;
        }
        CgEffectPaint paint = paint(image, span, whole);
        if (paint != null) out.add(new Weighted(paint, weight));
    }

    /** A {@code <paint>} layer as an effect paints it; null for {@code none} and for an image effects cannot paint. */
    private static CgEffectPaint paint(CgUiImage image, PaintBreak span, CgEffectPaint.Space whole) {
        return switch (image) {
            // The span's size is not known here, so a corner, an extent or a length is read as over a square
            case CgUiImage.Gradient g -> CgEffectPaint.gradient(
                    g.variant() == CgUiImage.Gradient.Variant.DISTANCE ? CgEffectPaint.Space.DISTANCE : space(span, whole),
                    g.paint(1f, 1f));
            case CgUiImage.Picture p -> CgEffectPaint.image(p.path()).spanning(space(span, whole));
            case CgUiImage.Tiled t -> {
                CgEffectPaint tiled = CgEffectPaint.image(t.source().path()).spanning(space(span, whole))
                        .tiled(t.scale(), t.angle(), t.phaseX(), t.phaseY());
                yield t.fixed() ? tiled.fixedToCanvas() : tiled;
            }
            case CgUiImage.Material m -> materialPaint(m);
            case CgUiImage.CrossFade f when MaterialArguments.id(f) != null -> materialPaint(f);
            case CgUiImage.None none -> null;
            default -> {
                warnOnce("effects paint in a colour, a gradient, a picture or a material: " + image.css() + " is left out");
                yield null;
            }
        };
    }

    /**
     * A material layer's paint: the child its arguments make, or, mid-transition and where they change often, one child
     * written before each draw. Sides that cannot mix swap at halfway.
     */
    private static CgEffectPaint materialPaint(CgUiImage image) {
        CgEffectPaint paint = CgEffectPaint.material(MaterialArguments.id(image));
        if (image instanceof CgUiImage.Material m && !MaterialArguments.changesOften(m)) {
            return m.arguments().isEmpty() ? paint
                    : paint.drawnAs(m.arguments(), loaded -> MaterialArguments.child(loaded, m), null);
        }
        MaterialArguments.Moving[] now = new MaterialArguments.Moving[1];
        return paint.drawnAs(image, loaded -> {
            now[0] = MaterialArguments.moving(loaded, image);
            return now[0] != null ? now[0].child()
                    : MaterialArguments.child(loaded, MaterialArguments.nearer(image, 0f));
        }, values -> {
            if (now[0] != null) now[0].write(values);
        });
    }

    private static CgEffectPaint.Space space(PaintBreak span, CgEffectPaint.Space whole) {
        return switch (span) {
            case BOUNDING_BOX -> whole;
            case CLONE -> CgEffectPaint.Space.LINE;
            case GLYPH -> CgEffectPaint.Space.GLYPH;
        };
    }

    private static CgEffect.Step.Builder side(CgEffect.Step.Builder step, Bevel.Side side, CgBevel bevel, Inputs in) {
        return step.bevel(bevel).paint(side.argb()).opacity(side.opacity()).blend(side.blend().mode())
                .light(in.lightAngle(), in.lightAltitude());
    }

    private static void addShadows(List<Part> out, String prefix, ShadowList shadows, int currentColor, boolean inset,
                                   boolean stroked, int scope, float lightAngle) {
        for (int i = shadows.size() - 1; i >= 0; i--) {
            Shadow s = shadows.get(i);
            if (s.inset() != inset) continue;
            // A shadow with no offset is a glow, as Photoshop's layer styles name it
            List<Weighted> paints = new ArrayList<>(2);
            if (s.material() != null) weighted(s.material(), PaintBreak.BOUNDING_BOX, CgEffectPaint.Space.RUN, 1f, paints);
            int count = s.material() != null ? paints.size() : 1;
            for (int k = 0; k < count; k++) {
                String id = prefix + i + (k == 0 ? "" : "-" + k);
                Shadow.Falloff falloff = s.falloff();
                float x = s.x(), y = s.y();
                if (falloff != null && falloff.cast()) {
                    // Away from the light, y down
                    double radians = Math.toRadians(lightAngle);
                    x = (float) (-Math.cos(radians) * falloff.lightDistance());
                    y = (float) (Math.sin(radians) * falloff.lightDistance());
                }
                CgEffect.Step.Builder layer = x == 0f && y == 0f && (falloff == null || !falloff.cast())
                        ? inset ? CgEffect.innerGlow(id) : CgEffect.outerGlow(id)
                        : (inset ? CgEffect.innerShadow(id) : CgEffect.dropShadow(id)).offset(x, y);
                if (falloff != null) {
                    layer.contour(falloff.contour()).contourSmooth(falloff.antiAliased()).noise(falloff.noise())
                            .range(falloff.range()).jitter(falloff.jitter()).precise(falloff.precise())
                            .fromCentre(falloff.fromCentre()).knockout(falloff.knockout());
                }
                // `fill` casts from the shape alone; without it a shadow includes the stroke, as browsers draw it
                layer.blur(s.sigma()).spread(s.spread()).outlined(stroked && !s.fromFill())
                        .blend(s.blend().mode());
                if (s.material() != null) {
                    out.add(new Part(layer.paint(paints.get(k).paint()).opacity(paints.get(k).weight()), scope, 0));
                } else {
                    out.add(new Part(layer.paint(s.color().resolve(currentColor)), scope, 0));
                }
            }
        }
    }

    /**
     * How far the stroke reaches outside the shape, in local pixels: all of an outset stroke, half of a centred one, none
     * of an inset one. For a widget's {@code inkOverflow}, and the reach of a shadow, which includes the stroke.
     */
    public static float outwardPx(GeneralGroup general) {
        float fontSize = general.fontSize();
        if (fontSize <= 0f) return 0f;
        float px = 0f;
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
     * How far a shape paints past its box, per side: the stroke's outward reach, and for each outer shadow its offset
     * plus {@code ceil(3 * sigma)} plus its spread plus that same reach, Blink's {@code ShadowData::RectOutsets}. Inset
     * shadows stay inside and add nothing.
     *
     * <pre>{@code
     * return CssEffects.inkOverflow(general.textShadow(), CssEffects.outwardPx(general));   // a widget's inkOverflow
     * }</pre>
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
            // A shadow cast from the light may fall any way
            if (s.falloff() != null && s.falloff().cast()) blurAndSpread += Math.abs(s.falloff().lightDistance());
            left = Math.max(left, blurAndSpread - s.x());
            right = Math.max(right, blurAndSpread + s.x());
            top = Math.max(top, blurAndSpread - s.y());
            bottom = Math.max(bottom, blurAndSpread + s.y());
        }
        return left == 0f && top == 0f && right == 0f && bottom == 0f
                ? InkOverflow.NONE : new InkOverflow(left, top, right, bottom);
    }
}
