package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * {@code translate}, {@code rotate} or {@code scale} on its own, applied before {@code transform} in that order:
 * {@code translate: 10px 5px; rotate: 15deg; scale: 1.2}. Each animates apart from the others.
 */
public final class TransformPartProperty extends StyleProperty<Transform> {

    private final String function;

    public TransformPartProperty(String name) {
        super(name, Transform.class, Transform.IDENTITY, raw -> parse(name, raw));
        this.function = name;
        setAllowTransition(true);
        setInterpolator(TransformPartProperty::interpolate);
        setWriter(this::written);
    }

    private static StyleValue<Transform> parse(String function, String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("none")) return StyleValue.of(raw, Transform.IDENTITY);
        List<String> parts = CssParsingUtil.splitTopLevelSpaces(text);
        if (function.equals("rotate")) return new TransformValue(rotation(parts));
        if (parts.isEmpty() || parts.size() > 3) return new TransformValue("invalid");
        if (parts.size() == 3) return new TransformValue(function + "3d(" + String.join(", ", parts) + ")");
        return new TransformValue(function + "(" + String.join(", ", parts) + ")");
    }

    /** {@code 45deg}, {@code x 45deg} or {@code 1 1 0 45deg}, the angle and axis in either order. */
    private static String rotation(List<String> parts) {
        List<String> axis = new ArrayList<>(parts);
        String angle = null;
        for (int i = 0; i < axis.size(); i++) {
            if (CssAngle.parse(axis.get(i)) != null && (axis.get(i).matches("(?i).*[a-z]") || axis.size() == 1)) {
                angle = axis.remove(i);
                break;
            }
        }
        if (angle == null) return "invalid";
        if (axis.isEmpty()) return "rotate(" + angle + ")";
        if (axis.size() == 3) return "rotate3d(" + String.join(", ", axis) + ", " + angle + ")";
        if (axis.size() != 1) return "invalid";
        return switch (axis.get(0).toLowerCase(Locale.ROOT)) {
            case "x" -> "rotateX(" + angle + ")";
            case "y" -> "rotateY(" + angle + ")";
            case "z" -> "rotate(" + angle + ")";
            default -> "invalid";
        };
    }

    private String written(Transform value) {
        if (value.isIdentity()) return "none";
        List<Transform.Op> ops = value.ops();
        Transform.Op first = ops.get(0);
        String third = ops.size() > 1 ? " " + ops.get(1).fx() : "";
        return switch (first.kind()) {
            case TRANSLATE -> first.lx() + " " + first.ly() + (third.isEmpty() ? "" : third + "px");
            case SCALE -> first.fx() + " " + first.fy() + (ops.size() > 1 && ops.get(1).fx() == 1f ? "" : third);
            case ROTATE_X -> "x " + first.fx() + "rad";
            case ROTATE_Y -> "y " + first.fx() + "rad";
            // About x or y alone, written by the axis's name
            case ROTATE_AXIS -> (first.lx().value == 1f && first.ly().value == 0f && first.fy() == 0f ? "x"
                    : first.lx().value == 0f && first.ly().value == 1f && first.fy() == 0f ? "y"
                    : first.lx().value + " " + first.ly().value + " " + first.fy()) + " " + first.fx() + "rad";
            default -> first.fx() + "rad";
        };
    }

    /** From or to {@code none} is from or to the function that changes nothing, so it moves rather than snaps. */
    private static Transform interpolate(Transform from, Transform to, float t) {
        if (from.isIdentity() && !to.isIdentity()) from = neutral(to);
        else if (to.isIdentity() && !from.isIdentity()) to = neutral(from);
        Transform start = wholeTurn(from, to), end = wholeTurn(to, from);
        from = start;
        to = end;
        Transform turned = turn(from, to, t);
        return turned != null ? turned : TransformProperty.interpolate(from, to, t);
    }

    /** A rotation by whole turns as none about {@code other}'s axis, which is what it is beside a different one. */
    private static Transform wholeTurn(Transform of, Transform other) {
        if (of.ops().size() != 1 || other.ops().size() != 1) return of;
        Transform.Op a = of.ops().get(0), b = other.ops().get(0);
        float[] u = TransformProperty.turnAxis(a), v = TransformProperty.turnAxis(b);
        if (u == null || v == null || a.fx() == 0f || TransformProperty.sameAxis(u, v)) return of;
        if (Math.abs(Math.IEEEremainder(a.fx(), 2 * Math.PI)) > 1e-4) return of;
        return Transform.of(List.of(Transform.Op.rotate3d(v[0], v[1], v[2], 0f)));
    }

    /**
     * Two turns about different axes, slerped into one turn about an axis between them, which {@code rotate} can say
     * and a matrix cannot; null for anything else.
     */
    private static Transform turn(Transform from, Transform to, float t) {
        if (t == 0f || t == 1f || from.ops().size() != 1 || to.ops().size() != 1) return null;
        Transform.Op a = from.ops().get(0), b = to.ops().get(0);
        float[] u = TransformProperty.turnAxis(a), v = TransformProperty.turnAxis(b);
        if (u == null || v == null || a.fx() == 0f || b.fx() == 0f || TransformProperty.sameAxis(u, v)) return null;
        float[] p = quaternion(u, a.fx()), q = quaternion(v, b.fx());
        double dot = 0;
        for (int i = 0; i < 4; i++) dot += p[i] * q[i];
        // The shorter way round
        double sign = dot < 0 ? -1 : 1, angle = Math.acos(Math.min(1.0, Math.abs(dot))), sine = Math.sin(angle);
        double first = sine < 1e-6 ? 1 - t : Math.sin((1 - t) * angle) / sine;
        double second = (sine < 1e-6 ? t : Math.sin(t * angle) / sine) * sign;
        double[] mixed = new double[4];
        for (int i = 0; i < 4; i++) mixed[i] = first * p[i] + second * q[i];
        double half = Math.acos(Math.max(-1.0, Math.min(1.0, mixed[3]))), length = Math.sin(half);
        if (length < 1e-6) return Transform.of(List.of(Transform.Op.rotate(0f)));
        return Transform.of(List.of(Transform.Op.rotate3d((float) (mixed[0] / length), (float) (mixed[1] / length),
                (float) (mixed[2] / length), (float) (2 * half))));
    }

    private static float[] quaternion(float[] axis, float radians) {
        float sine = (float) Math.sin(radians / 2f);
        return new float[] {axis[0] * sine, axis[1] * sine, axis[2] * sine, (float) Math.cos(radians / 2f)};
    }

    /** Each of {@code like}'s functions doing nothing. */
    private static Transform neutral(Transform like) {
        List<Transform.Op> out = new ArrayList<>();
        for (Transform.Op op : like.ops()) out.add(TransformProperty.nothing(op));
        return Transform.of(out);
    }
}
