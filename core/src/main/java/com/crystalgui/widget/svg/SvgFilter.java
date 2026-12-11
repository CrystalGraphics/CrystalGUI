package com.crystalgui.widget.svg;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.crystalgraphics.api.paint.effect.CgFilter;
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
 *   <li>These primitives are drawn: {@code feGaussianBlur}, {@code feColorMatrix} (all four types),
 *       {@code feDropShadow}, and {@code feComponentTransfer} with {@code linear} (or {@code identity}) functions.
 *       They run in order, each on the one before: the engine's filter chain has no named results yet.</li>
 *   <li>Any other primitive, a named {@code in}/{@code in2} other than the previous result or
 *       {@code SourceGraphic}, a {@code table}, {@code discrete} or {@code gamma} function: left out, and named once in
 *       a warning. {@code x}, {@code y}, {@code width}, {@code height} and the filter units are not read.</li>
 *   <li>The tag is {@code filter}.</li>
 * </ul>
 */
public final class SvgFilter extends SvgNode {

    public static final Name NAME = Name.of("filter");

    private static final Set<String> WARNED = new HashSet<>();

    public SvgFilter() {
        super(NAME);
    }

    /** The chain its primitives make. */
    CgFilter compile() {
        CgFilter chain = CgFilter.NONE;
        for (UIElement child : children()) {
            if (!(child instanceof SvgFilterPrimitive p)) continue;
            String in = p.attribute("in");
            if (in != null && !in.isBlank() && !in.equals("SourceGraphic")) {
                warn(p.primitive() + " in=" + in, "reading " + in);
                continue;
            }
            CgFilter step = switch (p.primitive()) {
                case "feGaussianBlur" -> blur(p);
                case "feColorMatrix" -> colorMatrix(p);
                case "feDropShadow" -> dropShadow(p);
                case "feComponentTransfer" -> componentTransfer(p);
                default -> {
                    warn(p.primitive(), "it");
                    yield null;
                }
            };
            if (step != null) chain = chain.then(step);
        }
        return chain;
    }

    private static CgFilter blur(SvgFilterPrimitive p) {
        float[] s = p.numbers("stdDeviation");
        float x = s.length > 0 ? s[0] : 0f, y = s.length > 1 ? s[1] : x;
        return x <= 0f && y <= 0f ? null : CgFilter.blur(Math.max(0f, x), Math.max(0f, y));
    }

    private static CgFilter dropShadow(SvgFilterPrimitive p) {
        float[] s = p.numbers("stdDeviation");
        float x = s.length > 0 ? s[0] : 2f, y = s.length > 1 ? s[1] : x;
        var style = p.computedStyle();
        int argb = SvgPainter.scaleAlpha(style.get(SvgProperties.FLOOD_COLOR), style.get(SvgProperties.FLOOD_OPACITY));
        return CgFilter.dropShadow(p.number("dx", 2f), p.number("dy", 2f), x, y, argb);
    }

    private static CgFilter colorMatrix(SvgFilterPrimitive p) {
        String type = p.attribute("type") == null ? "matrix" : p.attribute("type");
        float[] v = p.numbers("values");
        return switch (type) {
            case "saturate" -> CgFilter.saturate(v.length > 0 ? Math.max(0f, v[0]) : 1f);
            case "hueRotate" -> CgFilter.hueRotate(v.length > 0 ? v[0] : 0f);
            case "luminanceToAlpha" -> CgFilter.matrix(new float[] {
                    0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.2125f, 0.7154f, 0.0721f, 0f, 0f});
            default -> v.length == 20 ? CgFilter.matrix(v) : null;
        };
    }

    private static CgFilter componentTransfer(SvgFilterPrimitive p) {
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
        return any ? CgFilter.matrix(m) : null;
    }

    private static void warn(String what, String subject) {
        synchronized (WARNED) {
            if (WARNED.add(what)) CrystalGuiCore.LOGGER.warn("[cgui] svg filter: {} is not drawn yet, leaving {} out", what, subject);
        }
    }
}
