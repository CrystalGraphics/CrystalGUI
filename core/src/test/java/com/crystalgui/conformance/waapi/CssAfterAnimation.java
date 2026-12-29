package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-after-animation-001.html}. */
final class CssAfterAnimation extends CssPage {

    CssAfterAnimation() {
        super("css/css-transitions/transition-after-animation-001.html",
                "@keyframes anim { from { left: 100px } to { left: 200px } } #div { left: 0px; position: relative; width: 50px; height: 50px; background-color: green } #div.animate { animation: anim 0.1s linear } #div.transition { left: 300px; transition: left 1000s steps(2, start) }");
        css("Starting transition after animation has ended", () -> {
            UIElement div = addDiv();
            div.setId("div");
            assertStyle(div, "left", "0px");
            div.addClass("animate");
            assertStyle(div, "left", "100px");
            frame(16);
            frame(200);
            frame(16);
            assertStyle(div, "left", "0px");
            div.addClass("transition");
            assertStyle(div, "left", "150px");
        });
    }
}
