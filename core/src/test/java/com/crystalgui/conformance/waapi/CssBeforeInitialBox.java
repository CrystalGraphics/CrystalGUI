package com.crystalgui.conformance.waapi;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-before-initial-box-construction-001.html}. */
final class CssBeforeInitialBox extends CssPage {

    CssBeforeInitialBox() {
        super("css/css-animations/animation-before-initial-box-construction-001.html",
                "");
        css("animations started before initial-containing-block creation properly function", () -> {
            UIElement span = addDiv();
            Animation anim = span.animate(List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")),
                    EffectTiming.of(300));
            frame(16);
            frame(400);
            finished(anim);
            assertStyle(span, "opacity", "1");
        });
    }
}
