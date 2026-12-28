package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.ui.dom.UIElement;

final class FinishingAnAnimation extends WaapiPage {

    FinishingAnAnimation() {
        super("web-animations/timing-model/animations/finishing-an-animation.html");
        test("Finishing an animation with a zero playback rate throws", () -> {
            Animation animation = hundred();
            animation.playbackRate(0);
            assertInvalidState(animation::finish);
        });
        test("Finishing an infinite animation throws", () -> {
            Animation animation = forEver();
            assertInvalidState(animation::finish);
        });
        test("Finishing an animation seeks to the end time", () -> {
            Animation animation = hundred();
            animation.finish();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Finishing an animation with a current time past the effect end jumps back to the end", () -> {
            Animation animation = hundred();
            animation.currentTime(animation.effect().computedTiming().endTime() + SEC);
            animation.finish();
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Finishing a reversed animation jumps to zero time", () -> {
            Animation animation = hundred();
            animation.currentTime(100 * SEC);
            finished(animation);
            animation.playbackRate(-1);
            animation.finish();
            assertTime(0, animation.currentTime());
        });
        test("Finishing a reversed animation with a current time less than zero makes it jump back to zero", () -> {
            Animation animation = hundred();
            animation.currentTime(100 * SEC);
            finished(animation);
            animation.playbackRate(-1);
            animation.currentTime(-1000);
            animation.finish();
            assertTime(0, animation.currentTime());
        });
        test("Finishing a paused animation resolves the start time", () -> {
            Animation animation = hundred();
            animation.pause();
            ready(animation);
            animation.finish();
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTime(timelineTime() - 100 * SEC, animation.startTime());
        });
        test("Finishing a pause-pending animation resolves the pending task immediately and update the start time", () -> {
            Animation animation = hundred();
            animation.playbackRate(2);
            animation.pause();
            animation.finish();
            assertFalse(animation.pending());
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTime(timelineTime() - 100 * SEC / 2, animation.startTime());
        });
        test("Finishing a pause-pending animation with negative playback rate resolves the pending task immediately", () -> {
            Animation animation = hundred();
            animation.playbackRate(-2);
            animation.pause();
            animation.finish();
            assertFalse(animation.pending());
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTime(timelineTime(), animation.startTime());
        });
        test("Finishing an animation while play-pending resolves the pending task immediately", () -> {
            Animation animation = hundred();
            animation.playbackRate(0.5);
            animation.finish();
            assertFalse(animation.pending());
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTime(timelineTime() - 100 * SEC / 0.5, animation.startTime());
        });
        test("Finishing an animation during an aborted pause makes it finished immediately", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.pause();
            animation.play();
            animation.finish();
            assertEquals(PlayState.FINISHED, animation.playState());
        });
        test("Finishing an animation resolves the finished promise synchronously", () -> {
            Animation animation = hundred();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.finish();
            assertTrue(done(finished));
        });
        test("Finishing an animation without a target resolves the finished promise synchronously", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(100 * SEC));
            animation.play();
            CompletionStage<Animation> finished = animation.finished();
            ready(animation);
            animation.finish();
            assertTrue(done(finished));
        });
        test("A pending ready promise is resolved and not replaced when the animation is finished", () -> {
            Animation animation = hundred();
            CompletionStage<Animation> ready = animation.ready();
            animation.finish();
            finished(animation);
            assertSame(ready, animation.ready());
            assertTrue(done(ready));
        });
        test("A pending playback rate should be applied immediately when an animation is finished", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.updatePlaybackRate(2);
            assertTrue(animation.pending());
            animation.finish();
            assertFalse(animation.pending());
            assertEquals(2, animation.playbackRate(), 0);
            assertTime(100 * SEC, animation.currentTime());
        });
        test("An exception should be thrown if the effective playback rate is zero", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.updatePlaybackRate(0);
            assertInvalidState(animation::finish);
        });
        test("An exception should be thrown when finishing if the effective playback rate is positive and the target effect end is infinity", () -> {
            Animation animation = forEver();
            animation.currentTime(50 * SEC);
            animation.playbackRate(-1);
            ready(animation);
            animation.updatePlaybackRate(1);
            assertInvalidState(animation::finish);
        });
        test("An exception is NOT thrown when finishing if the effective playback rate is negative and the target effect end is infinity", () -> {
            Animation animation = forEver();
            ready(animation);
            animation.updatePlaybackRate(-1);
            animation.finish();
        });
        test("Finishing an animation fires finish event on orphaned element", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, 100 * SEC);
            document.remove(div);
            CompletionStage<Animation> finished = animation.finished();
            frame(16);
            animation.finish();
            frame(16);
            assertTrue(done(finished));
        });
        test("Finishing a canceled animation sets the current and start times", () -> {
            Animation animation = hundred();
            ready(animation);
            CompletionStage<Animation> original = animation.finished();
            animation.cancel();
            assertNull(animation.startTime());
            assertNull(animation.currentTime());
            assertNotSame(original, animation.finished());
            animation.finish();
            assertEquals(PlayState.FINISHED, animation.playState());
            assertTime(timelineTime() - 100 * SEC, animation.startTime());
            assertTime(100 * SEC, animation.currentTime());
        });
        test("Finishing an animation fires finish event when a finish event listener is added as the finished promise resolves", () -> {
            Animation animation = animate(createDiv(), 1);
            finished(animation);
        });
    }

    /** {@code createDiv(t).animate(null, 100 * MS_PER_SEC)}. */
    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }

    private Animation forEver() {
        return animate(createDiv(), EffectTiming.of(100 * SEC).iterations(Double.POSITIVE_INFINITY));
    }
}
