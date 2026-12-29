package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/AnimationEffect-getComputedTiming.tentative.html}. */
final class CssEffectComputedTiming extends CssPage {

    CssEffectComputedTiming() {
        super("css/css-animations/AnimationEffect-getComputedTiming.tentative.html",
                "@keyframes moveAnimation { from { margin-left: 100px } to { margin-left: 200px } }");
        css("delay of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().timing().delay(), 0);
        });
        css("Negative delay of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s -10s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(-10 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().timing().delay(), 0);
        });
        css("Positive delay of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 10s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(10 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().timing().delay(), 0);
        });
        css("endDelay of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().timing().endDelay(), 0);
        });
        css("fill of a new animation", () -> {
            assertEquals(EffectTiming.Fill.NONE, fill(""));
            assertEquals(EffectTiming.Fill.FORWARDS, fill("forwards"));
            assertEquals(EffectTiming.Fill.BACKWARDS, fill("backwards"));
            assertEquals(EffectTiming.Fill.BOTH, fill("both"));
        });
        css("iterationStart of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().timing().iterationStart(), 0);
        });
        css("iterations of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(1, ((KeyframeEffect) anim.effect()).computedTiming().timing().iterations(), 0);
        });
        css("iterations of a finitely repeating animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 2016.5");
            Animation anim = div.getAnimations().get(0);
            assertEquals(2016.5, ((KeyframeEffect) anim.effect()).computedTiming().timing().iterations(), 0);
        });
        css("iterations of an infinitely repeating animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s infinite");
            Animation anim = div.getAnimations().get(0);
            assertEquals(Double.POSITIVE_INFINITY, ((KeyframeEffect) anim.effect()).computedTiming().timing().iterations(), 0);
        });
        css("duration of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s -10s infinite");
            Animation anim = div.getAnimations().get(0);
            assertEquals(100 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().timing().duration(), 0);
        });
        css("direction of a new animation", () -> {
            assertEquals(EffectTiming.Direction.NORMAL, direction(""));
            assertEquals(EffectTiming.Direction.REVERSE, direction("reverse"));
            assertEquals(EffectTiming.Direction.ALTERNATE, direction("alternate"));
            assertEquals(EffectTiming.Direction.ALTERNATE_REVERSE, direction("alternate-reverse"));
        });
        css("easing of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(CgEasings.LINEAR, ((KeyframeEffect) anim.effect()).computedTiming().timing().easing());
        });
        css("endTime of an new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(100 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().endTime(), 0);
        });
        css("endTime of an animation with a negative delay", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s -5s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(95 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().endTime(), 0);
        });
        css("endTime of an infinitely repeating animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 10s -100s infinite");
            Animation anim = div.getAnimations().get(0);
            assertEquals(Double.POSITIVE_INFINITY, ((KeyframeEffect) anim.effect()).computedTiming().endTime(), 0);
        });
        css("endTime of an infinitely repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 100s infinite");
            Animation anim = div.getAnimations().get(0);
            assertEquals(100 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().endTime(), 0);
        });
        css("endTime of an animation that finishes before its startTime", () -> {
            UIElement div = addDiv("animation", "moveAnimation 10s -100s forwards");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().endTime(), 0);
        });
        css("activeDuration of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 5");
            Animation anim = div.getAnimations().get(0);
            assertEquals(500 * SEC, ((KeyframeEffect) anim.effect()).computedTiming().activeDuration(), 0);
        });
        css("activeDuration of an infinitely repeating animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s infinite");
            Animation anim = div.getAnimations().get(0);
            assertEquals(Double.POSITIVE_INFINITY, ((KeyframeEffect) anim.effect()).computedTiming().activeDuration(), 0);
        });
        css("activeDuration of an infinitely repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 1s infinite");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().activeDuration(), 0);
        });
        css("activeDuration of an animation with zero iterations", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 1s 0");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().activeDuration(), 0);
        });
        css("localTime of a new animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertTime(0, ((KeyframeEffect) anim.effect()).computedTiming().localTime());
        });
        css("localTime of an animation is always equal to currentTime", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            anim.currentTime(5 * SEC);
            assertTime(anim.currentTime(), ((KeyframeEffect) anim.effect()).computedTiming().localTime());
        });
        css("localTime reflects playbackRate immediately", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            anim.playbackRate(2);
            ready(anim);
            assertTime(anim.currentTime(), ((KeyframeEffect) anim.effect()).computedTiming().localTime());
            frame(16);
            assertTime(anim.currentTime(), ((KeyframeEffect) anim.effect()).computedTiming().localTime());
        });
        css("localTime of an AnimationEffect without an Animation", () -> {
            KeyframeEffect effect = new KeyframeEffect(addDiv(), List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.auto());
            assertNull(effect.computedTiming().localTime());
        });
        css("progress of an animation with different fill modes", () -> {
            progress("", null, null);
            progress("none", null, null);
            progress("forwards", null, 1.0);
            progress("backwards", 0.0, null);
            progress("both", 0.0, 1.0);
        });
        css("progress of an integral repeating animation with normal direction", () -> {
            UIElement div = addDiv("animation", "moveAnimation 10s 10 both");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 2.5 * SEC);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 5 * SEC);
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 5 * SEC);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(1.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of an infinitely repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s infinite both");
            Animation anim = div.getAnimations().get(0);
            assertEquals(1.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + -1 * SEC);
            assertEquals(0.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of a finitely repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s both");
            Animation anim = div.getAnimations().get(0);
            assertEquals(1.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + -1 * SEC);
            assertEquals(0.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of a non-integral repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 5s 10.25 both");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("Progress of a non-integral repeating zero-duration animation with reversing direction", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 5s 10.25 both reverse");
            Animation anim = div.getAnimations().get(0);
            assertEquals(1.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of a non-integral repeating animation with alternate direction", () -> {
            UIElement div = addDiv("animation", "moveAnimation 10s 10.25 both alternate");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 2.5 * SEC);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 5 * SEC);
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 5 * SEC);
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of a non-integral repeating animation with alternate-reversing direction", () -> {
            UIElement div = addDiv("animation", "moveAnimation 10s 10.25 both alternate-reverse");
            Animation anim = div.getAnimations().get(0);
            assertEquals(1.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 2.5 * SEC);
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 5 * SEC);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 5 * SEC);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of a non-integral repeating zero-duration animation with alternate direction", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 10.25 both alternate");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 2.5 * SEC);
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + -5 * SEC);
            assertEquals(0.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(0.25, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("progress of a non-integral repeating zero-duration animation with alternate-reverse direction", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 10.25 both alternate-reverse");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + 2.5 * SEC);
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.currentTime(anim.currentTime() + -5 * SEC);
            assertEquals(1.0, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
            anim.finish();
            assertEquals(0.75, ((KeyframeEffect) anim.effect()).computedTiming().progress(), 0);
        });
        css("currentIteration of a new animation with no backwards fill is unresolved in before phase", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 2s");
            Animation anim = div.getAnimations().get(0);
            assertNull(((KeyframeEffect) anim.effect()).computedTiming().currentIteration());
        });
        css("currentIteration of a new animation is zero", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
        });
        css("currentIteration of an infinitely repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s infinite both");
            Animation anim = div.getAnimations().get(0);
            assertEquals(Double.POSITIVE_INFINITY, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
            anim.currentTime(anim.currentTime() + -2 * SEC);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
        });
        css("currentIteration of a finitely repeating zero-duration animation", () -> {
            UIElement div = addDiv("animation", "moveAnimation 0s 10.5 both");
            Animation anim = div.getAnimations().get(0);
            assertEquals(10, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
            anim.currentTime(anim.currentTime() + -2 * SEC);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
        });
        css("currentIteration of an animation with a non-integral iteration count", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 5.5 forwards");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
            anim.currentTime(250 * SEC);
            assertEquals(2, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
            anim.finish();
            assertEquals(5, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
        });
        css("currentIteration of an animation with an integral iteration count", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s 2 forwards");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
            anim.finish();
            assertEquals(1, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
        });
        css("currentIteration of an animation with a default iteration count", () -> {
            UIElement div = addDiv("animation", "moveAnimation 100s forwards");
            Animation anim = div.getAnimations().get(0);
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
            anim.finish();
            assertEquals(0, ((KeyframeEffect) anim.effect()).computedTiming().currentIteration(), 0);
        });
        css("currentIteration of an AnimationEffect without an Animation", () -> {
            KeyframeEffect effect = new KeyframeEffect(addDiv(), List.of(Keyframe.of().set("left", "0px"), Keyframe.of().set("left", "100px")),
                    EffectTiming.auto());
            assertNull(effect.computedTiming().currentIteration());
        });
    }

    private KeyframeEffect effectOf(String style) {
        return (KeyframeEffect) addDiv("animation", "moveAnimation " + style).getAnimations().get(0).effect();
    }

    private EffectTiming.Fill fill(String fill) {
        return effectOf("100s " + fill).computedTiming().timing().fill();
    }

    private EffectTiming.Direction direction(String direction) {
        return effectOf("100s " + direction).computedTiming().timing().direction();
    }

    private void progress(String fill, Double before, Double after) {
        Animation anim = addDiv("animation", "moveAnimation 100s 10s " + fill).getAnimations().get(0);
        KeyframeEffect effect = (KeyframeEffect) anim.effect();
        assertEquals(before, effect.computedTiming().progress());
        anim.finish();
        assertEquals(after, effect.computedTiming().progress());
    }
}
