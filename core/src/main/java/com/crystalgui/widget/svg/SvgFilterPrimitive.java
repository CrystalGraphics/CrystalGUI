package com.crystalgui.widget.svg;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.ui.dom.Name;

/**
 * Any element inside a {@code <filter>}: {@code feGaussianBlur}, {@code feColorMatrix}, {@code feDropShadow},
 * {@code feFuncR}... with its attributes as written ({@code stdDeviation}, {@code type}, {@code values}). Colours
 * ({@code flood-color}, {@code flood-opacity}) are style, so a sheet can set them.
 *
 * <pre>{@code
 * SvgFilterPrimitive blur = new SvgFilterPrimitive("feGaussianBlur").attribute("stdDeviation", "3");
 * filter.append(blur);
 * }</pre>
 *
 * <p>The tag is the name lowercased ({@code fegaussianblur}); {@link #primitive()} keeps the SVG spelling.</p>
 */
public final class SvgFilterPrimitive extends SvgNode {

    private final String primitive;
    private final Map<String, String> attributes = new HashMap<>();

    public SvgFilterPrimitive(String primitive) {
        super(Name.of(primitive.toLowerCase(Locale.ROOT)));
        this.primitive = primitive;
    }

    /** The element's SVG name: {@code feGaussianBlur}. */
    public String primitive() {
        return primitive;
    }

    public SvgFilterPrimitive attribute(String name, String value) {
        attributes.put(name, value);
        repaint();
        return this;
    }

    @Nullable
    String attribute(String name) {
        return attributes.get(name);
    }

    float number(String name, float fallback) {
        float[] n = SvgReader.numbersOf(attributes.getOrDefault(name, ""));
        return n.length > 0 ? n[0] : fallback;
    }

    float[] numbers(String name) {
        return SvgReader.numbersOf(attributes.getOrDefault(name, ""));
    }
}
