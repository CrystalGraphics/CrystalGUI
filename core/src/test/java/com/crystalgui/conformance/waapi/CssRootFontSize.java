package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-base-response-002.html}. */
final class CssRootFontSize extends CssPage {

    CssRootFontSize() {
        super("css/css-transitions/transition-base-response-002.html",
                ":root { font-size: 20px } :root.change { transition: font-size steps(2, start) 10s; font-size: 30px } #target1 { width: 1rem }");
        css("Transitioning font-size on root affects rem units", () -> {
            UIElement div = addDiv();
            div.setId("target1");
            styleOf(div, "width");
            document.addClass("change");
            assertEquals("25px", styleOf(div, "width").replace(".0px", "px"));
        });
    }
}
