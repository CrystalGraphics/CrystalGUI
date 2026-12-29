package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-canceling.tentative.html}. */
final class CssTransitionCanceling extends CssPage {

    CssTransitionCanceling() {
        super("css/css-transitions/CSSTransition-canceling.tentative.html",
                "");
        css("Animated style is cleared after canceling a running CSS transition", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            frame(16);
            assertNotEquals("1000.0px", styleOf(div, "margin-left"));
            String animated = styleOf(div, "margin-left");
            transition.cancel();
            assertNotEquals(animated, styleOf(div, "margin-left"));
            assertStyle(div, "margin-left", "1000px");
        });
        css("After canceling a transition, it can still be re-used", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            transition.cancel();
            assertStyle(div, "margin-left", "1000px");
            transition.play();
            assertStyle(div, "margin-left", "0px");
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
        });
        css("After canceling a finished transition, it can still be re-used", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            transition.finish();
            transition.cancel();
            assertStyle(div, "margin-left", "1000px");
            transition.play();
            assertStyle(div, "margin-left", "0px");
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
        });
        css("After canceling a transition, updating transition properties doesn't make it live again", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            transition.cancel();
            assertStyle(div, "margin-left", "1000px");
            style(div, "transition-duration", "200s");
            assertStyle(div, "margin-left", "1000px");
            assertEquals(PlayState.IDLE, transition.playState());
        });
        css("Setting display:none on an element cancels its transitions", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(div, "display", "none");
            frame(16);
            assertEquals(PlayState.IDLE, transition.playState());
            assertStyle(div, "margin-left", "1000px");
        });
        css("Setting display:none cancels transitions on a child element", () -> {
            UIElement parent = addDiv();
            UIElement div = addTo(parent);
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(parent, "display", "none");
            frame(16);
            assertEquals(PlayState.IDLE, transition.playState());
            assertStyle(div, "margin-left", "1000px");
        });
        css("Removing a property from transition-property cancels transitions on that property", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(div, "transition-property", "none");
            frame(16);
            assertEquals(PlayState.IDLE, transition.playState());
            assertStyle(div, "margin-left", "1000px");
        });
        css("Setting zero combined duration", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(div, "transition", "margin-left 10s -10s");
            style(div, "margin-left", "2000px");
            frame(16);
            assertEquals(PlayState.IDLE, transition.playState());
            assertStyle(div, "margin-left", "2000px");
        });
        css("Changing style to another interpolable value cancels the original transition", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(div, "margin-left", "2000px");
            frame(16);
            assertEquals(PlayState.IDLE, transition.playState());
        });
        css("An after-change style value can't be interpolated", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(div, "margin-left", "auto");
            frame(16);
            assertEquals(0, div.getAnimations().size());
            assertEquals(PlayState.IDLE, transition.playState());
        });
        css("Reversing a running transition cancels the original transition", () -> {
            UIElement div = addDiv();
            Animation transition = moving(div);
            ready(transition);
            assertEquals(PlayState.RUNNING, transition.playState());
            style(div, "margin-left", "0px");
            frame(16);
            assertEquals(PlayState.IDLE, transition.playState());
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
