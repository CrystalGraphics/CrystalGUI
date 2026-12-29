package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class StartTimes extends WaapiPage {

    StartTimes() {
        super("web-animations/timing-model/animations/invalidating-animation-before-start-time-synced.html");
        test("Animation invalidated before startTime is set doesn't affect startTime", () -> {
            UIElement one = createDiv(), two = createDiv();
            Animation first = move(one, "translateX(400px)"), second = move(two, "translateX(400px)");
            frame(100);
            inline(one, "transform", "translateY(-1px)");
            move(createDiv(), "rotateZ(90deg)");
            ready(first);
            ready(second);
            assertNotEquals(0.0, first.startTime(), 0.0);
            assertEquals(first.startTime(), second.startTime(), 0.0);
        });
    }

    private static Animation move(UIElement target, String transform) {
        return target.animate(List.of(Keyframe.at(1).set("transform", transform)), EffectTiming.of(10 * SEC));
    }
}
