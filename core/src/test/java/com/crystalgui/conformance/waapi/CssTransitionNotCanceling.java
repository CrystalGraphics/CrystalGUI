package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-not-canceling.tentative.html}. */
final class CssTransitionNotCanceling extends CssPage {

    CssTransitionNotCanceling() {
        super("css/css-transitions/CSSTransition-not-canceling.tentative.html",
                "");
        css("Setting \"display: none\" with \"display\" set to transition using \"display 100s allow-discrete\" does not cancel running transitions", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            frame(16);
            String animated = styleOf(div, "margin-left");
            assertNotEquals("1000.0px", animated);
            style(div, "transition", "margin-left 100s, display 100s allow-discrete");
            style(div, "display", "none");
            assertNotEquals("1000.0px", styleOf(div, "margin-left"));
        });
        css("Setting \"display: none\" with \"display\" set to transition using \"display 100s, all allow-discrete 100s\" does not cancel running transitions", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            frame(16);
            String animated = styleOf(div, "margin-left");
            assertNotEquals("1000.0px", animated);
            style(div, "transition", "margin-left 100s, display 100s, all allow-discrete 100s");
            style(div, "display", "none");
            assertNotEquals("1000.0px", styleOf(div, "margin-left"));
        });
    }

    /** A div whose {@code margin-left} is on its way from 0 to 1000px over 100 seconds. */
    private Animation moving(UIElement div) {
        style(div, "margin-left", "0px");
        styleOf(div, "margin-left");
        style(div, "transition", "margin-left 100s");
        style(div, "margin-left", "1000px");
        return div.getAnimations().get(0);
    }
}
