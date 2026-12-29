package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-name-case-sensitive.html}. */
final class CssNameCase extends CssPage {

    CssNameCase() {
        super("css/css-animations/animation-name-case-sensitive.html",
                "");
        css("animation-name is case-sensitive", () -> {
            UIElement div = addDiv("animation-name", "fooBar");
            assertEquals("[fooBar]", styleOf(div, "animation-name"));
        });
    }
}
