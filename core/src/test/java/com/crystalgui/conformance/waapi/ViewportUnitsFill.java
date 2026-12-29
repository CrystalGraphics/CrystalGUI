package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class ViewportUnitsFill extends WaapiPage {

    ViewportUnitsFill() {
        super("web-animations/responsive/fill-forwards-viewport-units.html");
        test("fill: forwards with viewport units updates on viewport resize", () -> {
            viewport = 200;
            UIElement target = createDiv();
            inline(target, "width", "0px");
            inline(target, "height", "100px");
            frame(0);
            Animation anim = target.animate(Keyframe.indexed().values("width", "10vw", "50vw").build(),
                    EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(1000);
            finished(anim);
            assertWidth(target, 200, 100);
            assertWidth(target, 400, 200);
            assertWidth(target, 600, 300);
        });
    }

    private void assertWidth(UIElement target, float viewportWidth, float expected) {
        viewport = viewportWidth;
        frames(3);
        assertEquals(expected, target.box().width(), 1f);
    }
}
