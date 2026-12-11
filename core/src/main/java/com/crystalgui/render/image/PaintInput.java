package com.crystalgui.render.image;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgui.style.CssLength;
import com.crystalgui.ui.dom.UIElement;

/**
 * What CSS hands a painter besides its size: the arguments written in {@code paint(name, ...)} and the values of the
 * properties it asked for, as Chromium's Paint API does.
 *
 * <pre>{@code
 * CgUiPainter.register("mymod:stripes", new CgUiPainter() {
 *     public List<String> inputArguments() { return List.of("<length>", "<color>"); }
 *     public List<String> inputProperties() { return List.of("--phase"); }
 *     public void paint(CgCanvas canvas, float w, float h, int color) { }
 *     public void paint(CgCanvas canvas, float w, float h, int color, PaintInput in) {
 *         float step = in.length(0, 8f);                         // paint(mymod:stripes, 4px, gold)
 *         int stripe = in.color(1, color);
 *         float phase = in.number("--phase", 0f);                // --phase on the element, or inherited
 *         for (float x = phase; x < w; x += step * 2) canvas.box(x, 0, step, h).fill(stripe).draw();
 *     }
 * });
 * // .card { background: paint(mymod:stripes, 4px, gold); --phase: 3 }
 * }</pre>
 *
 * <ul>
 *   <li>An argument is checked against the painter's {@link CgUiPainter#inputArguments() syntax} when the sheet is
 *       read, if the painter is registered by then, and otherwise when it first draws: one that does not read draws
 *       nothing, and the painter is not called.</li>
 *   <li>Only the properties named in {@link CgUiPainter#inputProperties()} are read: a custom property by its
 *       {@code --name}, a built-in one by its CSS name, as the element's computed value written as text.</li>
 *   <li>Lengths are pixels, a percentage is a fraction (50% is 0.5), a colour is {@code 0xAARRGGBB}.</li>
 * </ul>
 */
public final class PaintInput {

    /** No arguments and no element: what a painter without inputs is given. */
    public static final PaintInput NONE = new PaintInput(List.of(), null);

    private final List<String> arguments;
    @Nullable
    private final UIElement element;

    public PaintInput(List<String> arguments, @Nullable UIElement element) {
        this.arguments = arguments;
        this.element = element;
    }

    /** How many arguments the sheet wrote. */
    public int arguments() {
        return arguments.size();
    }

    /** Argument {@code i} as written, or null where there is none. */
    @Nullable
    public String argument(int i) {
        return i >= 0 && i < arguments.size() ? arguments.get(i) : null;
    }

    public float number(int i, float fallback) {
        return parseNumber(argument(i), fallback);
    }

    /** A {@code <length>} argument in pixels. */
    public float length(int i, float fallback) {
        return parseLength(argument(i), fallback);
    }

    public int color(int i, int fallback) {
        return parseColor(argument(i), fallback);
    }

    /** The element's value for {@code name} as text, or null: a custom property or a built-in one it asked for. */
    @Nullable
    public String property(String name) {
        if (element == null) return null;
        if (name.startsWith("--")) return element.variable(name);
        var property = com.crystalgui.style.property.StylePropertyRegistry.byName(name);
        if (property == null) return null;
        Object value = element.computedStyle().get(property);
        return value == null ? null : value.toString();
    }

    public float number(String name, float fallback) {
        return parseNumber(property(name), fallback);
    }

    public float length(String name, float fallback) {
        return parseLength(property(name), fallback);
    }

    public int color(String name, int fallback) {
        return parseColor(property(name), fallback);
    }

    private static float parseNumber(@Nullable String text, float fallback) {
        if (text == null) return fallback;
        String t = text.trim();
        try {
            return t.endsWith("%") ? Float.parseFloat(t.substring(0, t.length() - 1)) / 100f : Float.parseFloat(t);
        } catch (NumberFormatException no) {
            return fallback;
        }
    }

    private static float parseLength(@Nullable String text, float fallback) {
        if (text == null) return fallback;
        CssLength length = CssLength.parse(text.trim());
        return length == null || length.unit() == CssLength.Unit.PERCENT ? parseNumber(text, fallback) : length.value();
    }

    private static int parseColor(@Nullable String text, int fallback) {
        if (text == null) return fallback;
        Integer argb = CgCssColors.parse(text.trim());
        return argb == null ? fallback : argb;
    }

    /**
     * Whether {@code text} is a value of {@code syntax}: {@code <length>}, {@code <number>}, {@code <integer>},
     * {@code <percentage>}, {@code <length-percentage>}, {@code <color>}, {@code <angle>}, {@code <string>},
     * {@code <custom-ident>} or {@code *}. Anything else is a keyword, which must be the text.
     */
    public static boolean matches(String syntax, String text) {
        String t = text.trim();
        return switch (syntax.trim().toLowerCase(Locale.ROOT)) {
            case "*" -> true;
            case "<number>" -> t.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?");
            case "<integer>" -> t.matches("[+-]?\\d+");
            case "<percentage>" -> t.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)%");
            case "<length>" -> t.equals("0") || isLength(t);
            case "<length-percentage>" -> t.equals("0") || isLength(t) || t.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)%");
            case "<color>" -> CgCssColors.parse(t) != null;
            case "<angle>" -> t.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)(deg|rad|grad|turn)");
            case "<string>" -> t.length() >= 2 && (t.startsWith("\"") && t.endsWith("\"") || t.startsWith("'") && t.endsWith("'"));
            case "<custom-ident>" -> t.matches("-?[A-Za-z_][\\w-]*");
            default -> syntax.trim().equalsIgnoreCase(t);
        };
    }

    private static boolean isLength(String t) {
        CssLength length = CssLength.parse(t);
        return length != null && length.unit() != CssLength.Unit.PERCENT;
    }
}
