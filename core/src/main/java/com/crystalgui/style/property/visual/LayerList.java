package com.crystalgui.style.property.visual;

import com.crystalgui.style.property.IValueInterpolator;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.FontRelativeValue;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.sheet.StyleRule;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * One value for each image layer of a background or a mask, the first for the layer on top: CSS's comma lists in
 * {@code background-size}, {@code mask-position} and the rest.
 *
 * <pre>{@code
 * .card { background-image: url(mymod:seal.png), url(mymod:paper.png);
 *         background-repeat: no-repeat, repeat; }      // the seal once, the paper tiled
 * }</pre>
 *
 * <pre>{@code
 * element.generalStyle(g -> g.maskRepeat(BackgroundRepeat.NO_REPEAT));        // every layer
 * element.generalStyle(g -> g.maskSize(DrawableFit.CONTAIN, DrawableFit.NONE));
 * }</pre>
 *
 * <p>A shorter list repeats and a longer one is cut, so read it with {@link #at}.</p>
 */
public record LayerList<T>(List<T> values) {

    public LayerList {
        if (values.isEmpty()) throw new IllegalArgumentException("a layer list needs a value");
        values = List.copyOf(values);
    }

    @SafeVarargs
    public static <T> LayerList<T> of(T... layers) {
        return new LayerList<>(List.of(layers));
    }

    /** The value of image layer {@code i}, the list repeated. */
    public T at(int i) {
        return values.get(i % values.size());
    }

    /**
     * What a shorthand writes for {@code property} from what each layer said, a null being a layer that said nothing:
     * the initial where none did, one value where they agree, else the list.
     */
    public static <T> StyleRule.Declaration declared(StyleProperty<LayerList<T>> property, List<String> layers,
                                                     boolean important) {
        if (layers.stream().allMatch(Objects::isNull)) return Shorthand.initial(property, important);
        String unsaid = property.write(property.initialValue);
        StringJoiner out = new StringJoiner(", ");
        if (layers.stream().distinct().count() == 1) out.add(layers.get(0));
        else for (String layer : layers) out.add(layer == null ? unsaid : layer);
        return Shorthand.declaration(property, out.toString(), important);
    }

    /** A property whose value is a comma list of what {@code one} reads, initially {@code initial} alone. */
    @SuppressWarnings("unchecked")
    public static <T> StyleProperty<LayerList<T>> property(String name, T initial, StyleProperty.ValueParser<T> one,
                                                           StyleProperty.ValueWriter<T> writer) {
        Class<LayerList<T>> type = (Class<LayerList<T>>) (Class<?>) LayerList.class;
        // `em` in a position or a size is the element's own font size
        return new StyleProperty<>(name, type, of(initial), raw -> new FontRelativeValue<>(raw, text -> parse(text, one)))
                .setWriter(list -> {
                    StringJoiner out = new StringJoiner(", ");
                    for (T value : list.values()) out.add(writer.write(value));
                    return out.toString();
                });
    }

    /** Each part of {@code raw} between top-level commas, or null where any of them is not a value. */
    @Nullable
    private static <T> LayerList<T> parse(String raw, StyleProperty.ValueParser<T> one) {
        List<T> out = new ArrayList<>(1);
        for (String part : CssParsingUtil.splitTopLevelCommas(raw)) {
            T value = one.parse(part.trim()).compute();
            if (value == null) return null;
            out.add(value);
        }
        return out.isEmpty() ? null : new LayerList<>(out);
    }

    /**
     * An interpolator of lists, layer by layer, the shorter one repeating, as CSS does it.
     *
     * <pre>{@code property.setInterpolator(LayerList.interpolating(DrawableAlign.Axis::interpolate));}</pre>
     *
     * <p>{@code one} returns null for two values with nothing between them, and the whole list then changes halfway.
     */
    public static <T> IValueInterpolator<LayerList<T>> interpolating(IValueInterpolator<T> one) {
        return (from, to, t) -> {
            int a = from.values().size(), b = to.values().size(), gcd = a;
            for (int rest = b; rest != 0; ) {
                int next = gcd % rest;
                gcd = rest;
                rest = next;
            }
            int count = a / gcd * b;
            List<T> mixed = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                T value = one.interpolate(from.at(i), to.at(i), t);
                if (value == null) return t < 0.5f ? from : to;
                mixed.add(value);
            }
            return new LayerList<>(mixed);
        };
    }
}
