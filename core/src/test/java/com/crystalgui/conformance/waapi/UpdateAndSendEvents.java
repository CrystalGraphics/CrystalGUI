package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class UpdateAndSendEvents extends WaapiPage {

    UpdateAndSendEvents() {
        super("web-animations/timing-model/timelines/update-and-send-events.html");
        test("Fires cancel event before requestAnimationFrame", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, 100 * SEC);
            ready(animation);
            List<String> heard = new ArrayList<>();
            animation.onCancel.connect(x -> heard.add("cancel"));
            animation.cancel();
            assertEquals(List.of("cancel"), heard);
        });
        test("Fires finish event before requestAnimationFrame", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, 100 * SEC);
            ready(animation);
            List<String> heard = new ArrayList<>();
            animation.onFinish.connect(x -> heard.add("finish"));
            animation.finish();
            frame(0);
            assertEquals(List.of("finish"), heard);
        });
        test("Sorts finish events by composite order", () -> {
            document.styles().addStylesheet(StyleSheet.parse(
                    "@keyframes anim { } .b { animation: anim 100s; transition: margin-left 100s; margin-left: 100px }"));
            UIElement div = createDiv();
            frame(0);
            div.addClass("b");
            frame(0);
            animate(div, 100 * SEC);
            List<Animation> animations = div.getAnimations();
            List<String> heard = new ArrayList<>();
            for (Animation each : animations) each.onFinish.connect(x -> heard.add(kind(x)));
            frame(16);
            for (Animation each : animations) each.currentTime(100 * SEC - 1);
            frame(16);
            assertEquals(List.of("transition", "animation", "script"), heard);
        });
        test("Sorts finish events by scheduled event time", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, 100 * SEC);
            Animation b = animate(div, 100 * SEC);
            List<String> heard = new ArrayList<>();
            a.onFinish.connect(x -> heard.add("animA"));
            b.onFinish.connect(x -> heard.add("animB"));
            frame(16);
            a.currentTime(100 * SEC - 2);
            b.currentTime(100 * SEC - 1);
            frames(2);
            assertEquals(List.of("animB", "animA"), heard);
        });
        test("All timelines are updated before running microtasks", () -> {
            UIElement div = createDiv();
            Animation a = animate(div, 100 * SEC);
            Animation b = new Animation(new KeyframeEffect(div, List.of(), EffectTiming.of(100 * SEC)), AnimationTimeline.AUTO);
            b.timeline(new DocumentTimeline());
            b.play();
            a.currentTime(99.9 * SEC);
            b.currentTime(99.9 * SEC);
            List<String> heard = new ArrayList<>();
            a.finished().thenRun(() -> { heard.add("a " + b.playState()); });
            b.finished().thenRun(() -> { heard.add("b " + a.playState()); });
            for (int i = 0; i < 12; i++) frame(16);
            assertEquals(List.of("a FINISHED", "b FINISHED"), heard);
        });
        test("Sorts events for the same transition", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".b { transition: margin-left 100s; margin-left: 100px }"));
            UIElement div = createDiv();
            frame(0);
            div.addClass("b");
            frame(0);
            Animation animation = div.getAnimations().get(0);
            List<String> heard = new ArrayList<>();
            frame(16);
            animation.onCancel.connect(x -> heard.add("cancel"));
            div.onTransition.connect(event -> heard.add("transitioncancel"));
            animation.cancel();
            frame(0);
            assertEquals(List.of("cancel", "transitioncancel"), heard);
        });
        test("Playback events with the same timeline retain the order in which they are queued", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, 100 * SEC);
            List<String> heard = new ArrayList<>();
            animation.onCancel.connect(x -> heard.add("cancel"));
            animation.onFinish.connect(x -> heard.add("finish"));
            ready(animation);
            animation.finish();
            animation.cancel();
            frame(0);
            assertEquals(List.of("finish", "cancel"), heard);
        });
        leaveOut("Queues a cancel event in transitionstart event callback");
        leaveOut("Sorts cancel events by composite order", "Java's signals are heard as the call is made");
    }

    private static String kind(Animation animation) {
        return animation.transitionProperty() != null ? "transition" : animation.animationName() != null ? "animation" : "script";
    }
}
