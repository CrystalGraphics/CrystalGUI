package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/Element-getAnimations.tentative.html}. */
final class CssTransitionElementAnimations extends CssPage {

    CssTransitionElementAnimations() {
        super("css/css-transitions/Element-getAnimations.tentative.html",
                "");
        css("getAnimations returns one Animation per transitioning property", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            style(div, "top", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "all 100s");
            style(div, "left", "100px");
            style(div, "top", "100px");
            assertEquals(2, div.getAnimations().size());
        });
        css("getAnimations returns CSSTransition objects for CSS Transitions", () -> {
            UIElement div = addDiv("left", "0px", "transition", "all 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            assertTrue(div.getAnimations().get(0).transitionProperty() != null);
        });
        css("getAnimations does not return finished CSS Transitions", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "left");
            style(div, "transition", "all 0.01s");
            style(div, "left", "100px");
            finished(div.getAnimations().get(0));
            frame(100);
            frame(16);
            assertEquals(0, div.getAnimations().size());
        });
        css("getAnimations does not return a transition for a non-animatable property", () -> {
            UIElement div = addDiv();
            style(div, "animation-duration", "10s");
            styleOf(div, "animation-duration");
            style(div, "transition", "all 100s");
            style(div, "animation-duration", "100s");
            assertEquals(0, div.getAnimations().size());
        });
        css("getAnimations does not return a transition for an unsupposed property", () -> {
            UIElement div = addDiv();
            style(div, "-vendor-unsupported", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "all 100s");
            style(div, "-vendor-unsupported", "100px");
            assertEquals(0, div.getAnimations().size());
        });
        css("getAnimations sorts simultaneous transitions by name", () -> {
            UIElement div = addDiv("transform", "translate(0px)", "opacity", "0", "border-width", "0px", "border-style", "solid");
            styleOf(div, "transform");
            style(div, "transition", "all 100s");
            style(div, "transform", "translate(100px)");
            style(div, "opacity", "1");
            style(div, "border-width", "1px");
            assertEquals(List.of("border-bottom-width", "border-left-width", "border-right-width", "border-top-width", "opacity", "transform"), div.getAnimations().stream().map(Animation::transitionProperty).toList());
        });
        css("getAnimations sorts transitions by when they were generated", () -> {
            UIElement div = addDiv("transform", "translate(0px)", "opacity", "0");
            styleOf(div, "transform");
            style(div, "transition", "all 100s");
            style(div, "transform", "translate(100px)");
            assertEquals(1, div.getAnimations().size());
            style(div, "opacity", "1");
            assertEquals(2, div.getAnimations().size());
            assertEquals(List.of("transform", "opacity"), div.getAnimations().stream().map(Animation::transitionProperty).toList());
        });
    }
}
