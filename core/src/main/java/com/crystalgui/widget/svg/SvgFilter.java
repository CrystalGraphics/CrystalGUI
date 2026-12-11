package com.crystalgui.widget.svg;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.paint.effect.CgFilterGraph;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.visual.svg.SvgProperties;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * {@code <filter>}: effects a shape or group names in {@code filter: url(#id)}, applied one after another to the
 * picture it draws.
 *
 * <pre>{@code
 * SvgFilter glow = new SvgFilter().setId("glow");
 * glow.append(new SvgFilterPrimitive("feGaussianBlur").attribute("stdDeviation", "3"));
 * defs.append(glow);
 * // .lamp { filter: url(#glow) drop-shadow(2px 2px 2px black); }
 * }</pre>
 *
 * <ul>
 *   <li>These primitives are drawn: {@code feGaussianBlur}, {@code feOffset}, {@code feFlood}, {@code feMerge},
 *       {@code feBlend}, {@code feComposite} (all but {@code arithmetic}), {@code feMorphology} (of the alpha, as white),
 *       {@code feColorMatrix}, {@code feDropShadow} and {@code feComponentTransfer} with {@code linear} functions.
 *       Inputs are {@code SourceGraphic}, {@code SourceAlpha}, the one before, or a {@code result} by name.</li>
 *   <li>Any other primitive, a named {@code in}/{@code in2} other than the previous result or
 *       {@code SourceGraphic}, a {@code table}, {@code discrete} or {@code gamma} function: left out, and named once in
 *       a warning. {@code x}, {@code y}, {@code width}, {@code height} and the filter units are not read.</li>
 *   <li>The tag is {@code filter}.</li>
 * </ul>
 */
public final class SvgFilter extends SvgNode {

    public static final Name NAME = Name.of("filter");

    private static final Set<String> WARNED = new HashSet<>();

    private float rx = -0.1f, ry = -0.1f, rw = 1.2f, rh = 1.2f;
    private boolean userSpace;

    public SvgFilter() {
        super(NAME);
    }

    /**
     * The filter region: {@code x y width height}, fractions of the shape's bounds ({@code -0.1 -0.1 1.2 1.2} by
     * default), or the {@code svg}'s units where {@code userSpace}. What a primitive draws outside it is cut.
     */
    public SvgFilter region(float x, float y, float width, float height, boolean userSpace) {
        rx = x;
        ry = y;
        rw = width;
        rh = height;
        this.userSpace = userSpace;
        repaint();
        return this;
    }

    /** The region for a shape whose bounds are {@code bounds} (null: the whole svg {@code vw} by {@code vh}), as x y w h. */
    float[] regionFor(@javax.annotation.Nullable com.crystalgraphics.api.vector.CgVectorPath bounds, float vw, float vh) {
        if (userSpace || bounds == null || bounds.isEmpty()) {
            return userSpace ? new float[] {rx, ry, rw, rh} : new float[] {0f, 0f, vw, vh};
        }
        float bx = bounds.minX(), by = bounds.minY(), bw = bounds.maxX() - bx, bh = bounds.maxY() - by;
        return new float[] {bx + rx * bw, by + ry * bh, rw * bw, rh * bh};
    }

    /** The graph its primitives make, as one filter step. */
    CgFilter compile() {
        CgFilterGraph.Builder g = CgFilterGraph.builder();
        java.util.Map<String, Integer> named = new java.util.HashMap<>();
        int previous = CgFilterGraph.SOURCE_GRAPHIC;
        boolean any = false;
        for (UIElement child : children()) {
            if (!(child instanceof SvgFilterPrimitive p)) continue;
            int in = input(p.attribute("in"), previous, named, p);
            int in2 = input(p.attribute("in2"), previous, named, p);
            int made = -3;
            switch (p.primitive()) {
                case "feGaussianBlur" -> {
                    float[] s = p.numbers("stdDeviation");
                    float x = s.length > 0 ? s[0] : 0f, y = s.length > 1 ? s[1] : x;
                    made = x <= 0f && y <= 0f ? in : g.blur(in, Math.max(0f, x), Math.max(0f, y));
                }
                case "feOffset" -> made = g.offset(in, p.number("dx", 0f), p.number("dy", 0f));
                case "feFlood" -> made = g.flood(floodColor(p));
                case "feMerge" -> {
                    java.util.List<Integer> inputs = new java.util.ArrayList<>();
                    for (UIElement node : p.children()) {
                        if (node instanceof SvgFilterPrimitive m && m.primitive().equals("feMergeNode")) {
                            inputs.add(input(m.attribute("in"), previous, named, p));
                        }
                    }
                    if (inputs.isEmpty()) made = in;
                    else made = g.merge(inputs.stream().mapToInt(Integer::intValue).toArray());
                }
                case "feBlend" -> made = g.blend(in, in2, blendMode(p.attribute("mode")));
                case "feComposite" -> {
                    String operator = p.attribute("operator") == null ? "over" : p.attribute("operator");
                    CgFilterGraph.Operator op = switch (operator) {
                        case "in" -> CgFilterGraph.Operator.IN;
                        case "out" -> CgFilterGraph.Operator.OUT;
                        case "atop" -> CgFilterGraph.Operator.ATOP;
                        case "xor" -> CgFilterGraph.Operator.XOR;
                        case "over" -> CgFilterGraph.Operator.OVER;
                        default -> null;
                    };
                    if (op == null) {
                        warn("feComposite operator=" + operator, "it");
                        made = in;
                    } else {
                        made = g.composite(in, in2, op);
                    }
                }
                case "feMorphology" -> {
                    float[] r = p.numbers("radius");
                    float rx = r.length > 0 ? r[0] : 0f, ry = r.length > 1 ? r[1] : rx;
                    boolean erode = "erode".equals(p.attribute("operator"));
                    made = rx <= 0f && ry <= 0f ? in : g.morphology(in, erode ? -rx : rx, erode ? -ry : ry);
                }
                case "feColorMatrix" -> {
                    float[] m = colorMatrixOf(p);
                    made = m == null ? in : g.matrix(in, m);
                }
                case "feDropShadow" -> {
                    float[] s = p.numbers("stdDeviation");
                    float x = s.length > 0 ? s[0] : 2f, y = s.length > 1 ? s[1] : x;
                    made = g.dropShadow(in, p.number("dx", 2f), p.number("dy", 2f), x, y, 0f, floodColor(p));
                }
                case "feComponentTransfer" -> {
                    float[] m = componentTransferOf(p);
                    made = m == null ? in : g.matrix(in, m);
                }
                default -> {
                    warn(p.primitive(), "it");
                    made = in;
                }
            }
            any = true;
            previous = made;
            String result = p.attribute("result");
            if (result != null && !result.isBlank()) named.put(result.trim(), made);
        }
        // What a graph of no node, or one that only passes the picture through, adds is nothing
        if (!any || previous < 0) return CgFilter.NONE;
        return CgFilter.graph(g.build());
    }

    private int input(String name, int previous, java.util.Map<String, Integer> named, SvgFilterPrimitive at) {
        if (name == null || name.isBlank()) return previous;
        return switch (name.trim()) {
            case "SourceGraphic" -> CgFilterGraph.SOURCE_GRAPHIC;
            case "SourceAlpha" -> CgFilterGraph.SOURCE_ALPHA;
            case "BackgroundImage", "BackgroundAlpha", "FillPaint", "StrokePaint" -> {
                warn(at.primitive() + " in=" + name, "reading it: SourceGraphic is read instead");
                yield CgFilterGraph.SOURCE_GRAPHIC;
            }
            default -> {
                Integer found = named.get(name.trim());
                if (found == null) warn(at.primitive() + " in=" + name, "reading a result that is not made before it");
                yield found == null ? previous : found;
            }
        };
    }

    private static int floodColor(SvgFilterPrimitive p) {
        var style = p.computedStyle();
        return SvgPainter.scaleAlpha(style.get(SvgProperties.FLOOD_COLOR), style.get(SvgProperties.FLOOD_OPACITY));
    }

    private static CgBlendMode blendMode(String mode) {
        return switch (mode == null ? "normal" : mode) {
            case "multiply" -> CgBlendMode.MULTIPLY;
            case "screen" -> CgBlendMode.SCREEN;
            case "darken" -> CgBlendMode.DARKEN;
            case "lighten" -> CgBlendMode.LIGHTEN;
            case "overlay" -> CgBlendMode.OVERLAY;
            case "color-dodge" -> CgBlendMode.COLOR_DODGE;
            case "color-burn" -> CgBlendMode.COLOR_BURN;
            case "hard-light" -> CgBlendMode.HARD_LIGHT;
            case "soft-light" -> CgBlendMode.SOFT_LIGHT;
            case "difference" -> CgBlendMode.DIFFERENCE;
            case "exclusion" -> CgBlendMode.EXCLUSION;
            case "hue" -> CgBlendMode.HUE;
            case "saturation" -> CgBlendMode.SATURATION;
            case "color" -> CgBlendMode.COLOR;
            case "luminosity" -> CgBlendMode.LUMINOSITY;
            default -> CgBlendMode.PREMULTIPLIED;
        };
    }

    private static float[] colorMatrixOf(SvgFilterPrimitive p) {
        String type = p.attribute("type") == null ? "matrix" : p.attribute("type");
        float[] v = p.numbers("values");
        return switch (type) {
            case "saturate" -> saturateMatrix(v.length > 0 ? Math.max(0f, v[0]) : 1f);
            case "hueRotate" -> hueMatrix(v.length > 0 ? v[0] : 0f);
            case "luminanceToAlpha" -> new float[] {
                    0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.2125f, 0.7154f, 0.0721f, 0f, 0f};
            default -> v.length == 20 ? v : null;
        };
    }

    /** SVG's {@code saturate} matrix. */
    private static float[] saturateMatrix(float s) {
        return new float[] {
                0.213f + 0.787f * s, 0.715f - 0.715f * s, 0.072f - 0.072f * s, 0f, 0f,
                0.213f - 0.213f * s, 0.715f + 0.285f * s, 0.072f - 0.072f * s, 0f, 0f,
                0.213f - 0.213f * s, 0.715f - 0.715f * s, 0.072f + 0.928f * s, 0f, 0f,
                0f, 0f, 0f, 1f, 0f};
    }

    /** SVG's {@code hueRotate} matrix. */
    private static float[] hueMatrix(float degrees) {
        double r = Math.toRadians(degrees);
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        return new float[] {
                0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f, 0f, 0f,
                0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f, 0f, 0f,
                0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f};
    }

    private static float[] componentTransferOf(SvgFilterPrimitive p) {
        float[] m = {1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f};
        boolean any = false;
        for (UIElement child : p.children()) {
            if (!(child instanceof SvgFilterPrimitive f)) continue;
            int row = switch (f.primitive()) {
                case "feFuncR" -> 0;
                case "feFuncG" -> 1;
                case "feFuncB" -> 2;
                case "feFuncA" -> 3;
                default -> -1;
            };
            if (row < 0) continue;
            String type = f.attribute("type") == null ? "identity" : f.attribute("type").toLowerCase(Locale.ROOT);
            if (type.equals("identity")) continue;
            if (!type.equals("linear")) {
                warn(f.primitive() + " type=" + type, "it");
                continue;
            }
            m[row * 5 + row] = f.number("slope", 1f);
            m[row * 5 + 4] = f.number("intercept", 0f);
            any = true;
        }
        return any ? m : null;
    }

    private static void warn(String what, String subject) {
        synchronized (WARNED) {
            if (WARNED.add(what)) CrystalGuiCore.LOGGER.warn("[cgui] svg filter: {} is not drawn yet, leaving {} out", what, subject);
        }
    }
}
