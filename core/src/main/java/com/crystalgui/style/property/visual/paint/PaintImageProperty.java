package com.crystalgui.style.property.visual.paint;

import com.crystalgui.render.image.MaterialArguments;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.image.ImageValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CSS Fill and Stroke 3's {@code fill-image} and {@code stroke-image}: {@code <paint>#}, layers painted on text and on
 * pictures' strokes and overlays, the first on top, as {@code background-image} layers a box.
 *
 * <pre>{@code
 * .title   { fill-color: transparent; fill-image: linear-gradient(to bottom, #FFF8D0, #FFC840 50%, #D08A10 52%); }
 * .inferno { fill-color: transparent; fill-image: material(mymod:fire); }
 * .sheen   { fill-image: material(mymod:sheen), linear-gradient(90deg, gold, orange); }
 * .burst   { stroke-image: distance-gradient(red, gold, transparent); stroke-width: 4px; }
 * .scales  { fill-image: pattern(url(mymod:textures/scales.png), 0.5, 30deg); }
 * }</pre>
 *
 * <ul>
 *   <li>A layer is {@code none}, a gradient ({@code linear-}, {@code radial-}, {@code conic-}, and ours
 *       {@code reflected-}, {@code diamond-}, {@code distance-gradient}), a {@code url()} picture, {@code pattern()} or
 *       {@code material(<id>)}. Anything else is refused and the declaration skipped.</li>
 *   <li>A gradient toward a corner is refused, and what a gradient spans is read as square: a {@code circle} follows the
 *       span's shape, and a length in px is refused.</li>
 *   <li>{@code fill-color} draws under every layer, as {@code background-color} does: write {@code transparent} where
 *       an image should stand alone.</li>
 *   <li>Two gradients of one shape slide in a transition; any other change swaps at the halfway point, as CSS does for
 *       images it can't interpolate.</li>
 * </ul>
 */
public final class PaintImageProperty extends StyleProperty<CgUiImage> {

    public PaintImageProperty(String name) {
        super(name, CgUiImage.class, CgUiImage.NONE, Value::new);
        setAllowTransition(true);
        setInterpolator(PaintImageProperty::interpolate);
    }

    @Override
    public String write(CgUiImage value) {
        return value.css();
    }

    /** Each layer of {@code image}, the first on top; {@code none} is no layer. */
    public static List<CgUiImage> layers(CgUiImage image) {
        if (image instanceof CgUiImage.Layers l) return l.layers();
        return image instanceof CgUiImage.None ? List.of() : List.of(image);
    }

    private static CgUiImage interpolate(CgUiImage from, CgUiImage to, float t) {
        CgUiImage between = CgUiImage.interpolate(from, to, t);
        boolean drawable = true;
        // A mix of one material's arguments is that material; any other cross-fade is its two ends, one over the other
        for (CgUiImage layer : layers(between)) drawable &= paintable(layer);
        return drawable ? between : t < 0.5f ? from : to;
    }

    private static boolean paintable(CgUiImage image) {
        if (image instanceof CgUiImage.CrossFade f) {
            return MaterialArguments.id(f) != null || paintable(f.from()) && paintable(f.to());
        }
        return image instanceof CgUiImage.Material || image instanceof CgUiImage.Gradient || image instanceof CgUiImage.Picture
                || image instanceof CgUiImage.Tiled || image instanceof CgUiImage.None;
    }

    /** Parses {@code <paint>#}, refusing what text can't draw. */
    public static final class Value extends StyleValue<CgUiImage> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected CgUiImage doCompute(String raw) {
            List<String> parts = CssParsingUtil.splitTopLevelCommas(raw.trim());
            List<CgUiImage> out = new ArrayList<>(parts.size());
            for (String part : parts) out.add(layer(part.trim()));
            return out.size() == 1 ? out.get(0) : CgUiImage.layers(out);
        }

        private static CgUiImage layer(String css) {
            String lower = css.toLowerCase(Locale.ROOT);
            if (lower.equals("none")) return CgUiImage.NONE;
            CgUiImage image = ImageValue.parse(css);
            if (image instanceof CgUiImage.Material || image instanceof CgUiImage.Picture
                    || image instanceof CgUiImage.Tiled || image instanceof CgUiImage.Gradient g && g.fitsAnySpan()
                    // url(file.svg#id) is a drawing's paint server
                    || image instanceof CgUiImage.Icon icon && icon.source().indexOf('#') >= 0) {
                return image;
            }
            throw new IllegalArgumentException("an effect paints a gradient (not toward a corner, nor sized in px), a"
                    + " url() picture, pattern() or material(), not " + css);
        }
    }
}
