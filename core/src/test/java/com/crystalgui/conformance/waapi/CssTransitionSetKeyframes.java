package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/KeyframeEffect-setKeyframes.tentative.html}. */
final class CssTransitionSetKeyframes extends CssPage {

    CssTransitionSetKeyframes() {
        super("css/css-transitions/KeyframeEffect-setKeyframes.tentative.html",
                "");
        css("Keyframes set using setKeyframes() are reflected in computed style for a running transition", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) transition.effect();
            effect.keyframes(Keyframe.indexed().values("left", "200px", "300px", "100px").build());
            assertStyle(div, "left", "200px");
        });
        css("A transition with replaced keyframes still returns the original transitionProperty", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) transition.effect();
            effect.keyframes(Keyframe.indexed().values("top", "0px", "100px", "300px").build());
            assertEquals("left", transition.transitionProperty());
        });
        css("A transition with no keyframes still returns the original transitionProperty", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) transition.effect();
            effect.keyframes(List.of());
            assertEquals("left", transition.transitionProperty());
        });
        css("A transition with replaced keyframes animating the same property still exhibits normal reversing behavior.", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s linear");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) transition.effect();
            transition.currentTime(50000);
            effect.keyframes(Keyframe.indexed().values("left", "200px", "300px", "100px").build());
            style(div, "left", "0px");
            KeyframeEffect reversed = (KeyframeEffect) div.getAnimations().get(0).effect();
            assertEquals(50000, reversed.computedTiming().activeDuration(), 1);
            assertEquals("300px", reversed.keyframes().get(0).text().get("left"));
        });
        css("A transition with replaced keyframes animating a different property still exhibits normal reversing behavior  (reversing from the base value).", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s linear");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) transition.effect();
            transition.currentTime(50000);
            effect.keyframes(Keyframe.indexed().values("top", "200px", "300px", "100px").build());
            style(div, "left", "0px");
            KeyframeEffect reversed = (KeyframeEffect) div.getAnimations().get(0).effect();
            assertEquals(50000, reversed.computedTiming().activeDuration(), 1);
            assertEquals("100px", reversed.keyframes().get(0).text().get("left"));
        });
        css("A transition with replaced keyframes animating nothing still exhibits normal reversing behavior (reversing from the base value).", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s linear");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) transition.effect();
            transition.currentTime(50000);
            effect.keyframes(List.of());
            style(div, "left", "0px");
            KeyframeEffect reversed = (KeyframeEffect) div.getAnimations().get(0).effect();
            assertEquals(50000, reversed.computedTiming().activeDuration(), 1);
            assertEquals("100px", reversed.keyframes().get(0).text().get("left"));
        });
        css("A transition with replaced keyframes animating nothing on a property being controlled by another modified transition exhibits normal reversing behavior and reverses from the other transition's current value.", () -> {
            UIElement div = addDiv();
            style(div, "left", "100px");
            style(div, "top", "100px");
            style(div, "transition", "left 100s linear, top 100s linear");
            styleOf(div, "left");
            style(div, "left", "200px");
            style(div, "top", "200px");
            List<Animation> all = div.getAnimations();
            assertEquals("left", all.get(0).transitionProperty());
            ((KeyframeEffect) all.get(0).effect()).keyframes(List.of());
            ((KeyframeEffect) all.get(1).effect()).keyframes(List.of(Keyframe.of().set("left", "100px").set("top", "100px"), Keyframe.of().set("left", "400px").set("top", "200px")));
            styleOf(div, "left");
            all.get(0).currentTime(50000);
            // The browser applies the write at the next flush, which is after this seek
            all.get(1).currentTime(60000);
            style(div, "left", "100px");
            Animation reversed = div.getAnimations().get(1);
            assertEquals("left", reversed.transitionProperty());
            assertEquals(50000, reversed.effect().computedTiming().activeDuration(), 1);
            assertEquals("280px", ((KeyframeEffect) reversed.effect()).keyframes().get(0).text().get("left"));
        });
        css("A transition with replaced kefyrames and composite 'add' exhibits normal reversing behavior, and the effect is not double counted when calculating the before change style", () -> {
            UIElement div = addDiv();
            style(div, "left", "100px");
            style(div, "transition", "left 100s linear");
            styleOf(div, "left");
            style(div, "left", "200px");
            Animation transition = div.getAnimations().get(0);
            ((KeyframeEffect) transition.effect()).keyframes(List.of(Keyframe.at(0).set("left", "-50px").composite(Composite.ADD).easing("linear")));
            transition.currentTime(50000);
            assertStyle(div, "left", "175px");
            style(div, "left", "100px");
            assertEquals("175px", ((KeyframeEffect) div.getAnimations().get(0).effect()).keyframes().get(0).text().get("left"));
        });
    }
}
