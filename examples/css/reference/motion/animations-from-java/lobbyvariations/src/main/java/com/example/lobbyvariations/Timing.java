package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;
import java.util.List;

/** The page's lines on starting animations together, a property at a time and made before they play, compiled so that they stay true. */
final class Timing {

    private Timing() {
    }

    static void inStep(Animation ring, Animation glow) {
        ring.ready().thenRun(() -> glow.startTime(ring.startTime()));
    }

    static List<Keyframe> pop() {
        List<Keyframe> pop = Keyframe.indexed()
                .values("opacity", "1", "1", "0")
                .values("transform", "translateY(0px)", "translateY(-18px)")
                .build();
        return pop;
    }

    static Animation madeFirst(UIText count) {
        Animation flash = new Animation(
                new KeyframeEffect(count, Arrays.asList(Keyframe.at(0).set("color", "#ffd60a")), EffectTiming.of(900)),
                AnimationTimeline.AUTO);
        flash.play();
        return flash;
    }
}
