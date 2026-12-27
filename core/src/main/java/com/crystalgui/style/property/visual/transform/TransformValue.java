package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses CSS's {@code transform} function list into a {@link Transform}.
 *
 * <pre>
 *   transform: none                                   -> IDENTITY
 *   transform: translate(10px, 5px)                   -> one TRANSLATE
 *   transform: translateX(50%)                        -> TRANSLATE(50%, 0) — percentages are of the
 *                                                        element's own box, as in CSS
 *   transform: scale(2)                               -> SCALE(2, 2) — one argument means both axes
 *   transform: rotate(45deg) scale(0.5)               -> rotate FIRST, then scale in the rotated space
 * </pre>
 *
 * <p>Order is preserved and is meaningful: {@code translate(10px) scale(2)} is not
 * {@code scale(2) translate(10px)}. See {@link Transform} for why the value type is a list.</p>
 *
 * <p>Anything unrecognised — an unknown function, a missing unit on an angle, a wrong argument count —
 * yields {@code null}, which {@link StyleValue#compute()} logs and treats as an unset declaration. That
 * is deliberately all-or-nothing: silently dropping one bad function out of a chain would produce a
 * transform the author never wrote.</p>
 */
public class TransformValue extends StyleValue<Transform> implements FontRelative<Transform> {

    private final String written;
    /** Asked on every animated frame, so worked out once. */
    private final boolean em;

    public TransformValue(String rawValue) {
        super(rawValue);
        this.written = rawValue;
        this.em = rawValue != null && FontRelative.mentionsEm(rawValue);
    }

    @Override
    protected @Nullable Transform doCompute(String rawValue) {
        return parse(FontRelative.inPixels(rawValue, REFERENCE_FONT_SIZE));
    }

    @Override
    public boolean isFontRelative() {
        return em;
    }

    @Override
    public Transform resolveAgainst(float fontSize) {
        return parse(FontRelative.inPixels(written, fontSize));
    }

    static @Nullable Transform parse(String rawValue) {
        if (rawValue == null) return null;
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.equalsIgnoreCase("none")) return Transform.IDENTITY;

        List<Transform.Op> ops = new ArrayList<>();
        for (String token : CssParsingUtil.splitComponents(trimmed)) {
            if (token.regionMatches(true, 0, "matrix(", 0, 7)) {
                if (!matrix(token, ops)) return null;
                continue;
            }
            if (token.regionMatches(true, 0, "translate3d(", 0, 12) || token.regionMatches(true, 0, "scale3d(", 0, 8)
                    || token.regionMatches(true, 0, "matrix3d(", 0, 9)) {
                if (!threeD(token, ops)) return null;
                continue;
            }
            Transform.Op op = parseFunction(token);
            if (op == null) return null;
            ops.add(op);
        }
        return ops.isEmpty() ? null : Transform.of(ops);
    }

    /**
     * {@code matrix(a, b, c, d, e, f)} as the translate, rotate, skewX and scale that compose to it, so it transitions
     * against them.
     */
    private static boolean matrix(String token, List<Transform.Op> into) {
        if (!token.endsWith(")")) return false;
        List<String> args = CssParsingUtil.splitTopLevelCommas(token.substring(7, token.length() - 1));
        if (args.size() != 6) return false;
        float[] m = new float[6];
        for (int i = 0; i < 6; i++) {
            Float each = number(args.get(i));
            if (each == null || args.get(i).trim().endsWith("%")) return false;
            m[i] = each;
        }
        float a = m[0], b = m[1], c = m[2], d = m[3];
        // One that flattens has no rotation or skew to read, and CSS blends nothing with it: it stays a matrix
        if (Math.abs(a * d - b * c) < 1e-6f) {
            into.add(Transform.Op.matrix3d(List.of(a, b, 0f, 0f, c, d, 0f, 0f, 0f, 0f, 1f, 0f, m[4], m[5], 0f, 1f)));
            return true;
        }
        float sx = (float) Math.hypot(a, b);
        float angle = (float) Math.atan2(b, a);
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
        float shear = cos * c + sin * d, sy = -sin * c + cos * d;
        into.add(Transform.Op.translate(LengthPercent.px(m[4]), LengthPercent.px(m[5])));
        if (angle != 0f) into.add(Transform.Op.rotate(angle));
        if (shear != 0f && sy != 0f) into.add(Transform.Op.skew((float) Math.atan(shear / sy), 0f));
        into.add(Transform.Op.scale(sx, sy));
        return true;
    }

    /** @return the op, or {@code null} if {@code token} is not a supported {@code name(args)} call. */
    private static @Nullable Transform.Op parseFunction(String token) {
        int open = token.indexOf('(');
        if (open <= 0 || !token.endsWith(")")) return null;

        String name = token.substring(0, open).trim().toLowerCase(Locale.ROOT);
        List<String> args = CssParsingUtil.splitTopLevelCommas(token.substring(open + 1, token.length() - 1));
        args.replaceAll(String::trim);
        if (args.size() == 1 && args.get(0).isEmpty()) return null;

        return switch (name) {
            // Percentages resolve against the element's own box, which is exactly LengthPercent's model.
            case "translate" -> args.size() == 1 ? translate(args.get(0), "0")
                    : args.size() == 2 ? translate(args.get(0), args.get(1))
                    : null;
            case "translatex" -> args.size() == 1 ? translate(args.get(0), "0") : null;
            case "translatey" -> args.size() == 1 ? translate("0", args.get(0)) : null;

            // CSS: one argument scales BOTH axes, unlike translate where the second defaults to zero.
            case "scale" -> args.size() == 1 ? scale(args.get(0), args.get(0))
                    : args.size() == 2 ? scale(args.get(0), args.get(1))
                    : null;
            case "scalex" -> args.size() == 1 ? scale(args.get(0), "1") : null;
            case "scaley" -> args.size() == 1 ? scale("1", args.get(0)) : null;

            case "rotate" -> args.size() == 1 ? rotate(args.get(0)) : null;

            case "skew" -> args.size() == 1 ? skew(args.get(0), "0")
                    : args.size() == 2 ? skew(args.get(0), args.get(1))
                    : null;
            case "skewx" -> args.size() == 1 ? skew(args.get(0), "0") : null;
            case "skewy" -> args.size() == 1 ? skew("0", args.get(0)) : null;

            case "translatez" -> args.size() == 1 ? translateZ(args.get(0)) : null;
            case "scalez" -> args.size() == 1 ? scaleZ(args.get(0)) : null;
            case "rotatez" -> args.size() == 1 ? rotate(args.get(0)) : null;
            case "rotatex", "rotatey" -> {
                Float radians = args.size() == 1 ? CssAngle.parse(args.get(0)) : null;
                yield radians == null ? null
                        : name.equals("rotatex") ? Transform.Op.rotateX(radians) : Transform.Op.rotateY(radians);
            }
            case "rotate3d" -> {
                if (args.size() != 4) yield null;
                Float x = number(args.get(0)), y = number(args.get(1)), z = number(args.get(2));
                Float radians = CssAngle.parse(args.get(3));
                yield x == null || y == null || z == null || radians == null ? null
                        : Transform.Op.rotate3d(x, y, z, radians);
            }
            case "perspective" -> {
                if (args.size() != 1) yield null;
                if (args.get(0).equalsIgnoreCase("none")) yield Transform.Op.perspective(0f);
                LengthPercent distance = LengthPercent.parse(args.get(0));
                yield distance == null || distance.percent || distance.value < 0f ? null
                        : Transform.Op.perspective(Math.max(1f, distance.value));
            }

            default -> null;
        };
    }

    /** {@code translate3d()} and {@code scale3d()}, each their flat function and the depth's; {@code matrix3d()}. */
    private static boolean threeD(String token, List<Transform.Op> into) {
        int open = token.indexOf('(');
        if (open < 0 || !token.endsWith(")")) return false;
        String name = token.substring(0, open).trim().toLowerCase(Locale.ROOT);
        List<String> args = CssParsingUtil.splitTopLevelCommas(token.substring(open + 1, token.length() - 1));
        args.replaceAll(String::trim);
        Transform.Op flat, deep;
        switch (name) {
            case "translate3d" -> {
                if (args.size() != 3) return false;
                flat = translate(args.get(0), args.get(1));
                deep = translateZ(args.get(2));
            }
            case "scale3d" -> {
                if (args.size() != 3) return false;
                flat = scale(args.get(0), args.get(1));
                deep = scaleZ(args.get(2));
            }
            case "matrix3d" -> {
                if (args.size() != 16) return false;
                List<Float> cells = new ArrayList<>(16);
                for (String each : args) {
                    Float cell = number(each);
                    if (cell == null || each.endsWith("%")) return false;
                    cells.add(cell);
                }
                into.add(Transform.Op.matrix3d(cells));
                return true;
            }
            default -> {
                return false;
            }
        }
        if (flat == null || deep == null) return false;
        into.add(flat);
        into.add(deep);
        return true;
    }

    private static @Nullable Transform.Op translateZ(String z) {
        LengthPercent length = LengthPercent.parse(z);
        return length == null || z.contains("%") ? null : Transform.Op.translateZ(length.value);
    }

    private static @Nullable Transform.Op scaleZ(String z) {
        Float value = number(z);
        return value == null ? null : Transform.Op.scaleZ(value);
    }

    private static @Nullable Transform.Op translate(String x, String y) {
        LengthPercent lx = LengthPercent.parse(x);
        LengthPercent ly = LengthPercent.parse(y);
        return (lx == null || ly == null) ? null : Transform.Op.translate(lx, ly);
    }

    private static @Nullable Transform.Op scale(String x, String y) {
        Float fx = number(x);
        Float fy = number(y);
        return (fx == null || fy == null) ? null : Transform.Op.scale(fx, fy);
    }

    private static @Nullable Transform.Op rotate(String angle) {
        Float radians = CssAngle.parse(angle);
        return radians == null ? null : Transform.Op.rotate(radians);
    }

    private static @Nullable Transform.Op skew(String x, String y) {
        Float rx = CssAngle.parse(x);
        Float ry = CssAngle.parse(y);
        return (rx == null || ry == null) ? null : Transform.Op.skew(rx, ry);
    }

    /** A multiplier: a number, or a percentage of one. */
    private static @Nullable Float number(String raw) {
        String text = raw.trim();
        boolean percent = text.endsWith("%");
        try {
            float value = Float.parseFloat(percent ? text.substring(0, text.length() - 1) : text);
            return percent ? value / 100f : value;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
