package com.crystalgui.style.property.visual.image;

import com.crystalgui.style.property.visual.color.CurrentColorValue;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StyleProperty;

/**
 * A property holding a {@link CgUiImage}: {@code background}, {@code overlay}, {@code mask}, {@code outline}.
 * Transitions interpolate the values ({@link CgUiImage#interpolate}); writing is the value's own CSS.
 */
public class ImageProperty extends StyleProperty<CgUiImage> {

    public ImageProperty(String name) {
        super(name, CgUiImage.class, CgUiImage.NONE, ImageProperty::read);
        setAllowTransition(true);
        setInterpolator(CgUiImage::interpolate);
    }

    private static StyleValue<CgUiImage> read(String raw) {
        if (!CurrentColorValue.names(raw)) return new ImageValue(raw);
        return new CurrentColorValue<>(raw, css -> new ImageValue(css).compute());
    }

    @Override
    public String write(CgUiImage value) {
        return value.css();
    }
}
