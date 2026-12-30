package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-base-response-002.html}. */
final class CssAnimatedRootSize extends CssPage {

    CssAnimatedRootSize() {
        super("css/css-animations/animation-base-response-002.html",
                "@keyframes font_size_animation { from { font-size: 10px } to { font-size: 20px } } :root { font-size: 1px; animation: font_size_animation steps(2, end) 1000s -500s } #target1 { width: 1rem }");
        css("Animated font-size on root affects rem units", () -> {
            UIElement div = addDiv();
            div.setId("target1");
            assertEquals("15px", styleOf(div, "width").replace(".0px", "px"));
        });
    }
}
