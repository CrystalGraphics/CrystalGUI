package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-ready.tentative.html}. */
final class CssTransitionReady extends CssPage {

    CssTransitionReady() {
        super("css/css-transitions/CSSTransition-ready.tentative.html",
                "");
        css("ready promise is rejected when a transition is canceled by updating transition-property", () -> {
            UIElement div = addDiv("transform", "translate(0px)");
            styleOf(div, "transform");
            style(div, "transition", "transform 100s");
            style(div, "transform", "translate(10px)");
            Animation transition = div.getAnimations().get(0);
            assertTrue(transition.pending());
            CompletionStage<Animation> readied = transition.ready();
            style(div, "transition-property", "none");
            frame(16);
            assertAborted(readied);
            assertEquals(PlayState.IDLE, transition.playState());
        });
        css("ready promise is rejected when a transition is canceled by changing the transition property to something not interpolable", () -> {
            UIElement div = addDiv("margin-left", "0px");
            styleOf(div, "margin-left");
            style(div, "transition", "margin-left 100s");
            style(div, "margin-left", "100px");
            Animation transition = div.getAnimations().get(0);
            assertTrue(transition.pending());
            CompletionStage<Animation> readied = transition.ready();
            style(div, "margin-left", "auto");
            frame(16);
            assertAborted(readied);
            assertEquals(PlayState.IDLE, transition.playState());
        });
    }
}
