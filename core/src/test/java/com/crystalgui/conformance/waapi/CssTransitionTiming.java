package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.AnimationEffect;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/AnimationEffect-getComputedTiming.tentative.html}. */
final class CssTransitionTiming extends CssPage {

    CssTransitionTiming() {
        super("css/css-transitions/AnimationEffect-getComputedTiming.tentative.html",
                ".animated-div { margin-left: 100px }");
        css("delay of a new tranisition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0, effect.computedTiming().timing().delay(), 0);
        });
        css("Positive delay of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(10000, effect.computedTiming().timing().delay(), 0);
        });
        css("Negative delay of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s -5s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(-5000, effect.computedTiming().timing().delay(), 0);
        });
        css("endDelay of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0, effect.computedTiming().timing().endDelay(), 0);
        });
        css("fill of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(EffectTiming.Fill.BACKWARDS, effect.computedTiming().timing().fill());
        });
        css("iterationStart of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0, effect.computedTiming().timing().iterationStart(), 0);
        });
        css("iterations of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(1, effect.computedTiming().timing().iterations(), 0);
        });
        css("duration of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(10000, effect.computedTiming().timing().duration(), 0);
        });
        css("direction of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(EffectTiming.Direction.NORMAL, effect.computedTiming().timing().direction());
        });
        css("easing of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(CgEasings.EASE, effect.computedTiming().timing().easing());
        });
        css("non-default easing of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s steps(4)");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(EffectTiming.of(1).easing("steps(4)").easing(), effect.computedTiming().timing().easing());
        });
        css("endTime of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 100s -5s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(95000, effect.computedTiming().endTime(), 0);
        });
        css("activeDuration of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 100s -5s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(100000, effect.computedTiming().activeDuration(), 0);
        });
        css("localTime of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0, effect.computedTiming().localTime(), 0.001);
        });
        css("localTime is always equal to currentTime", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            Animation anim = div.getAnimations().get(0);
            anim.currentTime(5000);
            assertEquals(anim.currentTime(), effect.computedTiming().localTime(), 0.001);
        });
        css("localTime reflects playbackRate immediately", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 100s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            Animation anim = div.getAnimations().get(0);
            anim.playbackRate(2);
            ready(anim);
            assertEquals(anim.currentTime(), effect.computedTiming().localTime(), 0.001);
            frame(16);
            assertEquals(anim.currentTime(), effect.computedTiming().localTime(), 0.001);
        });
        css("progress of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10.5s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0.0, effect.computedTiming().progress(), 0.001);
        });
        css("progress of a new transition with positive delay in before phase", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10.5s 2s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0.0, effect.computedTiming().progress(), 0.001);
        });
        css("progress of a finished transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10.5s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            div.getAnimations().get(0).finish();
            assertNull(effect.computedTiming().progress());
        });
        css("currentIteration of a new transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0, effect.computedTiming().currentIteration(), 0);
        });
        css("currentIteration of a new transition with positive delay in before phase", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s 2s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            assertEquals(0, effect.computedTiming().currentIteration(), 0);
        });
        css("currentIteration of a finished transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "margin-left 10s");
            styleOf(div, "margin-left");
            style(div, "margin-left", "10px");
            AnimationEffect effect = div.getAnimations().get(0).effect();
            div.getAnimations().get(0).finish();
            assertNull(effect.computedTiming().currentIteration());
        });
    }
}
