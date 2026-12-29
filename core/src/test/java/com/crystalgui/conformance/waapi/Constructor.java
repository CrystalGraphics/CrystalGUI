package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;

final class Constructor extends WaapiPage {

    Constructor() {
        super("web-animations/interfaces/Animation/constructor.html");
        test("Animation can be constructed with non-null effect and null timeline", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("opacity", "0"),
                    Keyframe.at(1).set("opacity", "1")), EffectTiming.auto());
            Animation animation = new Animation(effect, AnimationTimeline.parse("none"));
            assertSame(effect, animation.effect());
            assertEquals(AnimationTimeline.parse("none"), animation.timeline());
            assertEquals(PlayState.IDLE, animation.playState());
        });
        test("Animation can be constructed with non-null effect and non-null timeline", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("opacity", "0"),
                    Keyframe.at(1).set("opacity", "1")), EffectTiming.auto());
            Animation animation = new Animation(effect, AnimationTimeline.AUTO);
            assertSame(effect, animation.effect());
            assertEquals(AnimationTimeline.AUTO, animation.timeline());
            assertEquals(PlayState.IDLE, animation.playState());
        });
        test("Animation can be constructed with non-null effect and no timeline parameter", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("opacity", "0"),
                    Keyframe.at(1).set("opacity", "1")), EffectTiming.auto());
            Animation animation = new Animation(effect);
            assertSame(effect, animation.effect());
            assertEquals(AnimationTimeline.AUTO, animation.timeline());
            assertEquals(PlayState.IDLE, animation.playState());
        });
        test("Animation constructed by an effect with null target runs normally", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("left", "10px"),
                    Keyframe.at(1).set("left", "20px")), EffectTiming.of(10000).fill(EffectTiming.Fill.FORWARDS));
            Animation anim = new Animation(effect, AnimationTimeline.AUTO);
            anim.pause();
            assertEquals(0.0, effect.computedTiming().progress(), 0.001);
            anim.currentTime(anim.currentTime() + 5000);
            assertEquals(0.5, effect.computedTiming().progress(), 0.001);
            anim.finish();
            assertEquals(1.0, effect.computedTiming().progress(), 0.001);
        });
        test("Animation created with an affect associated with another animation.", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("opacity", "0"),
                    Keyframe.at(1).set("opacity", "1")), EffectTiming.of(10000));
            Animation first = new Animation(effect);
            first.play();
            Animation second = new Animation(effect);
            second.play();
            assertNull(first.effect());
            assertEquals(PlayState.FINISHED, first.playState());
        });
        leaveOut("Animation can be constructed with null effect and null timeline");
        leaveOut("Animation can be constructed with null effect and non-null timeline");
        leaveOut("Animation can be constructed with null effect and no timeline parameter");
        leaveOut("Animation constructed with a keyframe that target element is in iframe");
    }
}
