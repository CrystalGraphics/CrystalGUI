package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/zero-duration-multiple-transition.html}. */
final class CssZeroOverrides extends CssPage {

    CssZeroOverrides() {
        super("css/css-transitions/zero-duration-multiple-transition.html",
                "#t { color: red; transition-property: color, color; transition-duration: 1s, 0s }");
        css("transition-duration of 0 prevents earlier transitions with the same property from starting.", () -> {
            UIElement div = addDiv();
            div.setId("t");
            assertStyle(div, "color", "rgb(255, 0, 0)");
            style(div, "color", "green");
            assertEquals(0, div.getAnimations().size());
            assertStyle(div, "color", "rgb(0, 128, 0)");
        });
    }
}
