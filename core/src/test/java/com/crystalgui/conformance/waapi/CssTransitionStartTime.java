package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-startTime.tentative.html}. */
final class CssTransitionStartTime extends CssPage {

    CssTransitionStartTime() {
        super("css/css-transitions/CSSTransition-startTime.tentative.html",
                "");
        css("The start time of a newly-created transition is unresolved", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            assertNull(transition.startTime());
        });
        css("The start time of transitions is based on when they are generated", () -> {
            UIElement div = addDiv("left", "0px", "top", "0px");
            styleOf(div, "left");
            style(div, "transition", "all 100s");
            style(div, "left", "100px");
            style(div, "top", "100px");
            assertEquals(2, div.getAnimations().size());
            ready(div.getAnimations().get(0));
            assertEquals(div.getAnimations().get(0).startTime(), div.getAnimations().get(1).startTime());
            frame(16);
            style(div, "background-color", "green");
            assertEquals(3, div.getAnimations().size());
            ready(div.getAnimations().get(2));
            assertTrue(div.getAnimations().get(1).startTime() < div.getAnimations().get(2).startTime());
        });
        css("The start time of a transition can be set", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            double now = document.timeline().currentTime();
            transition.startTime(now);
            assertEquals(now, transition.startTime(), 0.01);
        });
        css("The start time can be set to seek a transition", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            ready(transition);
            double now = document.timeline().currentTime();
            transition.startTime(now - 100 * SEC);
            assertStyle(div, "margin-left", "100px");
            transition.startTime(now - 150 * SEC);
            assertStyle(div, "margin-left", "150px");
        });
        css("Seeking a transition using start time dispatches transition events", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            List<String> said = transitions(div);
            ready(transition);
            double now = document.timeline().currentTime();
            transition.startTime(now - 100 * SEC);
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.contains("START margin-left 0"));
            transition.startTime(now - 200 * SEC);
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.contains("END margin-left 100"));
        });
    }
}
