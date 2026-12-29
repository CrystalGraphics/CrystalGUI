package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-none-to-display-block-while-running.tentative.html}. */
final class CssDisplayNoneReturns extends CssPage {

    CssDisplayNoneReturns() {
        super("css/css-animations/display-none-to-display-block-while-running.tentative.html",
                "#target { width: 100px; height: 100px }");
        css("An animation returning display to block displays the element while it is still running", () -> {
            UIElement target = addDiv();
            target.setId("target");
            frame(16);
            Animation anim = target.animate(List.of(
                    Keyframe.at(0).set("display", "none"),
                    Keyframe.at(0.3).set("display", "none"),
                    Keyframe.at(1).set("display", "block")),
                    EffectTiming.of(200).iterations(Double.POSITIVE_INFINITY));
            frame(16);
            frame(16);
            assertNull(target.box());
            for (int i = 0; i < 6; i++) frame(16);
            assertTrue(anim.currentTime() >= 60);
            assertNotNull(target.box());
        });
    }
}
