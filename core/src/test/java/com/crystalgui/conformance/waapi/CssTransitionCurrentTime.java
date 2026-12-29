package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-currentTime.tentative.html}. */
final class CssTransitionCurrentTime extends CssPage {

    CssTransitionCurrentTime() {
        super("css/css-transitions/CSSTransition-currentTime.tentative.html",
                "");
        css("currentTime can be used to seek a CSS transition", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            assertEquals(0, transition.currentTime(), 0);
            ready(transition);
            transition.currentTime(150 * SEC);
            assertEquals(150 * SEC, transition.currentTime(), 0.01);
            assertStyle(div, "margin-left", "150px");
        });
        css("Skipping forwards through transition", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            List<String> said = transitions(div);
            ready(transition);
            assertStyle(div, "margin-left", "100px");
            transition.currentTime(100 * SEC);
            assertStyle(div, "margin-left", "100px");
            transition.currentTime(150 * SEC);
            assertStyle(div, "margin-left", "150px");
            transition.currentTime(200 * SEC);
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.contains("END margin-left 100"));
            assertStyle(div, "margin-left", "200px");
        });
        css("Skipping backwards through transition", () -> {
            UIElement div = addDiv("margin-left", "100px", "transition", "margin-left 100s linear 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "200px");
            Animation transition = div.getAnimations().get(0);
            ready(transition);
            transition.currentTime(150 * SEC);
            assertStyle(div, "margin-left", "150px");
            transition.currentTime(100 * SEC);
            assertStyle(div, "margin-left", "100px");
        });
        leaveOut("Setting currentTime to null on a CSS transition throws", "Java's types can't express it");
        css("Transition reversing behavior respects currentTime and uses the transition's current position.", () -> {
            UIElement div = addDiv("left", "0px");
            styleOf(div, "left");
            style(div, "transition", "left 100s ease-in");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            transition.currentTime(50 * SEC);
            double portion = transition.effect().computedTiming().progress();
            style(div, "left", "0px");
            Animation reversed = div.getAnimations().get(0);
            assertEquals(100 * SEC * portion, reversed.effect().computedTiming().activeDuration(), 1);
        });
    }
}
