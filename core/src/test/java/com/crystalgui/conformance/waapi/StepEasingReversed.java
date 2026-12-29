package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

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

final class StepEasingReversed extends WaapiPage {

    StepEasingReversed() {
        super("web-animations/animation-model/keyframe-effects/effect-value-step-easing-reversed-direction.html");
        test("Reversed step-start easing on a keyframe uses the left limit in the after phase", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH).direction(EffectTiming.Direction.REVERSE), kf("easing", "steps(1, start)", "opacity", "0"), kf("opacity", "1"));
            anim.currentTime(1001);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("Reversed step-end easing on a keyframe uses the right limit in the before phase", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH).direction(EffectTiming.Direction.REVERSE), kf("easing", "steps(1, end)", "opacity", "0"), kf("opacity", "1"));
            anim.currentTime(-1);
            assertEquals(1, opacity(div), 1e-6);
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
