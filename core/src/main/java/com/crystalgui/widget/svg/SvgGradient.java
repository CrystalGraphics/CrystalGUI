package com.crystalgui.widget.svg;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.CgPaint;
import com.crystalgraphics.api.paint.gradient.CgGradient;
import com.crystalgraphics.api.paint.gradient.CgSpread;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * {@code <linearGradient>} and {@code <radialGradient>}: a colour ramp a shape names as its paint,
 * {@code fill: url(#sky)}, in a stylesheet or an attribute.
 *
 * <pre>{@code
 * SvgGradient sky = SvgGradient.linear().setId("sky");          // left to right across the shape
 * sky.append(new SvgStop(0f));                                   // colours are stop-color on each stop
 * sky.append(new SvgStop(1f));
 * defs.append(sky);
 * // .sheet { fill: url(#sky); }
 * }</pre>
 *
 * <ul>
 *   <li>Coordinates are fractions of the shape's bounds ({@code objectBoundingBox}); {@link #userSpace} makes them the
 *       {@code svg}'s own units.</li>
 *   <li>A gradient with no stops of its own takes those of the one {@link #href} names.</li>
 *   <li>{@code gradientTransform} and a radial {@code fx}/{@code fy} are not drawn yet.</li>

 *   <li>Its tags are {@code lineargradient} and {@code radialgradient}: a name here is lowercase, so a selector writes
 *       them so.</li>
 *   <li>One stop paints that colour; none paints nothing.</li>
 * </ul>
 */
public final class SvgGradient extends SvgNode {

    /** A coordinate and whether it was written as a percentage. */
    private record Coord(float value, boolean percent) {
    }

    private final boolean radial;
    private final Coord[] at;
    private boolean userSpace;
    private CgSpread spread = CgSpread.PAD;
    private String href = "";

    private SvgGradient(Name name, boolean radial) {
        super(name);
        this.radial = radial;
        this.at = radial ? new Coord[] {half(), half(), half()} : new Coord[] {zero(), zero(), new Coord(1f, true), zero()};
    }

    private static Coord zero() {
        return new Coord(0f, true);
    }

    private static Coord half() {
        return new Coord(0.5f, true);
    }

    /** A gradient along a line, {@code x1 y1 x2 y2}, left to right by default. */
    public static SvgGradient linear() {
        return new SvgGradient(Name.of("lineargradient"), false);
    }

    /** A gradient outward from a centre, {@code cx cy r}, the middle and half the shape by default. */
    public static SvgGradient radial() {
        return new SvgGradient(Name.of("radialgradient"), true);
    }

    /** Sets one of {@code x1 y1 x2 y2} (linear) or {@code cx cy r} (radial); a fraction, or a percentage of the span. */
    public SvgGradient set(String name, float value, boolean percent) {
        int i = switch (name) {
            case "x1", "cx" -> 0;
            case "y1", "cy" -> 1;
            case "x2", "r" -> 2;
            case "y2" -> radial ? -1 : 3;
            default -> -1;
        };
        if (i >= 0 && i < at.length) at[i] = new Coord(value, percent);
        repaint();
        return this;
    }

    /** Whether the coordinates are the {@code svg}'s own units rather than fractions of the shape. */
    public SvgGradient userSpace(boolean on) {
        userSpace = on;
        repaint();
        return this;
    }

    /** {@code pad}, {@code reflect} or {@code repeat}. */
    public SvgGradient spread(String method) {
        spread = "reflect".equals(method) ? CgSpread.REFLECT : "repeat".equals(method) ? CgSpread.REPEAT : CgSpread.PAD;
        repaint();
        return this;
    }

    /** The id of a gradient whose stops this one uses where it has none, without the {@code #}. */
    public SvgGradient href(String id) {
        href = id == null ? "" : id.startsWith("#") ? id.substring(1) : id;
        repaint();
        return this;
    }

    /**
     * The paint for a shape whose bounds are {@code (x, y, w, h)} in an {@code svg} {@code vw} by {@code vh}, every
     * stop's alpha times {@code opacity}; null where there is nothing to paint.
     */
    @Nullable
    CgPaint paint(SvgElement root, float x, float y, float w, float h, float vw, float vh, float opacity) {
        List<int[]> stops = new ArrayList<>();
        List<Float> offsets = new ArrayList<>();
        collect(root, 0, offsets, stops);
        if (stops.isEmpty() || !(w > 0f) || !(h > 0f)) return null;
        if (stops.size() == 1) {
            return CgPaint.color(scale(stops.get(0)[0], opacity));
        }
        float[] positions = new float[offsets.size()];
        int[] colours = new int[positions.length];
        float last = 0f;
        for (int i = 0; i < positions.length; i++) {
            last = Math.max(last, offsets.get(i));
            positions[i] = last;
            colours[i] = scale(stops.get(i)[0], opacity);
        }
        CgGradient g;
        if (radial) {
            float cx = fraction(0, x, w, vw), cy = fraction(1, y, h, vh);
            float diagonal = (float) (Math.sqrt(vw * vw + vh * vh) / Math.sqrt(2.0));
            float user = at[2].percent ? at[2].value * diagonal : at[2].value;
            g = userSpace ? CgGradient.radial(cx, cy, user / w, user / h) : CgGradient.radial(cx, cy, at[2].value, at[2].value);
        } else {
            g = CgGradient.between(fraction(0, x, w, vw), fraction(1, y, h, vh), fraction(2, x, w, vw), fraction(3, y, h, vh));
        }
        return g.stops(positions, colours).spread(spread);
    }

    /** Coordinate {@code i} as a fraction of the shape's span {@code size} that starts at {@code from}. */
    private float fraction(int i, float from, float size, float view) {
        Coord c = at[i];
        if (!userSpace) return c.value;
        float user = c.percent ? c.value * view : c.value;
        return (user - from) / size;
    }

    private void collect(SvgElement root, int depth, List<Float> offsets, List<int[]> stops) {
        if (depth > 8) return;
        for (UIElement child : children()) {
            if (child instanceof SvgStop stop) {
                var style = stop.computedStyle();
                int argb = style.get(SvgProperties.STOP_COLOR);
                argb = SvgPainter.scaleAlpha(argb, style.get(SvgProperties.STOP_OPACITY));
                offsets.add(stop.offset());
                stops.add(new int[] {argb});
            }
        }
        if (stops.isEmpty() && !href.isEmpty() && root.find(href) instanceof SvgGradient other && other != this) {
            other.collect(root, depth + 1, offsets, stops);
        }
    }

    private static int scale(int argb, float opacity) {
        return SvgPainter.scaleAlpha(argb, opacity);
    }
}
