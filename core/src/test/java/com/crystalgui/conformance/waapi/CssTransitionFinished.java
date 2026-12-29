package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-finished.tentative.html}. */
final class CssTransitionFinished extends CssPage {

    CssTransitionFinished() {
        super("css/css-transitions/CSSTransition-finished.tentative.html",
                ".animated-div { margin-left: 100px; transition: margin-left 100s linear }");
        css("Restarting a finished transition rewinds playback", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            transition.finish();
            finished(transition);
            transition.play();
            assertStyle(div, "margin-left", "100px");
        });
    }
}
