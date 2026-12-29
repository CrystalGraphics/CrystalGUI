package com.crystalgui.conformance.waapi;

import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.style.animation.Animation;
import static org.junit.Assert.assertTrue;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-cancel-elapsed-time-on-removal.html}. */
final class CssCancelRemoved extends CssPage {

    CssCancelRemoved() {
        super("css/css-transitions/transition-cancel-elapsed-time-on-removal.html",
                ".target { transition: margin-left 10s linear; margin-left: 0px }");
        css("transitioncancel elapsedTime is non-zero when element is removed mid-transition", () -> {
            UIElement div = addDiv();
            div.addClass("target");
            double[] elapsed = {0};
            div.onTransition.connect(event -> {
                if (event.phase() == TransitionPhase.CANCEL) elapsed[0] = event.elapsedTime();
            });
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            ready(div.getAnimations().get(0));
            frame(16);
            frame(16);
            div.removeSelf();
            frame(16);
            assertTrue("elapsedTime " + elapsed[0], elapsed[0] > 0);
        });
    }
}
