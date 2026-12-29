package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/Document-getAnimations.tentative.html}. */
final class CssTransitionDocumentAnimations extends CssPage {

    CssTransitionDocumentAnimations() {
        super("css/css-transitions/Document-getAnimations.tentative.html",
                ".init::after { content: ''; width: 0px; transition: all 100s } .init::before { content: ''; width: 0px; transition: all 100s } .init.change::after { width: 100px } .init.change::before { width: 100px } .initm::after { content: ''; width: 0px; transition: all 100s } .initm::before { content: ''; width: 0px; transition: all 100s } .initm.change::after { width: 100px } .initm.change::before { width: 100px } .initm::marker { color: red; transition: all 100s } .initm.change::marker { color: green }");
        css("getAnimations for non-animated content", () -> {
            assertEquals(0, document.getAnimations().size());
        });
        css("getAnimations for CSS Transitions", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            style(div, "top", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "all 100s");
            style(div, "left", "100px");
            style(div, "top", "100px");
            assertEquals(2, document.getAnimations().size());
            style(div, "transition-property", "none");
            assertEquals(0, document.getAnimations().size());
        });
        css("getAnimations for CSS Transitions sort by property name", () -> {
            UIElement div = addDiv();
            style(div, "top", "0px");
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "all 100s");
            style(div, "top", "100px");
            style(div, "left", "100px");
            assertEquals(List.of("left", "top"), document.getAnimations().stream().map(Animation::transitionProperty).toList());
        });
        css("getAnimations for CSS Transitions sort by transition generation", () -> {
            UIElement div = addDiv();
            style(div, "top", "0px");
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "all 100s");
            style(div, "top", "100px");
            style(div, "left", "100px");
            assertEquals(List.of("left", "top"), document.getAnimations().stream().map(Animation::transitionProperty).toList());
            style(div, "opacity", "1");
            style(div, "transition", "all 100s");
            style(div, "opacity", "0");
            assertEquals(List.of("left", "top", "opacity"), document.getAnimations().stream().map(Animation::transitionProperty).toList());
        });
        css("CSS Transitions targetting (pseudo-)elements should have correct order after sorting", () -> {
            UIElement parent = addDiv("display", "list-item");
            UIElement child = addTo(parent);
            style(parent, "left", "0px");
            style(parent, "transition", "left 100s");
            parent.addClass("init");
            style(child, "left", "0px");
            style(child, "transition", "left 100s");
            styleOf(parent, "left");
            style(parent, "left", "100px");
            parent.addClass("change");
            style(child, "left", "100px");
            styleOf(parent, "left");
            List<String> targets = new ArrayList<>();
            for (Animation each : document.getAnimations()) {
                KeyframeEffect effect = (KeyframeEffect) each.effect();
                targets.add((effect.target() == parent ? "parent" : effect.target() == child ? "child" : "?") + (effect.pseudoElement() == null ? "" : effect.pseudoElement()));
            }
            assertEquals(List.of("parent", "parent::before", "parent::after", "child"), targets);
        });
        css("CSS Transitions targetting (pseudo-)elements should have correct order after sorting (::marker)", () -> {
            UIElement parent = addDiv("display", "list-item");
            UIElement child = addTo(parent);
            style(parent, "left", "0px");
            style(parent, "transition", "left 100s");
            parent.addClass("initm");
            style(child, "left", "0px");
            style(child, "transition", "left 100s");
            styleOf(parent, "left");
            style(parent, "left", "100px");
            parent.addClass("change");
            style(child, "left", "100px");
            styleOf(parent, "left");
            List<String> targets = new ArrayList<>();
            for (Animation each : document.getAnimations()) {
                KeyframeEffect effect = (KeyframeEffect) each.effect();
                targets.add((effect.target() == parent ? "parent" : effect.target() == child ? "child" : "?") + (effect.pseudoElement() == null ? "" : effect.pseudoElement()));
            }
            assertEquals(List.of("parent", "parent::marker", "parent::before", "parent::after", "child"), targets);
        });
        css("Transitions are not returned after they have finished", () -> {
            UIElement div = addDiv("left", "0px", "transition", "all 50ms");
            styleOf(div, "left");
            style(div, "left", "100px");
            assertEquals(1, div.getAnimations().size());
            frame(16);
            frame(100);
            frame(16);
            assertEquals(0, document.getAnimations().size());
        });
    }
}
