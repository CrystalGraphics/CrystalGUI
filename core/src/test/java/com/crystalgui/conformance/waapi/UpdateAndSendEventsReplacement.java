package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class UpdateAndSendEventsReplacement extends WaapiPage {

    UpdateAndSendEventsReplacement() {
        super("web-animations/timing-model/timelines/update-and-send-events-replacement.html");
        test("Removes an animation when another covers the same properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after another animation finishes", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE", a);
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after multiple other animations finish", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1").set("width", "100px"));
            finished(a);
            states("ACTIVE", a);
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("width", "200px"));
            finished(b);
            states("ACTIVE ACTIVE", a, b);
            Animation c = animate(div, forwards(1), Keyframe.at(1).set("opacity", "0.5"));
            finished(c);
            states("REMOVED ACTIVE ACTIVE", a, b, c);
        });
        test("Removes an animation after it finishes", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("ACTIVE", b);
            a.currentTime(99.99 * SEC);
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after seeking another animation", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            b.finish();
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after seeking it", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("ACTIVE ACTIVE", a, b);
            a.finish();
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating the fill mode of another animation", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            b.effect().updateTiming(b.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its fill mode", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            a.effect().updateTiming(a.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating another animation's effect to one with different timing", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            b.effect(new KeyframeEffect(div, List.of(Keyframe.at(1).set("opacity", "1")), forwards(1)));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its effect to one with different timing", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, EffectTiming.of(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("ACTIVE ACTIVE", a, b);
            a.effect(new KeyframeEffect(div, List.of(Keyframe.at(1).set("opacity", "1")), forwards(1)));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating another animation's timeline", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            b.timeline(new DocumentTimeline(timelineTime() - 100 * SEC - b.startTime()));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its timeline", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("ACTIVE ACTIVE", a, b);
            a.timeline(new DocumentTimeline(timelineTime() - 100 * SEC - a.startTime()));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating another animation's effect's properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("width", "100px"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            ((KeyframeEffect) b.effect()).keyframes(List.of(Keyframe.at(1).set("width", "100px").set("opacity", "1")));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its effect's properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1").set("width", "100px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("width", "200px"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            ((KeyframeEffect) a.effect()).keyframes(List.of(Keyframe.at(1).set("width", "100px")));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating another animation's effect to one with different properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("width", "100px"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            b.effect(new KeyframeEffect(div, List.of(Keyframe.at(1).set("width", "100px").set("opacity", "1")), forwards(1)));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its effect to one with different properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1").set("width", "100px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("width", "200px"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            a.effect(new KeyframeEffect(div, List.of(Keyframe.at(1).set("width", "100px")), forwards(1)));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation when another animation uses a shorthand", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("margin-left", "10px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("margin", "20px"));
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation that uses a shorthand", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("margin", "10px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("margin-left", "10px").set("margin-top", "20px").set("margin-right", "30px").set("margin-bottom", "40px"));
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation by another animation using logical properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("margin-left", "10px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("margin-inline-start", "20px"));
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation using logical properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("margin-inline-start", "10px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("margin-left", "20px"));
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating another animation's effect's target", () -> {
            UIElement divA = createDiv(), divB = createDiv();
            Animation a = animate(divA, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(divB, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            ((KeyframeEffect) b.effect()).target(divA);
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its effect's target", () -> {
            UIElement divA = createDiv(), divB = createDiv();
            Animation a = animate(divA, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(divB, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            ((KeyframeEffect) a.effect()).target(divB);
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating another animation's effect to one with a different target", () -> {
            UIElement divA = createDiv(), divB = createDiv();
            Animation a = animate(divA, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(divB, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            b.effect(new KeyframeEffect(divA, List.of(Keyframe.at(1).set("opacity", "1")), forwards(1)));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Removes an animation after updating its effect to one with a different target", () -> {
            UIElement divA = createDiv(), divB = createDiv();
            Animation a = animate(divA, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(divB, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE ACTIVE", a, b);
            a.effect(new KeyframeEffect(divB, List.of(Keyframe.at(1).set("opacity", "1")), forwards(1)));
            states("ACTIVE ACTIVE", a, b);
            frame(16);
            states("REMOVED ACTIVE", a, b);
        });
        test("Does NOT remove a CSS animation tied to markup", () -> {
            document.styles().addStylesheet(StyleSheet.parse(
                    "@keyframes opacity-animation { from { opacity: 0 } to { opacity: 1 } } .a { animation: opacity-animation 1ms forwards }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(0);
            Animation css = div.getAnimations().get(0);
            Animation script = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(script);
            states("ACTIVE ACTIVE", css, script);
        });
        test("Removes a CSS animation no longer tied to markup", () -> {
            document.styles().addStylesheet(StyleSheet.parse(
                    "@keyframes opacity-animation { from { opacity: 0 } to { opacity: 1 } } .a { animation: opacity-animation 1ms forwards }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(0);
            Animation css = div.getAnimations().get(0);
            div.removeClass("a");
            frame(0);
            assertEquals(PlayState.IDLE, css.playState());
            css.play();
            Animation script = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(script);
            states("REMOVED ACTIVE", css, script);
        });
        test("Does NOT remove a CSS transition tied to markup", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".a { opacity: 0; transition: opacity 1ms } .b { opacity: 1 } .none { transition-property: none }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(0);
            div.addClass("b");
            frame(0);
            Animation transition = div.getAnimations().get(0);
            transition.effect().updateTiming(transition.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            Animation script = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(script);
            states("ACTIVE ACTIVE", transition, script);
        });
        test("Removes a CSS transition no longer tied to markup", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".a { opacity: 0; transition: opacity 1ms } .b { opacity: 1 } .none { transition-property: none }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(0);
            div.addClass("b");
            frame(0);
            Animation transition = div.getAnimations().get(0);
            transition.effect().updateTiming(transition.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            div.addClass("none");
            frame(0);
            assertEquals(PlayState.IDLE, transition.playState());
            transition.play();
            Animation script = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(script);
            states("REMOVED ACTIVE", transition, script);
        });
        test("Dispatches an event when removing", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            List<String> heard = new ArrayList<>();
            a.onRemove.connect(x -> heard.add("at " + x.currentTime()));
            frames(3);
            assertEquals(List.of("at 1.0"), heard);
        });
        test("Does NOT dispatch a remove event twice", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            int[] removed = {0};
            a.onRemove.connect(x -> removed[0]++);
            frames(3);
            a.play();
            frame(16);
            a.finish();
            frame(16);
            assertEquals(1, removed[0]);
        });
        test("Does NOT remove an animation after making a redundant change to another animation's current time", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE", a);
            b.finish();
            b.currentTime(0);
            frame(16);
            states("ACTIVE", a);
        });
        test("Does NOT remove an animation after making a redundant change to its current time", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("ACTIVE", a);
            a.finish();
            a.currentTime(0);
            frame(16);
            states("ACTIVE", a);
        });
        test("Does NOT remove an animation after making a redundant change to another animation's timeline", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE", a);
            b.timeline(new DocumentTimeline(timelineTime() - 100 * SEC - b.startTime()));
            b.timeline(document.timeline());
            frame(16);
            states("ACTIVE", a);
        });
        test("Does NOT remove an animation after making a redundant change to its timeline", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(100 * SEC), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(b);
            states("ACTIVE", a);
            a.timeline(new DocumentTimeline(timelineTime() - 100 * SEC - a.startTime()));
            a.timeline(document.timeline());
            frame(16);
            states("ACTIVE", a);
        });
        test("Does NOT remove an animation after making a redundant change to another animation's effect's properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("margin-left", "100px"));
            finished(a);
            states("ACTIVE", a);
            ((KeyframeEffect) b.effect()).keyframes(List.of(Keyframe.at(1).set("margin-left", "100px").set("opacity", "1")));
            ((KeyframeEffect) b.effect()).keyframes(List.of(Keyframe.at(1).set("margin-left", "100px")));
            frame(16);
            states("ACTIVE", a);
        });
        test("Does NOT remove an animation after making a redundant change to its effect's properties", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("margin-left", "100px"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            finished(a);
            states("ACTIVE", a);
            ((KeyframeEffect) a.effect()).keyframes(List.of(Keyframe.at(1).set("opacity", "1")));
            ((KeyframeEffect) a.effect()).keyframes(List.of(Keyframe.at(1).set("margin-left", "100px")));
            frame(16);
            states("ACTIVE", a);
        });
        test("Updates ALL timelines before checking for replacement", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            b.timeline(new DocumentTimeline());
            finished(a);
            states("REMOVED ACTIVE", a, b);
        });
        test("Dispatches remove events after finish events", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            List<String> events = new ArrayList<>();
            a.onFinish.connect(x -> events.add("animA:finish"));
            a.onRemove.connect(x -> events.add("animA:remove"));
            b.onFinish.connect(x -> events.add("animB:finish"));
            b.onRemove.connect(x -> events.add("animB:remove"));
            frames(3);
            assertEquals(List.of("animA:finish", "animB:finish", "animA:remove"), events);
        });
        test("Queues all remove events before running them", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, forwards(1), Keyframe.at(1).set("opacity", "1"));
            Animation b = animate(div, forwards(1), Keyframe.at(1).set("width", "100px"));
            Animation c = animate(div, forwards(1), Keyframe.at(1).set("opacity", "0.5").set("width", "200px"));
            a.onRemove.connect(x -> ((KeyframeEffect) c.effect()).keyframes(List.of(Keyframe.at(1).set("opacity", "0.5"))));
            frames(3);
            states("REMOVED REMOVED ACTIVE", a, b, c);
        });
        leaveOut("Removes an animation by another animation using logical properties after updating the context");
        leaveOut("Fires remove event before requestAnimationFrame");
        leaveOut("Performs removal in deeply nested iframes");
    }

    private static EffectTiming forwards(double ms) {
        return EffectTiming.of(ms).fill(EffectTiming.Fill.FORWARDS);
    }

    /** Each animation's {@code replaceState}, in order. */
    private static void states(String expected, Animation... animations) {
        StringBuilder actual = new StringBuilder();
        for (Animation each : animations) actual.append(actual.length() > 0 ? " " : "").append(each.replaceState());
        assertEquals(expected, actual.toString());
    }
}
