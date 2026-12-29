package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class Clamping001 extends WaapiPage {

    Clamping001() {
        super("web-animations/animation-model/animation-types/clamping-001.tentative.html");
        test("opacity should not clamp number keyframe values", () -> {
            halfway("-0.5", "2");
        });
        test("opacity should not clamp percentage keyframe values", () -> {
            halfway("-50%", "200%");
        });
    }

    private void halfway(String from, String to) {
        UIElement element = createDiv();
        Animation animation = element.animate(Keyframe.indexed().values("opacity", from, to).build(),
                EffectTiming.of(1000).easing("steps(1, jump-both)"));
        animation.startTime(timelineTime());
        animation.currentTime(500);
        frame(0);
        assertEquals(0.75f, element.computedStyle().get(StylePropertyRegistry.OPACITY), 1e-4f);
    }
}
