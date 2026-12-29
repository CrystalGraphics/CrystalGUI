package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

final class SettingTheTargetEffect extends WaapiPage {

    SettingTheTargetEffect() {
        super("web-animations/timing-model/animations/setting-the-target-effect-of-an-animation.html");
        test("If new effect is null and old effect is not null the animation becomes finish-pending", () -> {
            Animation anim = margin();
            assertTrue(anim.pending());
            CompletionStage<Animation> ready = anim.ready();
            anim.effect(null);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertTrue(anim.pending());
            frame(16);
            assertTrue(done(ready));
        });
        test("If animation has a pending pause task, reschedule that task to run as soon as animation is ready.", () -> {
            Animation anim = Animation.idle(createDiv());
            anim.pause();
            assertTrue(anim.pending());
            anim.effect(marginEffect());
            assertTrue(anim.pending());
            ready(anim);
            assertFalse(anim.pending());
            assertEquals(PlayState.PAUSED, anim.playState());
        });
        test("If animation has a pending play task, reschedule that task to run as soon as animation is ready to play new effect.", () -> {
            Animation anim = Animation.idle(createDiv());
            anim.play();
            assertTrue(anim.pending());
            anim.effect(marginEffect());
            assertTrue(anim.pending());
            ready(anim);
            assertFalse(anim.pending());
            assertEquals(PlayState.RUNNING, anim.playState());
        });
        test("The pending play task should be rescheduled even after temporarily setting the effect to null", () -> {
            Animation anim = margin();
            assertEquals(PlayState.RUNNING, anim.playState());
            assertTrue(anim.pending());
            KeyframeEffect original = (KeyframeEffect) anim.effect();
            CompletionStage<Animation> ready = anim.ready();
            anim.effect(null);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertTrue(anim.pending());
            anim.effect(original);
            assertEquals(PlayState.RUNNING, anim.playState());
            assertTrue(anim.pending());
            frame(16);
            assertTrue(done(ready));
            assertEquals(PlayState.RUNNING, anim.playState());
            assertFalse(anim.pending());
        });
        test("When setting the effect of an animation to the effect of an existing animation, the existing animation's target effect should be set to null.", () -> {
            Animation a = margin();
            Animation b = Animation.idle(createDiv());
            ready(a);
            b.effect((KeyframeEffect) a.effect());
            assertNull(a.effect());
            assertEquals(PlayState.FINISHED, a.playState());
        });
        test("After setting the target effect of animation to the target effect of an existing animation, the target effect's timing is updated to reflect the current time of the new animation.", () -> {
            Animation a = margin();
            Animation b = Animation.idle((UIElement) a.target());
            KeyframeEffect effect = (KeyframeEffect) a.effect();
            a.currentTime(50 * SEC);
            b.currentTime(20 * SEC);
            assertEquals(0.5, effect.computedTiming().progress(), 0.001);
            b.effect(effect);
            assertEquals(0.2, effect.computedTiming().progress(), 0.001);
        });
        test("Setting the target effect to null causes a pending playback rate to be applied", () -> {
            Animation anim = hundred();
            anim.updatePlaybackRate(2);
            assertEquals(1, anim.playbackRate(), 0);
            anim.effect(null);
            ready(anim);
            assertEquals(2, anim.playbackRate(), 0);
        });
    }

    private Animation margin() {
        return animate(createDiv(), EffectTiming.of(100 * SEC), Keyframe.at(0).set("margin-left", "0px"),
                Keyframe.at(1).set("margin-left", "100px"));
    }

    private KeyframeEffect marginEffect() {
        return new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("margin-left", "0px"),
                Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC));
    }

    private Animation hundred() {
        return animate(createDiv(), 100 * SEC);
    }
}
