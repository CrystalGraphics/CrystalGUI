package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-of-transitions-001.html}. */
final class CssStartingOf extends CssPage {

    CssStartingOf() {
        super("css/css-transitions/starting-of-transitions-001.html",
                "");
        css("changes to transition-property should cancel in-flight transitions", () -> {
            UIElement div = addDiv("transition", "height 100s -50s linear", "height", "0px");
            styleOf(div, "height");
            style(div, "height", "100px");
            assertStyle(div, "height", "50px");
            style(div, "transition-property", "width");
            styleOf(div, "transition-property");
            assertStyle(div, "height", "100px");
        });
    }
}
