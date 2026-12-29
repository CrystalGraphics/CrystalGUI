package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;

final class UpdatingTheFinishedState extends WaapiPage {

    UpdatingTheFinishedState() {
        super("web-animations/timing-model/animations/updating-the-finished-state.html");
        test("Updating the finished state when playing past end", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.currentTime(100 * SEC - 1);
            frame(16);
            assertTime(100 * SEC, anim.currentTime());
        });
        test("Updating the finished state when seeking past end", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.currentTime(200 * SEC);
            frame(16);
            assertTime(200 * SEC, anim.currentTime());
        });
        test("Updating the finished state when seeking exactly to end", () -> {
            Animation anim = hundred();
            ready(anim);
            anim.currentTime(100 * SEC);
            frame(16);
            assertTime(100 * SEC, anim.currentTime());
        });
        test("Updating the finished state when playing in reverse past zero", () -> {
            Animation anim = hundred();
            anim.playbackRate(-1);
            anim.play();
            ready(anim);
            anim.currentTime(1);
            frame(16);
            assertTime(0, anim.currentTime());
        });
        test("Updating the finished state when seeking a reversed animation past zero", () -> {
            Animation anim = hundred();
            anim.playbackRate(-1);
            anim.play();
            ready(anim);
            anim.currentTime(-100 * SEC);
            frame(16);
            assertTime(-100 * SEC, anim.currentTime());
        });
        test("Updating the finished state when seeking a reversed animation exactly to zero", () -> {
            Animation anim = hundred();
            anim.playbackRate(-1);
            anim.play();
            ready(anim);
            anim.currentTime(0);
            frame(16);
            assertTime(0, anim.currentTime());
        });
        test("Updating the finished state when playing before end", () -> {
            Animation anim = hundred();
            anim.finish();
            ready(anim);
            assertTime(100 * SEC, anim.currentTime());
            anim.effect().updateTiming(anim.effect().timing().duration(anim.effect().timing().duration() * 2));
            frame(16);
            assertTrue(anim.currentTime() > 100 * SEC);
        });
        test("Updating the finished state when seeking before end", () -> {
            Animation anim = hundred();
            anim.finish();
            ready(anim);
            anim.currentTime(50 * SEC);
            assertTime(50 * SEC, anim.currentTime());
            frame(16);
            assertTrue(anim.currentTime() > 50 * SEC);
        });
        test("Updating the finished state when seeking a reversed animation before end", () -> {
            Animation anim = hundred();
            anim.playbackRate(-1);
            ready(anim);
            anim.currentTime(50 * SEC);
            assertTime(50 * SEC, anim.currentTime());
            frame(16);
            assertTrue(anim.currentTime() < 50 * SEC);
        });
        test("Updating the finished state when playback rate is zero and the current time is less than zero", () -> {
            Animation anim = hundred();
            anim.playbackRate(0);
            ready(anim);
            anim.currentTime(-100 * SEC);
            frame(16);
            assertTime(-100 * SEC, anim.currentTime());
        });
        test("Updating the finished state when playback rate is zero and the current time is less than end", () -> {
            Animation anim = hundred();
            anim.playbackRate(0);
            ready(anim);
            anim.currentTime(50 * SEC);
            frame(16);
            assertTime(50 * SEC, anim.currentTime());
        });
        test("Updating the finished state when playback rate is zero and the current time is greater than end", () -> {
            Animation anim = hundred();
            anim.playbackRate(0);
            ready(anim);
            anim.currentTime(200 * SEC);
            frame(16);
            assertTime(200 * SEC, anim.currentTime());
        });
        test("Updating the finished state when current time is unresolved", () -> {
            Animation anim = hundred();
            anim.cancel();
            anim.effect().updateTiming(anim.effect().timing().duration(200 * SEC));
            assertNull(anim.currentTime());
            frames(1);
            assertNull(anim.currentTime());
        });
        test("Updating the finished state when there is a pending task", () -> {
            Animation anim = hundred();
            anim.cancel();
            anim.currentTime(75 * SEC);
            anim.play();
            anim.effect().updateTiming(anim.effect().timing().duration(50 * SEC));
            assertTime(75 * SEC, anim.currentTime());
        });
        test("Updating the finished state when start time is unresolved and did seek = false", () -> {
            Animation anim = hundred();
            anim.cancel();
            anim.currentTime(150 * SEC);
            anim.effect().updateTiming(anim.effect().timing().duration(200 * SEC));
            frames(1);
            assertTime(150 * SEC, anim.currentTime());
            assertNull(anim.startTime());
        });
        test("Updating the finished state when start time is unresolved and did seek = true", () -> {
            Animation anim = hundred();
            anim.cancel();
            anim.currentTime(150 * SEC);
            anim.currentTime(50 * SEC);
            assertTime(50 * SEC, anim.currentTime());
            assertNull(anim.startTime());
        });
        test("Finish notification steps don't run when the animation seeks to finish and then seeks back again", () -> {
            Animation animation = animate(createDiv(), 1);
            List<Animation> finishes = finishes(animation);
            CompletionStage<Animation> finished = animation.finished();
            animation.currentTime(1);
            animation.currentTime(0);
            animation.pause();
            frames(3);
            assertTrue(finishes.isEmpty());
            assertFalse(done(finished));
        });
        test("Finish notification steps run when the animation completes normally", () -> {
            Animation animation = animate(createDiv(), 1);
            ready(animation);
            assertFinishes(animation, finishes(animation));
        });
        test("Finish notification steps run when an animation without a target effect completes normally", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(1));
            animation.play();
            ready(animation);
            assertFinishes(animation, finishes(animation));
        });
        test("Finish notification steps run when the animation seeks past finish", () -> {
            Animation animation = animate(createDiv(), 1);
            ready(animation);
            animation.currentTime(10);
            assertFinishes(animation, finishes(animation));
        });
        test("Finish notification steps run when the animation completes with .finish(), even if we then seek away", () -> {
            Animation animation = animate(createDiv(), 1);
            ready(animation);
            List<Animation> finishes = finishes(animation);
            CompletionStage<Animation> finished = animation.finished();
            animation.finish();
            animation.currentTime(0);
            animation.pause();
            frames(2);
            assertTrue(done(finished));
            assertEquals(1, finishes.size());
        });
        test("Animation finished promise is replaced after seeking back to start", () -> {
            Animation animation = animate(createDiv(), 1);
            CompletionStage<Animation> first = animation.finished();
            finished(animation);
            animation.currentTime(0);
            frame(16);
            assertNotSame(first, animation.finished());
        });
        test("Animation finished promise is replaced after replaying from start", () -> {
            Animation animation = animate(createDiv(), 1);
            CompletionStage<Animation> first = animation.finished();
            finished(animation);
            animation.play();
            assertNotSame(first, animation.finished());
        });
        test("Animation finish event is fired again after seeking back to start", () -> {
            Animation animation = animate(createDiv(), 1);
            List<Animation> finishes = finishes(animation);
            frames(3);
            assertEquals(1, finishes.size());
            animation.currentTime(0);
            frames(3);
            assertEquals(2, finishes.size());
        });
        test("Animation finish event is fired again after replaying from start", () -> {
            Animation animation = animate(createDiv(), 1);
            List<Animation> finishes = finishes(animation);
            frames(3);
            assertEquals(1, finishes.size());
            animation.play();
            frames(3);
            assertEquals(2, finishes.size());
        });
        test("finish event is not fired at the end of the active interval when the endDelay has not expired", () -> {
            Animation anim = animate(createDiv(), EffectTiming.of(100000).endDelay(50000));
            List<Animation> finishes = finishes(anim);
            ready(anim);
            anim.currentTime(100000);
            frames(2);
            assertTrue(finishes.isEmpty());
        });
        test("finish event is fired after the endDelay has expired", () -> {
            Animation anim = animate(createDiv(), EffectTiming.of(100000).endDelay(30000));
            ready(anim);
            anim.currentTime(110000);
            List<Animation> finishes = finishes(anim);
            frames(2);
            assertTrue(finishes.isEmpty());
            anim.currentTime(130000);
            frames(2);
            assertEquals(1, finishes.size());
        });
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }

    private static List<Animation> finishes(Animation animation) {
        List<Animation> heard = new ArrayList<>();
        animation.onFinish.connect(heard::add);
        return heard;
    }

    /** The finish event and the finished promise, both. */
    private void assertFinishes(Animation animation, List<Animation> heard) {
        finished(animation);
        assertEquals(1, heard.size());
    }
}
