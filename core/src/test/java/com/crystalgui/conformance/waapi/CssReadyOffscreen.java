package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/transition-ready-time-offscreen.html}. */
final class CssReadyOffscreen extends CssPage {

    CssReadyOffscreen() {
        super("css/css-animations/transition-ready-time-offscreen.html",
                ".transition { width: 100px; height: 100px; background-color: blue; transition: translate 10000ms linear; will-change: translate; translate: 0 } .transition.offscreen { background-color: purple; translate: -1000px }");
        css("Transitions start at the same time regardless of on-screen status", () -> {
            UIElement a = addDiv();
            a.addClass("transition");
            UIElement b = addDiv();
            b.addClass("transition");
            b.addClass("offscreen");
            frame(16);
            frame(16);
            style(a, "translate", "100px");
            style(b, "translate", "100px");
            Animation first = a.getAnimations().get(0), second = b.getAnimations().get(0);
            ready(first);
            ready(second);
            assertEquals(first.startTime(), second.startTime());
        });
    }
}
