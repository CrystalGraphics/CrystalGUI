package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/retargetted-transition-with-box-sizing.html}. */
final class CssBoxSizingRetarget extends CssPage {

    CssBoxSizingRetarget() {
        super("css/css-transitions/retargetted-transition-with-box-sizing.html",
                "#target { width: 100px; height: 200px; transition-duration: 1s; transition-delay: -0.5s; transition-timing-function: linear }");
        css("Retargeting transitions on box size relative transitions should work.", () -> {
            UIElement div = addDiv();
            div.setId("target");
            styleOf(div, "transform");
            style(div, "transform", "translate(50%, 50%)");
            assertStyle(div, "transform", "translate(25%, 25%)");
            style(div, "transform", "translate3d(50%, 50%, 100px)");
            assertStyle(div, "transform", "translate3d(37.5%, 37.5%, 50px)");
        });
    }
}
