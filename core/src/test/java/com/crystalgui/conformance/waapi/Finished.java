package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;

final class Finished extends WaapiPage {

    Finished() {
        super("web-animations/interfaces/Animation/finished.html");
        test("Test pausing then playing does not change the finished promise", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            ready(animation);
            assertSame(previous, animation.finished());
            animation.pause();
            assertSame(previous, animation.finished());
            animation.play();
            assertSame(previous, animation.finished());
            animation.currentTime(100 * SEC);
            finished(animation);
            assertSame(previous, animation.finished());
        });
        test("Test restarting a finished animation", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.finish();
            assertSame(previous, animation.finished());
            animation.play();
            assertNotSame(previous, animation.finished());
            previous = animation.finished();
            animation.play();
            assertSame(previous, animation.finished());
        });
        test("Test restarting a reversed finished animation", () -> {
            Animation animation = plain();
            animation.finish();
            CompletionStage<Animation> previous = animation.finished();
            animation.playbackRate(-1);
            assertNotSame(previous, animation.finished());
            animation.currentTime(0);
            finished(animation);
            previous = animation.finished();
            animation.play();
            assertNotSame(previous, animation.finished());
        });
        test("Test redundant finishing of animation", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.finish();
            animation.currentTime(100 * SEC + 1000);
            assertSame(previous, animation.finished());
        });
        test("Finished promise does not resolve when paused", () -> {
            Animation animation = plain();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.pause();
            ready(animation);
            animation.currentTime(100 * SEC);
            frames(2);
            assertFalse(done(finished));
        });
        test("Finished promise does not resolve when pause-pending", () -> {
            Animation animation = plain();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.currentTime(50 * SEC);
            animation.pause();
            animation.currentTime(100 * SEC);
            frames(2);
            assertFalse(done(finished));
        });
        test("The finished promise is fulfilled with its Animation", () -> {
            Animation animation = plain();
            animation.finish();
            assertSame(animation, animation.finished().toCompletableFuture().getNow(null));
        });
        test("finished promise is rejected when an animation is canceled by calling cancel()", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.cancel();
            assertAborted(previous);
            assertNotSame(previous, animation.finished());
        });
        test("canceling an already-finished animation replaces the finished promise", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.finish();
            animation.cancel();
            assertNotSame(previous, animation.finished());
        });
        test("Test finished promise changes for animation duration changes", () -> {
            Animation animation = plain();
            animation.currentTime(50 * SEC);
            ready(animation);
            double before = animation.currentTime();
            CompletionStage<Animation> finished = animation.finished();
            animation.effect().updateTiming(animation.effect().timing().duration(25 * SEC));
            assertTrue(done(finished));
            assertTime(before, animation.currentTime());
            CompletionStage<Animation> previous = animation.finished();
            animation.effect().updateTiming(animation.effect().timing().duration(100 * SEC));
            assertNotSame(previous, animation.finished());
        });
        test("Test finished promise changes when playbackRate == 0", () -> {
            Animation animation = plain();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.playbackRate(0);
            animation.currentTime(100 * SEC + 1000);
            frames(2);
            assertFalse(done(finished));
        });
        test("Test finished promise resolves when reaching to the natural boundary.", () -> {
            Animation animation = plain();
            ready(animation);
            animation.playbackRate(-1);
            finished(animation);
        });
        test("Test finished promise changes when a prior finished promise resolved and the animation falls out finished state", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.finish();
            animation.currentTime(0);
            assertNotSame(previous, animation.finished());
        });
        test("Test no new finished promise generated when finished state is checked asynchronously", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.currentTime(100 * SEC);
            animation.currentTime(50 * SEC);
            assertSame(previous, animation.finished());
        });
        test("Test new finished promise generated when finished state is checked synchronously", () -> {
            Animation animation = plain();
            CompletionStage<Animation> previous = animation.finished();
            animation.finish();
            animation.currentTime(50 * SEC);
            assertNotSame(previous, animation.finished());
        });
        test("Test synchronous finished promise resolved even if finished state is changed soon", () -> {
            Animation animation = plain();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.finish();
            animation.currentTime(50 * SEC);
            assertTrue(done(finished));
        });
        test("Test synchronous finished promise resolved even if asynchronous finished promise happens just before synchronous promise", () -> {
            Animation animation = plain();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.currentTime(100 * SEC);
            animation.finish();
            assertTrue(done(finished));
        });
        test("Test finished promise is not resolved when the animation falls out finished state immediately", () -> {
            Animation animation = plain();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.currentTime(100 * SEC);
            animation.currentTime(50 * SEC);
            frames(2);
            assertFalse(done(finished));
        });
        test("Test finished promise is not resolved once the animation falls out finished state even though the current finished promise is generated soon after animation state became finished", () -> {
            Animation animation = plain();
            ready(animation);
            animation.currentTime(100 * SEC);
            CompletionStage<Animation> finished = animation.finished();
            animation.currentTime(0);
            frames(2);
            assertFalse(done(finished));
        });
        test("Finished promise should be resolved after the ready promise is resolved", () -> {
            Animation animation = plain();
            List<String> order = order(animation);
            animation.finish();
            frames(3);
            assertEquals(List.of("ready", "finished"), order);
        });
        test("Finished promise should be rejected after the ready promise is rejected", () -> {
            Animation animation = plain();
            List<String> order = order(animation);
            animation.cancel();
            frames(3);
            assertEquals(List.of("ready rejected", "finished rejected"), order);
        });
        test("Finished promise does not report an unhandledrejection when rejected", () -> {
            Animation animation = plain();
            animation.cancel();
            frames(2);
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }

    private static List<String> order(Animation animation) {
        List<String> order = new ArrayList<>();
        animation.ready().whenComplete((a, e) -> order.add(e == null ? "ready" : "ready rejected"));
        animation.finished().whenComplete((a, e) -> order.add(e == null ? "finished" : "finished rejected"));
        return order;
    }
}
