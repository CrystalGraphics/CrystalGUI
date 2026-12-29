package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/event-dispatch.tentative.html}. */
final class CssEventDispatch extends CssPage {

    CssEventDispatch() {
        super("css/css-animations/event-dispatch.tentative.html",
                "@keyframes anim { from { margin-left: 0px } to { margin-left: 100px } } @keyframes anim2 { from { margin-top: 100px } to { margin-top: 200px } } @keyframes anim3 { from { padding-left: 100px } to { padding-left: 200px } }");
        css("Idle -> Active", () -> {
            UIElement div = addDiv("animation", "anim 100s 1ms");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
        });
        css("Idle -> After", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            events(div, "START 0", "END 100");
        });
        css("Before -> Active", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s paused");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            events(div);
            animation.currentTime(100 * SEC);
            events(div, "START 0");
        });
        css("Before -> After", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s paused");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.finish();
            events(div, "START 0", "END 100");
        });
        css("Active -> Idle, display: none", () -> {
            UIElement div = addDiv("animation", "anim 100s paused");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            style(div, "display", "none");
            events(div, "CANCEL 0");
        });
        css("After -> Idle, display: none", () -> {
            UIElement div = addDiv("animation", "anim 100s paused");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            events(div, "START 0", "END 100");
            style(div, "display", "none");
            events(div);
        });
        css("Active -> Idle, setting Animation.timeline = null", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.currentTime(100);
            animation.timeline(AnimationTimeline.NONE);
            events(div, "CANCEL 0.1");
        });
        css("Active -> Idle, calling Animation.cancel()", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.currentTime(50);
            animation.cancel();
            events(div, "CANCEL 0.05");
        });
        css("Active -> Before", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s paused");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(100 * SEC);
            events(div, "START 0");
            animation.currentTime(0);
            events(div, "END 0");
        });
        css("Active -> After", () -> {
            UIElement div = addDiv("animation", "anim 100s paused");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.finish();
            events(div, "END 100");
        });
        css("After -> Before", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s paused");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            events(div, "START 0", "END 100");
            animation.currentTime(0);
            events(div, "START 100", "END 0");
        });
        css("After -> Active", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s paused");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            events(div, "START 0", "END 100");
            animation.currentTime(100 * SEC);
            events(div, "START 100");
        });
        css("Active -> Active (forwards)", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s 3 paused");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.currentTime(100 * SEC);
            events(div, "START 0");
            animation.currentTime(300 * SEC);
            events(div, "ITERATION 200");
            animation.currentTime(400 * SEC);
            events(div, "END 300");
        });
        css("Active -> Active (backwards)", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s 3");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            events(div, "START 0", "END 300");
            animation.pause();
            animation.currentTime(300 * SEC);
            events(div, "START 300");
            animation.currentTime(200 * SEC);
            events(div, "ITERATION 200");
            animation.currentTime(0);
            events(div, "END 0");
        });
        css("Active -> Idle -> Active: animationstart is fired by restarting animation", () -> {
            UIElement div = addDiv("animation", "anim 100s paused");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            style(div, "display", "none");
            frame(0);
            events(div, "CANCEL 0");
            style(div, "display", "");
            events(div, "START 0");
        });
        css("Negative playbackRate sanity test(Before -> Active -> Before)", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s 2 paused");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            events(div, "START 0", "END 200");
            animation.playbackRate(-1);
            events(div, "START 200");
            animation.currentTime(200 * SEC - 1);
            events(div, "ITERATION 100");
            animation.currentTime(100 * SEC - 1);
            events(div, "END 0");
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("Redundant change, before -> active, then back", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(150 * SEC);
            animation.currentTime(50 * SEC);
            events(div);
        });
        css("Redundant change, before -> after, then back", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(250 * SEC);
            animation.currentTime(50 * SEC);
            events(div);
        });
        css("Redundant change, active -> before, then back", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(150 * SEC);
            events(div, "START 0");
            animation.currentTime(50 * SEC);
            animation.currentTime(150 * SEC);
            events(div);
        });
        css("Redundant change, active -> after, then back", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(150 * SEC);
            events(div, "START 0");
            animation.currentTime(250 * SEC);
            animation.currentTime(150 * SEC);
            events(div);
        });
        css("Redundant change, after -> before, then back", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(250 * SEC);
            events(div, "START 0", "END 100");
            animation.currentTime(50 * SEC);
            animation.currentTime(250 * SEC);
            events(div);
        });
        css("Redundant change, after -> active, then back", () -> {
            UIElement div = addDiv("animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(250 * SEC);
            events(div, "START 0", "END 100");
            animation.currentTime(150 * SEC);
            animation.currentTime(250 * SEC);
            events(div);
        });
        css("Call Animation.cancel after canceling animation.", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            double at = animation.currentTime();
            animation.cancel();
            events(div, "CANCEL " + at / SEC);
            animation.cancel();
            events(div);
        });
        css("Restart animation after canceling animation immediately.", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.cancel();
            animation.play();
            assertPhases(div, AnimationPhase.CANCEL, AnimationPhase.START);
        });
        css("Call Animation.cancel after restarting animation immediately.", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.cancel();
            animation.play();
            animation.cancel();
            assertPhases(div, AnimationPhase.CANCEL);
        });
        css("Set timeline and play transition after clearing the timeline.", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.timeline(AnimationTimeline.NONE);
            assertPhases(div, AnimationPhase.CANCEL);
            animation.timeline(document.timeline());
            animation.play();
            assertPhases(div, AnimationPhase.START);
        });
        css("Set null target effect after canceling the animation.", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.cancel();
            assertPhases(div, AnimationPhase.CANCEL);
            animation.effect((KeyframeEffect) null);
            events(div);
        });
        css("Cancel the animation after clearing the target effect.", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            animation.effect((KeyframeEffect) null);
            assertPhases(div, AnimationPhase.END);
            animation.cancel();
            events(div);
        });
        css("Replacing a running animation should get animationcancel earlier than animationstart", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            events(div, "START 0");
            style(div, "animation", "anim2 100s");
            assertNamed(div, "CANCEL anim", "START anim2");
        });
        css("The cancel event should be fired before the new start event if both have the same position in the animation list", () -> {
            UIElement div = addDiv("animation", "anim 100s, anim2 100s");
            assertNamed(div, "START anim", "START anim2");
            style(div, "animation", "anim3 100s, anim2 100s");
            assertNamed(div, "CANCEL anim", "START anim3");
        });
        css("The cancel event with an earlier position in animation list should be fired earlier", () -> {
            UIElement div = addDiv("animation", "anim 100s, anim2 100s, anim3 100s");
            assertNamed(div, "START anim", "START anim2", "START anim3");
            style(div, "animation", "anim3 100s");
            assertNamed(div, "CANCEL anim", "CANCEL anim2");
        });
        css("The order of the cancel events follows the relative positions in the animation list at the point when they were cancelled", () -> {
            UIElement div = addDiv("animation", "anim 100s, anim2 100s, anim3 100s");
            assertNamed(div, "START anim", "START anim2", "START anim3");
            style(div, "animation", "anim2 100s, anim 100s, anim3 100s");
            frame(0);
            style(div, "animation", "anim3 100s");
            assertNamed(div, "CANCEL anim2", "CANCEL anim");
        });
    }

    private void assertPhases(UIElement element, AnimationPhase... phases) {
        frame(16);
        frame(16);
        List<AnimationPhase> said = new ArrayList<>();
        for (AnimationEvent each : heard(element)) said.add(each.phase());
        heard(element).clear();
        assertEquals(List.of(phases), said);
    }

    private void assertNamed(UIElement element, String... expected) {
        frame(16);
        frame(16);
        List<String> said = new ArrayList<>();
        for (AnimationEvent each : heard(element)) said.add(each.phase() + " " + each.name());
        heard(element).clear();
        assertEquals(List.of(expected), said);
    }
}
