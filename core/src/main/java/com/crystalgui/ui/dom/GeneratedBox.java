package com.crystalgui.ui.dom;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * What a {@code ::before} or {@code ::after} box is to this package: an element that shows a string, or a picture. The
 * widget layer registers the factories, so the node tree names no widget.
 *
 * <pre>
 * GeneratedBox.register(UIText::new, UIImage::new);
 * </pre>
 */
public interface GeneratedBox {

    /** Shows {@code content}: a string, which may be empty for a decorative box, or a picture's address. */
    void generate(String content);

    static void register(Supplier<? extends UIElement> text, Supplier<? extends UIElement> picture) {
        Factory.text = text;
        Factory.picture = picture;
    }

    /** A new one, or null where no widget layer is loaded. */
    @Nullable
    static UIElement create(boolean picture) {
        Supplier<? extends UIElement> factory = picture ? Factory.picture : Factory.text;
        return factory == null ? null : factory.get();
    }

    final class Factory {
        private static volatile Supplier<? extends UIElement> text, picture;

        private Factory() {
        }
    }
}
