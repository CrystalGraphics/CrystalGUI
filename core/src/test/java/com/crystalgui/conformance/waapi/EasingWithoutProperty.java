package com.crystalgui.conformance.waapi;

import java.util.List;
import java.util.Locale;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class EasingWithoutProperty extends WaapiPage {

    EasingWithoutProperty() {
        super("web-animations/animation-model/keyframe-effects/effect-value-easing-on-keyframe-without-property.html");
        test("An easing on a keyframe with no value for the target property is not applied", () -> {
            UIElement div = createDiv();
            inline(div, "width", "100px");
            Animation anim = play(div, EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH), kf("easing", "steps(2, start)"), kf("width", "200px"));
            anim.pause();
            anim.currentTime(0);
            assertStyle(div, "width", "100px");
            anim.currentTime(250);
            assertStyle(div, "width", "125px");
            anim.currentTime(500);
            assertStyle(div, "width", "150px");
            anim.currentTime(750);
            assertStyle(div, "width", "175px");
        });
        test("Control: the same easing on a keyframe that does specify the property is applied", () -> {
            UIElement div = createDiv();
            inline(div, "width", "100px");
            Animation anim = play(div, EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH), kf("width", "100px", "easing", "steps(2, start)"), kf("width", "200px"));
            anim.pause();
            anim.currentTime(0);
            assertStyle(div, "width", "150px");
            anim.currentTime(250);
            assertStyle(div, "width", "150px");
            anim.currentTime(499);
            assertStyle(div, "width", "150px");
            anim.currentTime(500);
            assertStyle(div, "width", "200px");
        });
    }

    private static Keyframe kf(String... pairs) {
        Keyframe out = Keyframe.of();
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i].equals("easing")) out.easing(pairs[i + 1]);
            else if (pairs[i].equals("offset")) out.offset(Double.parseDouble(pairs[i + 1]));
            else if (pairs[i].equals("composite")) out.composite(Composite.valueOf(pairs[i + 1].toUpperCase(Locale.ROOT)));
            else out.set(pairs[i], pairs[i + 1]);
        }
        return out;
    }

    private static Animation play(UIElement element, EffectTiming timing, Keyframe... keyframes) {
        return element.animate(List.of(keyframes), timing);
    }

    private static KeyframeEffect effect(Animation animation) {
        return (KeyframeEffect) animation.effect();
    }

    private static EffectTiming forwards(double ms) {
        return EffectTiming.of(ms).fill(EffectTiming.Fill.FORWARDS);
    }

    private double opacity(UIElement element) {
        frame(0);
        return element.computedStyle().get(StylePropertyRegistry.OPACITY);
    }
}
