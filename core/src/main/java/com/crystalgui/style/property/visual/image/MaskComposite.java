package com.crystalgui.style.property.visual.image;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgui.style.property.StyleValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * CSS {@code mask-composite}: how each layer of {@code mask} combines with the layers below it, the first layer being
 * on top.
 *
 * <pre>{@code
 * .cut-out { mask: url(mymod:hole.png), linear-gradient(white, white); mask-composite: exclude; }
 * .overlap { mask: shape(checkmark) intersect, linear-gradient(90deg, white, transparent); }
 * }</pre>
 *
 * <pre>{@code
 * element.generalStyle(g -> g.maskComposite(new MaskComposite(List.of(MaskComposite.Operator.SUBTRACT))));
 * }</pre>
 *
 * <ul>
 *   <li>A shorter list repeats and a longer one is cut, as CSS's layer lists do.</li>
 *   <li>The bottom layer's operator does nothing: there is nothing under it.</li>
 * </ul>
 */
public record MaskComposite(List<Operator> operators) {

    /** Porter-Duff's operators, a layer being the source and everything below it the destination. */
    public enum Operator {
        /** The layer over what is below. */
        ADD(CgBlendMode.PREMULTIPLIED),
        /** The layer where nothing is below it. */
        SUBTRACT(CgBlendMode.SOURCE_OUT),
        /** The layer where something is below it. */
        INTERSECT(CgBlendMode.SOURCE_IN),
        /** The layer and what is below where only one of them is. */
        EXCLUDE(CgBlendMode.XOR);

        private final CgBlendMode blend;

        Operator(CgBlendMode blend) {
            this.blend = blend;
        }

        /** How a canvas layer holding this layer's picture composites onto those below. */
        public CgBlendMode blend() {
            return blend;
        }

        public String css() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** {@code add}, the initial value. */
    public static final MaskComposite ADD = new MaskComposite(List.of(Operator.ADD));

    public MaskComposite {
        if (operators.isEmpty()) throw new IllegalArgumentException("mask-composite needs an operator");
        operators = List.copyOf(operators);
    }

    /** The operator of layer {@code i}, the list repeated. */
    public Operator at(int i) {
        return operators.get(i % operators.size());
    }

    public String css() {
        return operators.stream().map(Operator::css).collect(Collectors.joining(", "));
    }

    /** The operator {@code word} names, or null. */
    public static Operator operator(String word) {
        String name = word.trim().toLowerCase(Locale.ROOT);
        for (Operator o : Operator.values()) if (o.css().equals(name)) return o;
        return null;
    }

    /** Parses a comma list of operators; anything else is refused, so the declaration is skipped. */
    public static final class Value extends StyleValue<MaskComposite> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected MaskComposite doCompute(String raw) {
            List<Operator> out = new ArrayList<>();
            for (String part : raw.split(",", -1)) {
                Operator o = operator(part);
                if (o == null) throw new IllegalArgumentException("not a mask-composite operator: " + part.trim());
                out.add(o);
            }
            return new MaskComposite(out);
        }
    }
}
