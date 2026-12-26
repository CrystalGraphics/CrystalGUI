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
            case ROTATE_AXIS -> first.lx().value + " " + first.ly().value + " " + first.fy() + " " + first.fx() + "rad";
            default -> first.fx() + "rad";
        };
    }

    /** From or to {@code none} is from or to the function that changes nothing, so it moves rather than snaps. */
    private static Transform interpolate(Transform from, Transform to, float t) {
        if (from.isIdentity() && !to.isIdentity()) from = neutral(to);
        else if (to.isIdentity() && !from.isIdentity()) to = neutral(from);
        return TransformProperty.interpolate(from, to, t);
    }

    /** Each of {@code like}'s functions doing nothing. */
    private static Transform neutral(Transform like) {
        List<Transform.Op> out = new ArrayList<>();
        for (Transform.Op op : like.ops()) out.add(TransformProperty.nothing(op));
        return Transform.of(out);
    }
}
