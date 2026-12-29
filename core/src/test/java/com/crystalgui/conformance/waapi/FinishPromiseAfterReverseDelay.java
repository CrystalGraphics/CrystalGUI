package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertTrue;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;

final class FinishPromiseAfterReverseDelay extends WaapiPage {

    FinishPromiseAfterReverseDelay() {
        super("web-animations/timing-model/animations/finish-promise-after-reverse-delay.html");
        test("Finish notification steps run when reversing during positive delay", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(1000).delay(50),
                    Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1"));
            ready(animation);
            animation.currentTime(100);
            animation.reverse();
            CompletionStage<Animation> finished = animation.finished();
            frames(20);
            assertTrue(done(finished));
            assertTime(0, animation.currentTime());
        });
    }
}
