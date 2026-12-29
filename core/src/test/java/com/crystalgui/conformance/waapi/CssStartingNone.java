package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-rule-none.html}. */
final class CssStartingNone extends CssPage {

    CssStartingNone() {
        super("css/css-transitions/starting-style-rule-none.html",
                "#target { transition-property: background-color; transition-duration: 100s; transition-timing-function: steps(2, start); background-color: green } @starting-style { #target { display: none; background-color: red } }");
        css("@starting-style with display:none", () -> {
            UIElement target = addDiv();
            target.setId("target");
            frame(16);
            frame(16);
            assertStyle(target, "background-color", "rgb(0, 128, 0)");
        });
    }
}
