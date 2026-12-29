package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-transitionProperty.tentative.html}. */
final class CssTransitionPropertyName extends CssPage {

    CssTransitionPropertyName() {
        super("css/css-transitions/CSSTransition-transitionProperty.tentative.html",
                "");
        css("CSSTransition.transitionProperty", () -> {
            UIElement div = addDiv("left", "0px");
            styleOf(div, "left");
            style(div, "transition", "all 100s");
            style(div, "left", "100px");
            assertEquals("left", div.getAnimations().get(0).transitionProperty());
        });
    }
}
