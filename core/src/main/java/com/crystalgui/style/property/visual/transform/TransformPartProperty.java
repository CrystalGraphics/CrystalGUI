package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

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
        int most = function.equals("rotate") ? 1 : 2;
        // `z 45deg` names the one axis there is
        if (function.equals("rotate") && parts.size() == 2) {
            parts = new ArrayList<>(parts);
            parts.removeIf(part -> part.equalsIgnoreCase("z"));
        }
        // No third axis: one is a value the engine can't draw
        if (parts.isEmpty() || parts.size() > most) return new TransformValue("invalid");
        return new TransformValue(function + "(" + String.join(", ", parts) + ")");
    }

    private String written(Transform value) {
        if (value.isIdentity()) return "none";
        String full = StylePropertyRegistry.TRANSFORM.write(value);
        return full.substring(full.indexOf('(') + 1, full.lastIndexOf(')')).replace(",", "");
    }

    /** From or to {@code none} is from or to the function that changes nothing, so it moves rather than snaps. */
    private static Transform interpolate(Transform from, Transform to, float t) {
        if (from.isIdentity() && !to.isIdentity()) from = neutral(to);
        else if (to.isIdentity() && !from.isIdentity()) to = neutral(from);
        return TransformProperty.interpolate(from, to, t);
    }

    @Nullable
    private static Transform neutral(Transform like) {
        Transform.Op op = like.ops().get(0);
        return switch (op.kind()) {
            case TRANSLATE -> Transform.translate(0f, 0f);
            case SCALE -> Transform.scale(1f);
            default -> Transform.rotate(0f);
        };
    }
}
