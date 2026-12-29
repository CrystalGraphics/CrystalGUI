package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/missing-values-middle-keyframe.html}. */
final class CssMissingMiddle extends CssPage {

    CssMissingMiddle() {
        super("css/css-animations/missing-values-middle-keyframe.html",
                "@keyframes move-left { 0% { margin-left: 0px; opacity: 0 } 25% { opacity: 1 } 50% {} 75% { opacity: 0 } 100% { margin-left: 100px; opacity: 1 } }");
        css("Animation interpolates correctly when some keyframes don't declare all values", () -> {
            UIElement box = addDiv("animation", "move-left 1s -10s linear 0.5 normal forwards paused");
            assertStyle(box, "opacity", "0.5");
            assertStyle(box, "margin-left", "50px");
        });
    }
}
