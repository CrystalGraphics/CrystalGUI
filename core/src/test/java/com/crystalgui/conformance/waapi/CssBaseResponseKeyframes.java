package com.crystalgui.conformance.waapi;

import java.util.List;

import com.crystalgraphics.easing.CgStepsEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-base-response-004.html}. */
final class CssBaseResponseKeyframes extends CssPage {

    CssBaseResponseKeyframes() {
        super("css/css-animations/animation-base-response-004.html",
                "#target1 { font-size: 10px; height: 1em }");
        css("Base is responsive to font-affecting appearing via setKeyframes", () -> {
            UIElement target = addDiv();
            target.setId("target1");
            styleOf(target, "height");
            Animation animation = target.animate(List.of(
                    Keyframe.at(0).set("height", "50px"),
                    Keyframe.at(1).set("height", "100px")),
                    EffectTiming.of(1000000).delay(-500000).easing(CgEasings.steps(2, CgStepsEasing.Jump.END)));
            assertStyle(target, "height", "75px");
            ((KeyframeEffect) animation.effect()).keyframes(List.of(
                    Keyframe.at(0).set("font-size", "10px"),
                    Keyframe.at(1).set("font-size", "20px")));
            assertStyle(target, "height", "15px");
        });
    }
}
