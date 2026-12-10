package com.crystalgui.ui.dom;

import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * What a {@code ::before} or {@code ::after} box is to this package: an element that shows a string. The widget layer
 * registers the factory, so the node tree names no widget.
 *
 * <pre>
 * GeneratedBox.register(GeneratedText::new);
 * </pre>
 */
public interface GeneratedBox {

    /** Shows {@code content}, which may be empty: a decorative box. */
    void generate(String content);

    static void register(Supplier<? extends UIElement> factory) {
        Factory.made = factory;
    }

    /** A new one, or null where no widget layer is loaded. */
    @Nullable
    static UIElement create() {
        return Factory.made == null ? null : Factory.made.get();
    }

    final class Factory {
        private static volatile Supplier<? extends UIElement> made;

        private Factory() {
        }
    }
}
