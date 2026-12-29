package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-important.html}. */
final class CssTransitionImportant extends CssPage {

    CssTransitionImportant() {
        super("css/css-transitions/transition-important.html",
                "#target { width: 200px; height: 200px; background-color: green; transition: background-color 100s } .red { background-color: red !important }");
        css("!important should not override transition", () -> {
            UIElement div = addDiv();
            div.setId("target");
            String green = styleOf(div, "background-color");
            div.addClass("red");
            assertEquals(green, styleOf(div, "background-color"));
        });
    }
}
