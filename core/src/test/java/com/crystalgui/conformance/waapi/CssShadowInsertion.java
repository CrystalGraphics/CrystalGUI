package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/shadow-root-insertion.html}. */
final class CssShadowInsertion extends CssPage {

    CssShadowInsertion() {
        super("css/css-transitions/shadow-root-insertion.html",
                "");
        css("addition of a shadow root should not cancel in-flight transitions", () -> {
            UIElement div = addDiv("transition", "height 100s -50s linear", "height", "0px");
            styleOf(div, "height");
            style(div, "height", "100px");
            assertStyle(div, "height", "50px");
            div.attachShadow();
            assertStyle(div, "height", "50px");
        });
    }
}
