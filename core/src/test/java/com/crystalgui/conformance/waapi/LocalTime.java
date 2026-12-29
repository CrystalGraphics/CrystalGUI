package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNull;

import java.util.List;
import java.util.function.UnaryOperator;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.KeyframeEffect;

final class LocalTime extends WaapiPage {

    LocalTime() {
        super("web-animations/timing-model/animation-effects/local-time.html");
        test("Local time is current time for animation effects associated with an animation", () -> {
            Animation animation = timed(EffectTiming.of(10 * SEC));
            for (int seconds : new int[] {-1, 0, 5, 10, 20}) {
                animation.currentTime(seconds * SEC);
                assertTime(seconds * SEC, animation.effect().computedTiming().localTime());
            }
        });
        test("Local time is unresolved for animation effects not associated with an animation", () -> {
            assertNull(new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(10 * SEC)).computedTiming().localTime());
        });
    }

    private Animation timed(EffectTiming timing) {
        return animate(createDiv(), timing);
    }

    private static Double progress(Animation animation) {
        return animation.effect().computedTiming().progress();
    }

    private static Double iteration(Animation animation) {
        return animation.effect().computedTiming().currentIteration();
    }

    private static void update(Animation animation, UnaryOperator<EffectTiming> change) {
        animation.effect().updateTiming(change.apply(animation.effect().timing()));
    }
}
