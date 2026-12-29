package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/sample-on-last-keyframe.html}. */
final class CssSampleLast extends CssPage {

    CssSampleLast() {
        super("css/css-animations/sample-on-last-keyframe.html",
                "#test { animation: test 1s reverse paused } @keyframes test { from { opacity: 0 } to { opacity: 0.5 } }");
        css("Opacity at start of reverse running animation", () -> {
            UIElement div = addDiv();
            div.setId("test");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            assertStyle(div, "opacity", "0.5");
        });
    }
}
