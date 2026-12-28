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

final class CancelingAnAnimation extends WaapiPage {

    CancelingAnAnimation() {
        super("web-animations/timing-model/animations/canceling-an-animation.html");
        test("Canceling an animation should cause its start time and hold time to be unresolved", () -> {
            Animation animation = hundred();
            animation.cancel();
            assertNull(animation.startTime());
            assertNull(animation.currentTime());
        });
        test("A play-pending ready promise should be rejected when the animation is canceled", () -> {
            Animation animation = hundred();
            CompletionStage<Animation> ready = animation.ready();
            animation.cancel();
            assertAborted(ready);
        });
        test("A pause-pending ready promise should be rejected when the animation is canceled", () -> {
            Animation animation = hundred();
            ready(animation);
            animation.pause();
            CompletionStage<Animation> ready = animation.ready();
            animation.cancel();
            assertAborted(ready);
        });
        test("When an animation is canceled, it should create a resolved Promise", () -> {
            Animation animation = animate(createDiv(), EffectTiming.auto());
            animation.cancel();
            assertTrue(done(animation.ready()));
        });
        test("The ready promise should be replaced when the animation is canceled", () -> {
            Animation animation = animate(createDiv(), EffectTiming.auto());
            CompletionStage<Animation> ready = animation.ready();
            animation.cancel();
            assertNotSame(ready, animation.ready());
            assertAborted(ready);
        });
        test("The finished promise should NOT be rejected if the animation is already idle", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(1000));
            assertEquals(PlayState.IDLE, animation.playState());
            CompletionStage<Animation> finished = animation.finished();
            animation.cancel();
            frames(3);
            assertFalse(finished.toCompletableFuture().isDone());
        });
        test("The cancel event should NOT be fired if the animation is already idle", () -> {
            Animation animation = idle(createDiv(), EffectTiming.of(1000));
            assertEquals(PlayState.IDLE, animation.playState());
            CompletionStage<Animation> finished = animation.finished();
            animation.cancel();
            frames(3);
            assertSame(finished, animation.finished());
        });
        test("Canceling an animation should fire cancel event on orphaned element", () -> {
            UIElement div = createDiv();
            Animation animation = animate(div, 100 * SEC);
            document.remove(div);
            CompletionStage<Animation> finished = animation.finished();
            frame(16);
            animation.cancel();
            frame(16);
            assertAborted(finished);
        });
    }

    /** {@code createDiv(t).animate(null, 100 * MS_PER_SEC)}. */
    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
