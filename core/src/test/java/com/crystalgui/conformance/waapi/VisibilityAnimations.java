package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class VisibilityAnimations extends WaapiPage {

    VisibilityAnimations() {
        super("web-animations/animation-model/animation-types/visibility.html");
        test("Visibility clamping behavior", () -> {
            UIElement div = createDiv();
            Animation anim = div.animate(Keyframe.indexed().values("visibility", "hidden", "visible").build(),
                    EffectTiming.of(100 * SEC).fill(EffectTiming.Fill.BOTH));
            anim.currentTime(0.0);
            frame(0);
            assertStyle(div, "visibility", "hidden");
            anim.currentTime(10 * SEC + 1);
            frame(0);
            assertStyle(div, "visibility", "visible");
            anim.finish();
            frame(0);
            assertStyle(div, "visibility", "visible");
        });
        test("Visibility clamping behavior with an easing that has a negative component", () -> {
            UIElement div = createDiv();
            Animation anim = div.animate(Keyframe.indexed().values("visibility", "hidden", "visible").build(),
                    EffectTiming.of(100 * SEC).fill(EffectTiming.Fill.BOTH).easing("cubic-bezier(0.25, -0.6, 0, 0.5)"));
            anim.currentTime(0.0);
            frame(0);
            assertStyle(div, "visibility", "hidden");
            anim.currentTime(10 * SEC + 1);
            frame(0);
            assertStyle(div, "visibility", "hidden");
            anim.currentTime(60 * SEC);
            frame(0);
            assertStyle(div, "visibility", "visible");
        });
    }
}
