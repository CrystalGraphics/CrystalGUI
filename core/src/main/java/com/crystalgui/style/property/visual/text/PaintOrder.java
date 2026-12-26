package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * CSS {@code paint-order}: which of a text's layers paint first, bottom to top. SVG's {@code fill}, {@code stroke} and
 * {@code markers}, and, ours, the shadows and one layer by its place in its list.
 *
 * <pre>{@code
 * .a { paint-order: stroke; }                                     // the stroke under the fill
 * .b { paint-order: shadow stroke fill(2) inset-shadow fill(1); }  // fill-image's first layer over the inset shadows
 * }</pre>
 *
 * <ul>
 *   <li>{@code shadow} is the outer {@code text-shadow}s, {@code inset-shadow} the inset ones. {@code fill(n)} is the
 *       n-th fill layer from the top ({@code fill-image}'s in order, then {@code fill-color}'s); {@code stroke(n)} the
 *       n-th layer of the stroke list. {@code fill} and {@code stroke} alone are whatever of theirs is left.</li>
 *   <li>What isn't named keeps its place: outer shadows at the bottom, inset ones over the fills and strokes, and any
 *       fill or stroke left after what is written, fills first, as SVG puts an omitted keyword after the ones given.</li>
 *   <li>{@code normal} and the single keywords {@code fill} and {@code stroke} paint as they always have: an
 *       {@code outset} stroke still goes under an opaque fill.</li>
 *   <li>{@code markers} is SVG's and names nothing on text; each step may be written once.</li>
 * </ul>
 */
public final class PaintOrder {

    /** What a step names. */
    public enum Step { SHADOW, FILL, STROKE, INSET_SHADOW }

    /**
     * One step: a whole group, or one layer of it.
     *
     * @param layer 0 for what is left of the group, or the layer's place from the top, from 1
     */
    public record Item(Step step, int layer) {
    }

    /** Fill, then stroke. The initial value, and what SVG has always done. */
    public static final PaintOrder NORMAL = new PaintOrder("normal", List.of());
    /** Same as {@link #NORMAL}; spelled out because {@code paint-order: fill} is legal CSS. */
    public static final PaintOrder FILL = new PaintOrder("fill", List.of(new Item(Step.FILL, 0)));
    /**
     * Stroke first, so the fill covers its inner half: which keeps a centred stroke from thinning the letters. With
     * {@code stroke-align: outset} there is nothing to hide, so it is an ordering choice rather than a workaround.
     */
    public static final PaintOrder STROKE = new PaintOrder("stroke", List.of(new Item(Step.STROKE, 0)));

    private final String css;
    private final List<Item> items;

    private PaintOrder(String css, List<Item> items) {
        this.css = css;
        this.items = List.copyOf(items);
    }

    /** The steps as written, bottom first; empty for {@code normal}. */
    public List<Item> items() {
        return items;
    }

    /**
     * Whether the stroke paints before the fill: the first fill or stroke written decides, and a fill or stroke left out
     * comes after the ones given, fills first, so {@code stroke} alone is stroke first and {@code normal} is not.
     *
     * <pre>{@code
     * PaintOrder.parse("stroke").strokeBeforeFill();            // true
     * PaintOrder.parse("shadow stroke fill").strokeBeforeFill(); // true: the shadow is not a fill or a stroke
     * PaintOrder.parse("fill stroke").strokeBeforeFill();       // false
     * PaintOrder.parse("normal").strokeBeforeFill();            // false
     * }</pre>
     */
    public boolean strokeBeforeFill() {
        for (Item item : items) {
            if (item.step() == Step.STROKE) return true;
            if (item.step() == Step.FILL) return false;
        }
        return false;
    }

    /** Whether it is {@code normal} or a single {@code fill} or {@code stroke}: today's order, outset under an opaque fill. */
    public boolean classic() {
        return this == NORMAL || this == FILL || this == STROKE;
    }

    public String css() {
        return css;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PaintOrder p && items.equals(p.items) && css.equals(p.css);
    }

    @Override
    public int hashCode() {
        return Objects.hash(css, items);
    }

    @Override
    public String toString() {
        return css;
    }

    /** {@code css} as an order, or null when it isn't one. */
    public static PaintOrder parse(String css) {
        String value = css.trim().toLowerCase(Locale.ROOT);
        if (value.equals("normal")) return NORMAL;
        List<Item> items = new ArrayList<>();
        for (String token : CssParsingUtil.splitTopLevelSpaces(value)) {
            Item item = item(token);
            if (item == null) {
                if (token.equals("markers")) continue;
                return null;
            }
            if (items.contains(item)) return null;
            items.add(item);
        }
        if (items.isEmpty()) return NORMAL;
        if (items.equals(FILL.items)) return FILL;
        if (items.equals(STROKE.items)) return STROKE;
        return new PaintOrder(String.join(" ", CssParsingUtil.splitTopLevelSpaces(value)), items);
    }

    private static Item item(String token) {
        switch (token) {
            case "shadow": return new Item(Step.SHADOW, 0);
            case "inset-shadow": return new Item(Step.INSET_SHADOW, 0);
            case "fill": return new Item(Step.FILL, 0);
            case "stroke": return new Item(Step.STROKE, 0);
            default: break;
        }
        for (Step step : new Step[]{Step.FILL, Step.STROKE}) {
            String open = step.name().toLowerCase(Locale.ROOT) + "(";
            if (token.startsWith(open) && token.endsWith(")")) {
                try {
                    int n = Integer.parseInt(token.substring(open.length(), token.length() - 1).trim());
                    return n >= 1 ? new Item(step, n) : null;
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return null;
    }

    /** Parses {@code paint-order}; anything else is refused, so the declaration is skipped. */
    public static final class Value extends StyleValue<PaintOrder> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected PaintOrder doCompute(String raw) {
            PaintOrder order = parse(raw);
            if (order == null) throw new IllegalArgumentException("not a paint-order: " + raw);
            return order;
        }
    }
}
