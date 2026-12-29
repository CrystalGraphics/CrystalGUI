package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-duration-shorthand.html}. */
final class CssDurationShorthand extends CssPage {

    CssDurationShorthand() {
        super("css/css-transitions/transition-duration-shorthand.html",
                ".box { width: 100px; height: 100px; background-color: green; transition: all 100s, height 0s } .box.trigger { width: 200px; height: 200px }");
        css("transition-duration when looking at shorthand properties should be correct", () -> {
            UIElement div = addDiv();
            div.addClass("box");
            assertStyle(div, "width", "100px");
            assertStyle(div, "height", "100px");
            div.addClass("trigger");
            frame(16);
            frame(16);
            assertNotEquals("200.0px", styleOf(div, "width"));
            assertStyle(div, "height", "200px");
        });
    }
}
