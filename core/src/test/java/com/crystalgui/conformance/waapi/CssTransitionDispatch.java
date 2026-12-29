package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/event-dispatch.tentative.html}. */
final class CssTransitionDispatch extends CssPage {

    CssTransitionDispatch() {
        super("css/css-transitions/event-dispatch.tentative.html",
                "");
        css("Idle -> Pending or Before", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0");
        });
        css("Idle -> Before", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.startTime(timelineTime());
            says(said, "RUN margin-left 0");
        });
        css("Idle or Pending -> Active", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.currentTime(100 * SEC);
            one.pause();
            says(said, "RUN margin-left 0", "START margin-left 0");
        });
        css("Idle or Pending -> After", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.finish();
            says(said, "RUN margin-left 0", "START margin-left 0", "END margin-left 100");
        });
        css("Before -> Idle (display: none)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0");
            ready(one);
            style(div, "display", "none");
            says(said, "CANCEL margin-left 0");
        });
        css("Before -> Idle (Animation.timeline = null)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0");
            ready(one);
            one.timeline(AnimationTimeline.NONE);
            says(said, "CANCEL margin-left 0");
        });
        css("Before -> Active", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0");
            ready(one);
            one.currentTime(100 * SEC);
            says(said, "START margin-left 0");
        });
        css("Before -> After", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0");
            ready(one);
            one.currentTime(200 * SEC);
            says(said, "START margin-left 0", "END margin-left 100");
        });
        css("Active -> Idle, no delay (display: none)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.pause();
            says(said, "RUN margin-left 0", "START margin-left 0");
            style(div, "display", "none");
            says(said, "CANCEL margin-left 0");
        });
        css("Active -> Idle, no delay (Animation.timeline = null)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0", "START margin-left 0");
            one.currentTime(0 * SEC);
            one.timeline(AnimationTimeline.NONE);
            says(said, "CANCEL margin-left 0");
        });
        css("Active -> Idle, with positive delay (display: none)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.pause();
            one.currentTime(100 * SEC);
            says(said, "RUN margin-left 0", "START margin-left 0");
            style(div, "display", "none");
            says(said, "CANCEL margin-left 0");
        });
        css("Active -> Idle, with positive delay (Animation.timeline = null)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.currentTime(100 * SEC);
            says(said, "RUN margin-left 0", "START margin-left 0");
            one.currentTime(100 * SEC);
            one.timeline(AnimationTimeline.NONE);
            says(said, "CANCEL margin-left 0");
        });
        css("Active -> Idle, with negative delay (display: none)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s -50s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.pause();
            says(said, "RUN margin-left 50", "START margin-left 50");
            style(div, "display", "none");
            says(said, "CANCEL margin-left 50");
        });
        css("Active -> Idle, with negative delay (Animation.timeline = null)", () -> {
            UIElement div = addDiv("transition", "margin-left 100s -50s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 50", "START margin-left 50");
            one.currentTime(50 * SEC);
            one.timeline(AnimationTimeline.NONE);
            says(said, "CANCEL margin-left 0");
        });
        css("Active -> Before", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.currentTime(100 * SEC);
            says(said, "RUN margin-left 0", "START margin-left 0");
            one.currentTime(0 * SEC);
            says(said, "END margin-left 0");
        });
        css("Active -> After", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.currentTime(100 * SEC);
            says(said, "RUN margin-left 0", "START margin-left 0");
            one.currentTime(200 * SEC);
            says(said, "END margin-left 100");
        });
        css("After -> Before", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.finish();
            says(said, "RUN margin-left 0", "START margin-left 0", "END margin-left 100");
            one.currentTime(0 * SEC);
            says(said, "START margin-left 100", "END margin-left 0");
        });
        css("After -> Active", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.finish();
            says(said, "RUN margin-left 0", "START margin-left 0", "END margin-left 100");
            one.currentTime(100 * SEC);
            says(said, "START margin-left 100");
        });
        css("Calculating the interval start and end time with negative start delay.", () -> {
            UIElement div = addDiv("transition", "margin-left 100s -50s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 50", "START margin-left 50");
            one.finish();
            says(said, "END margin-left 100");
        });
        css("Calculating the interval start and end time with negative end delay.", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            says(said, "RUN margin-left 0");
            one.effect(new KeyframeEffect(div, Keyframe.indexed().values("margin-left", "0px", "100px").build(), EffectTiming.of(100 * SEC).endDelay(-50 * SEC)));
            one.cancel();
            one.play();
            frame(16);
            frame(16);
            assertTrue(said.toString(), said.size() == 3 && said.get(2).equals("START margin-left 0"));
            said.clear();
            one.finish();
            says(said, "END margin-left 50");
        });
        css("Call Animation.cancel after canceling transition.", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            phases(said, "RUN");
            style(div, "display", "none");
            phases(said, "CANCEL");
            one.cancel();
            phases(said);
        });
        css("Restart transition after canceling transition immediately", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            phases(said, "RUN");
            one.cancel();
            one.play();
            phases(said, "CANCEL", "RUN");
        });
        css("Call Animation.cancel after restarting transition immediately", () -> {
            UIElement div = addDiv("transition", "margin-left 100s 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            phases(said, "RUN");
            style(div, "display", "none");
            one.play();
            one.cancel();
            phases(said, "CANCEL");
        });
        css("Set timeline and play transition after clear the timeline", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            phases(said, "RUN", "START");
            one.timeline(AnimationTimeline.NONE);
            phases(said, "CANCEL");
            one.timeline(document.timeline());
            one.play();
            phases(said, "RUN", "START");
        });
        css("Set null target effect after canceling the transition", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            phases(said, "RUN", "START");
            one.cancel();
            phases(said, "CANCEL");
            one.effect(null);
            phases(said);
        });
        css("Cancel the transition after clearing the target effect", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            phases(said, "RUN", "START");
            one.effect(null);
            phases(said, "END");
            one.cancel();
            phases(said);
        });
        css("Cancel the transition after it finishes", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.finish();
            phases(said, "RUN", "START", "END");
            one.cancel();
            phases(said);
        });
        css("Replacing a running transition should get transitioncancel earlier than transitionrun and transitionstart", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.currentTime(50 * SEC);
            phases(said, "RUN", "START");
            style(div, "margin-left", "200px");
            phases(said, "CANCEL", "RUN", "START");
        });
        css("Replacing two running transitions on the same target should get two transitioncancel events earlier than two transitionrun events, per transition generation", () -> {
            UIElement div = addDiv("transition", "margin-left 100s, margin-top 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            style(div, "margin-top", "100px");
            List<Animation> both = div.getAnimations();
            both.get(0).currentTime(50 * SEC);
            both.get(1).currentTime(50 * SEC);
            frame(16);
            frame(16);
            said.clear();
            style(div, "margin-left", "200px");
            style(div, "margin-top", "200px");
            frame(16);
            frame(16);
            assertEquals(said.toString(), "[CANCEL, CANCEL, RUN, RUN]", said.stream().filter(each -> !each.startsWith("START")).map(each -> each.split(" ")[0]).toList().toString());
        });
        css("Replacing a running transition and forcing to flush the style together should get the correct event order", () -> {
            UIElement div = addDiv("transition", "margin-left 100s");
            List<String> said = transitions(div);
            styleOf(div, "margin-left");
            style(div, "margin-left", "100px");
            Animation one = div.getAnimations().get(0);
            one.currentTime(50 * SEC);
            phases(said, "RUN", "START");
            frame(100);
            style(div, "margin-left", "200px");
            styleOf(div, "margin-left");
            phases(said, "CANCEL", "RUN", "START");
        });
    }
    private void phases(List<String> said, String... expected) {
        frame(16);
        frame(16);
        assertEquals(said.toString(), List.of(expected), said.stream().map(each -> each.split(" ")[0]).toList());
        said.clear();
    }

    private void says(List<String> said, String... expected) {
        frame(16);
        frame(16);
        assertEquals(List.of(expected), said);
        said.clear();
    }
}
