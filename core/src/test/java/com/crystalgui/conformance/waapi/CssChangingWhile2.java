package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/changing-while-transition-002.html}. */
final class CssChangingWhile2 extends CssPage {

    CssChangingWhile2() {
        super("css/css-transitions/changing-while-transition-002.html",
                "");
        css("Changes to transition-timing-function should not affect in-flight transitions", () -> {
            UIElement div = addDiv("transition", "height 100s -50s linear", "height", "0px");
            styleOf(div, "height");
            style(div, "height", "100px");
            assertStyle(div, "height", "50px");
            style(div, "transition-timing-function", "steps(1, end)");
            assertStyle(div, "height", "50px");
            frame(16);
            assertTrue(styleOf(div, "height"), Double.parseDouble(styleOf(div, "height").replaceAll("[^0-9.]", "")) >= 50);
        });
    }
}
