package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/change-duration-during-transition.html}. */
final class CssChangeDuration extends CssPage {

    CssChangeDuration() {
        super("css/css-transitions/animations/change-duration-during-transition.html",
                "#box { position: absolute; height: 100px; width: 100px; left: 0px; background-color: blue; transition-duration: 1s; transition-delay: -0.75s; transition-timing-function: linear; transition-property: left }");
        css("Transition duration change should not affect transition in progress", () -> {
            UIElement box = addDiv();
            box.setId("box");
            frame(16);
            frame(16);
            style(box, "left", "400px");
            assertStyle(box, "left", "300px");
            style(box, "transition-duration", "7.5s");
            assertStyle(box, "left", "300px");
            Animation anim = document.getAnimations().get(0);
            anim.finish();
            assertStyle(box, "left", "400px");
            style(box, "left", "1400px");
            assertStyle(box, "left", "500px");
        });
    }
}
