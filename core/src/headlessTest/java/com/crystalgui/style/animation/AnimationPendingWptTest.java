package com.crystalgui.style.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import org.junit.Before;
import org.junit.Test;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * Pending plays and pauses, {@code ready}, {@code startTime} and a nullable {@code currentTime}, case for case with the
 * Web Platform Tests: {@code web-animations/interfaces/Animation/startTime.html}, {@code pending.html},
 * {@code ready.html}, and {@code timing-model/animations/setting-the-start-time-of-an-animation.html}. The cases that
 * need a null timeline are not here: a document's timeline is always active.
 */
public class AnimationPendingWptTest {

    private static final double SEC = 1000;

    private long now = 1_000_000_000L;
    private final UIDocument document = new UIDocument();
    private UIElement div;

    @Before
    public void lay() {
        document.timeline().virtualClock(() -> now);
        div = new UIElement();
        document.append(div);
        frame(0);
    }

    private void frame(long millis) {
        now += millis * 1_000_000L;
        document.frame(millis / 1000f, 300f, 200f);
    }

    private double timelineNow() {
        return document.timeline().nanos() / 1e6;
    }

    private Animation animate(double ms) {
        return div.animate(List.of(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(ms));
    }

    private Animation idle(double ms) {
        return new Animation(new KeyframeEffect(div, List.of(), EffectTiming.of(ms)), AnimationTimeline.AUTO);
    }

    private static boolean done(CompletionStage<Animation> stage) {
        return stage.toCompletableFuture().isDone();
    }

    // ── startTime.html ──

    @Test
    public void startTimeOfANewlyCreatedIdleAnimationIsUnresolved() {
        assertNull(idle(100 * SEC).startTime());
    }

    @Test
    public void startTimeOfAPlayPendingAnimationIsUnresolved() {
        Animation animation = idle(100 * SEC);
        animation.play();
        assertNull(animation.startTime());
    }

    @Test
    public void startTimeOfAPausePendingAnimationIsUnresolved() {
        Animation animation = idle(100 * SEC);
        animation.pause();
        assertNull(animation.startTime());
    }

    @Test
    public void startTimeOfAPlayPendingAnimationCreatedByAnimateIsUnresolved() {
        assertNull(animate(100 * SEC).startTime());
    }

    @Test
    public void startTimeIsResolvedWhenRunning() {
        Animation animation = animate(100 * SEC);
        frame(16);
        assertTrue(done(animation.ready()));
        assertTrue(animation.startTime() >= 0);
    }

    @Test
    public void startTimeAndCurrentTimeAreUnresolvedWhenCancelled() {
        Animation animation = animate(100 * SEC);
        animation.cancel();
        assertNull(animation.startTime());
        assertNull(animation.currentTime());
    }

    // ── pending.html ──

    @Test
    public void pendingIsTrueThenFalseWhenInitiallyPlayed() {
        Animation animation = animate(100 * SEC);
        assertTrue(animation.pending());
        frame(16);
        assertFalse(animation.pending());
    }

    @Test
    public void pendingIsTrueThenFalseWhenPaused() {
        Animation animation = animate(100 * SEC);
        animation.pause();
        assertTrue(animation.pending());
        frame(16);
        assertFalse(animation.pending());
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
    }

    // ── ready.html ──

    @Test
    public void aNewReadyPromiseIsCreatedWhenPlayOrPauseIsCalled() {
        Animation animation = animate(100 * SEC);
        CompletionStage<Animation> original = animation.ready();
        frame(16);
        assertTrue(done(original));
        assertSame("the same object when playing completes", original, animation.ready());
        animation.pause();
        assertNotSame("a new one when pausing", original, animation.ready());
        CompletionStage<Animation> pausing = animation.ready();
        frame(16);
        assertTrue(done(pausing));
        animation.play();
        assertNotSame("a new one when playing", pausing, animation.ready());
    }

    @Test
    public void redundantPlaysDoNotMakeNewReadyPromises() {
        Animation animation = animate(100 * SEC);
        frame(16);
        CompletionStage<Animation> before = animation.ready();
        animation.play();
        assertSame(before, animation.ready());
    }

    @Test
    public void theReadyPromiseIsFulfilledWithItsAnimation() {
        Animation animation = animate(100 * SEC);
        frame(16);
        assertSame(animation, animation.ready().toCompletableFuture().join());
    }

    @Test
    public void cancellingRejectsAPendingReadyPromise() {
        Animation animation = animate(100 * SEC);
        CompletableFuture<Animation> ready = animation.ready().toCompletableFuture();
        animation.cancel();
        assertTrue(ready.isCompletedExceptionally());
        assertTrue("a new one, already resolved", done(animation.ready()));
    }

    // ── setting-the-start-time-of-an-animation.html ──

    @Test
    public void settingTheStartTimeClearsTheHoldTime() {
        Animation animation = idle(100 * SEC);
        animation.currentTime(1000);
        assertEquals(1000, animation.currentTime(), 0.001);
        animation.startTime(timelineNow() - 2000);
        assertEquals(2000, animation.currentTime(), 0.001);
        assertEquals(Animation.PlayState.RUNNING, animation.playState());
    }

    @Test
    public void settingAnUnresolvedStartTimeSetsTheHoldTime() {
        Animation animation = idle(100 * SEC);
        animation.startTime(timelineNow() - 1000);
        assertEquals(Animation.PlayState.RUNNING, animation.playState());
        assertEquals(1000, animation.currentTime(), 0.001);
        animation.startTime(null);
        assertEquals(1000, animation.currentTime(), 0.001);
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
    }

    @Test
    public void settingTheStartTimeResolvesAPendingReadyPromise() {
        Animation animation = idle(100 * SEC);
        animation.play();
        assertTrue(animation.pending());
        assertEquals(Animation.PlayState.RUNNING, animation.playState());
        animation.startTime(timelineNow());
        assertTrue(done(animation.ready()));
    }

    @Test
    public void settingTheStartTimeResolvesAPendingPauseTask() {
        Animation animation = idle(100 * SEC);
        animation.startTime(timelineNow());
        animation.pause();
        assertTrue(animation.pending());
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
        animation.startTime(null);
        assertTrue(done(animation.ready()));
    }

    @Test
    public void anUnresolvedStartTimeOnAPlayPendingAnimationMakesItPaused() {
        Animation animation = idle(100 * SEC);
        animation.play();
        assertTrue(animation.pending());
        assertNull(animation.startTime());
        animation.startTime(null);
        assertFalse(animation.pending());
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
    }

    @Test
    public void settingTheStartTimeUpdatesTheFinishedState() {
        Animation animation = idle(100 * SEC);
        animation.startTime(timelineNow() - 110 * SEC);
        assertEquals(Animation.PlayState.FINISHED, animation.playState());
        assertTrue(animation.currentTime() > 100 * SEC);
    }

    @Test
    public void settingTheStartTimeOfAPlayPendingAnimationAppliesAPendingPlaybackRate() {
        Animation animation = animate(100 * SEC);
        assertTrue(animation.pending());
        animation.updatePlaybackRate(2);
        assertEquals(1, animation.playbackRate(), 0);
        assertTrue(animation.pending());
        animation.startTime(timelineNow() - 25 * SEC);
        assertEquals(2, animation.playbackRate(), 0);
        assertFalse(animation.pending());
        assertEquals(timelineNow() - 25 * SEC, animation.startTime(), 0.001);
        assertEquals(50 * SEC, animation.currentTime(), 0.001);
    }

    @Test
    public void settingTheStartTimeOfAPlayingAnimationAppliesAPendingPlaybackRate() {
        Animation animation = animate(100 * SEC);
        frame(16);
        assertFalse(animation.pending());
        animation.updatePlaybackRate(2);
        assertEquals(1, animation.playbackRate(), 0);
        assertTrue(animation.pending());
        animation.startTime(timelineNow() - 25 * SEC);
        assertEquals(2, animation.playbackRate(), 0);
        assertFalse(animation.pending());
        assertEquals(50 * SEC, animation.currentTime(), 0.01);
    }

    @Test
    public void settingTheStartTimeOnARunningAnimationUpdatesThePlayState() {
        Animation animation = animate(100 * SEC);
        frame(16);
        animation.startTime(-200 * SEC);
        assertEquals(Animation.PlayState.FINISHED, animation.playState());
        assertEquals(timelineNow() + 200 * SEC, animation.currentTime(), 0.01);
    }

    // ── a pending play starts at the frame that shows it ──

    @Test
    public void aPlayResumedFromAHoldStartsWhereItWasHeld() {
        Animation animation = animate(100 * SEC);
        frame(16);
        frame(500);
        animation.pause();
        frame(16);
        double held = animation.currentTime();
        frame(1000);
        animation.play();
        assertEquals("held while play-pending", held, animation.currentTime(), 0.001);
        frame(16);
        assertEquals("and runs on from there", held, animation.currentTime(), 0.001);
        frame(100);
        assertEquals(held + 100, animation.currentTime(), 0.001);
    }
}
