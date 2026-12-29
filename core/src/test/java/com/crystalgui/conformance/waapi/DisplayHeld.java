package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class DisplayHeld extends WaapiPage {

    DisplayHeld() {
        super("web-animations/animation-model/animation-types/display.tentative.html");
        test("Display can be held by animation", () -> {
            UIElement div = createDiv();
            inline(div, "display", "none");
            Animation anim = div.animate(Keyframe.indexed().values("display", "block", "block").build(), EffectTiming.of(100 * SEC));
            anim.currentTime(0);
            frame(0);
            assertEquals("Display when progress = 0", "block", computed(div, "display").toLowerCase());
            anim.currentTime(10 * SEC + 1);
            frame(0);
            assertEquals("Display when progress > 0", "block", computed(div, "display").toLowerCase());
            anim.finish();
            frame(0);
            assertEquals("Display when progress = 1", "none", computed(div, "display").toLowerCase());
        });
    }
}
