package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

final class KeyframeEffectIterationComposite extends WaapiPage {

    KeyframeEffectIterationComposite() {
        super("web-animations/interfaces/KeyframeEffect/iterationComposite.html");
        test("iterationComposite can be updated while an animation is in progress", () -> {
            UIElement div = createDiv();
            frame(0);
            Animation animation = animate(div, EffectTiming.of(100 * SEC).iterations(10), Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "10px"));
            effect(animation).iterationComposite(Composite.ACCUMULATE);
            animation.pause();
            animation.currentTime(250 * SEC);
            frame(0);
            assertStyle(div, "margin-left", "25px");
            effect(animation).iterationComposite(Composite.REPLACE);
            frame(0);
            assertStyle(div, "margin-left", "5px");
            effect(animation).iterationComposite(Composite.ACCUMULATE);
            frame(0);
            assertStyle(div, "margin-left", "25px");
        });
    }

    private static KeyframeEffect effect(Animation animation) {
        return (KeyframeEffect) animation.effect();
    }
}
