package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-getCurrentTime.tentative.html}. */
final class CssAnimationCurrentTime extends CssPage {

    CssAnimationCurrentTime() {
        super("css/css-animations/CSSAnimation-getCurrentTime.tentative.html",
                ".animated-div { margin-left: 10px; animation-timing-function: linear !important; } @keyframes anim { from { margin-left: 100px; } to { margin-left: 200px; } }");
        css("currentTime can be used to seek a CSS animation", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            assertTime(0, animation.currentTime());
            ready(animation);
            animation.currentTime(50 * SEC);
            assertTime(50 * SEC, animation.currentTime());
            assertStyle(div, "margin-left", "150px");
        });
        leaveOut("Setting currentTime to null on a CSS animation throws");
    }
}
