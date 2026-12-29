package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/CSSTransition-effect.tentative.html}. */
final class CssTransitionEffect extends CssPage {

    CssTransitionEffect() {
        super("css/css-transitions/CSSTransition-effect.tentative.html",
                "");
        css("After setting a transition's effect to null, it still reports the original transition property", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            transition.effect(null);
            assertEquals("left", transition.transitionProperty());
        });
        css("After setting a transition's effect to null, it becomes finished", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            ready(transition);
            transition.effect(null);
            assertEquals(PlayState.FINISHED, transition.playState());
        });
        css("After setting a transition's effect to null, style is updated", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            ready(transition);
            transition.effect(null);
            assertStyle(div, "left", "100px");
        });
        css("After setting a transition's effect to null, a new transition can be started", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            assertEquals(1, div.getAnimations().size());
            ready(transition);
            transition.effect(null);
            style(div, "left", "150px");
            assertEquals(1, div.getAnimations().size());
            ready(div.getAnimations().get(0));
            assertNotEquals("150.0px", styleOf(div, "left"));
        });
        css("After setting a transition's effect to null, it should be possible to interrupt that transition", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            ready(transition);
            frame(16);
            frame(16);
            assertNotEquals(0, transition.currentTime(), 0);
            transition.effect(null);
            style(div, "left", "0px");
            frame(16);
        });
        css("After setting a new keyframe effect with a shorter duration, the transition becomes finished", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            ready(transition);
            transition.currentTime(50 * SEC);
            transition.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")), EffectTiming.of(20 * SEC)));
            assertEquals(PlayState.FINISHED, transition.playState());
        });
        css("After setting a new keyframe effect targeting different properties, the transition continues to report the original transition property", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            transition.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("margin-left", "0px"), Keyframe.of().set("margin-left", "100px")), EffectTiming.of(100 * SEC)));
            assertEquals("left", transition.transitionProperty());
        });
        css("After setting a new keyframe effect on a play-pending transition, the transition remains pending", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            assertTrue(transition.pending());
            transition.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("margin-left", "0px"), Keyframe.of().set("margin-left", "100px")), EffectTiming.of(100 * SEC)));
            assertTrue(transition.pending());
            ready(transition);
            assertFalse(transition.pending());
        });
        css("A transition with no effect still returns the original transitionProperty", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            transition.effect(null);
            assertEquals("left", transition.transitionProperty());
        });
        css("A transition with a replaced effect still exhibits the regular transition reversing behavior", () -> {
            UIElement div = addDiv("left", "0px");
            style(div, "transition", "left 100s");
            styleOf(div, "left");
            style(div, "left", "100px");
            Animation transition = div.getAnimations().get(0);
            transition.currentTime(50 * SEC);
            double portion = transition.effect().computedTiming().progress();
            transition.effect(new KeyframeEffect(div, List.of(Keyframe.of().set("top", "200px"), Keyframe.of().set("top", "300px"),
                    Keyframe.of().set("top", "100px")), transition.effect().timing()));
            style(div, "left", "0px");
            assertEquals(100 * SEC * portion, div.getAnimations().get(0).effect().computedTiming().activeDuration(), 1);
        });
    }
}
