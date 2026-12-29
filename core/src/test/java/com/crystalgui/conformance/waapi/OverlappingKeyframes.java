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

final class OverlappingKeyframes extends WaapiPage {

    OverlappingKeyframes() {
        super("web-animations/animation-model/keyframe-effects/effect-value-overlapping-keyframes.html");
        test("Overlapping keyframes at 0 and 1 use the appropriate value when the progress is outside the range [0, 1]", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, EffectTiming.of(1000).easing("cubic-bezier(0.5, -0.5, 0.5, 1.5)"), kf("offset", "0", "opacity", "0"), kf("offset", "0", "opacity", "0.1"), kf("offset", "0", "opacity", "0.2"), kf("offset", "1", "opacity", "0.8"), kf("offset", "1", "opacity", "0.9"), kf("offset", "1", "opacity", "1"));
            assertEquals(0.2, opacity(div), 0.0001);
            anim.currentTime(150);
            assertEquals(0, opacity(div), 0.0001);
            anim.currentTime(710);
            assertEquals(0.8, opacity(div), 0.01);
            anim.currentTime(850);
            assertEquals(1, opacity(div), 0.0001);
            anim.finish();
            assertEquals(1, opacity(div), 0.0001);
        });
        test("Overlapping keyframes between 0 and 1 use the appropriate value on each side of the overlap point", () -> {
            UIElement div = createDiv();
            Animation anim = play(div, EffectTiming.of(1000), kf("offset", "0", "opacity", "0"), kf("offset", "0.5", "opacity", "0.3"), kf("offset", "0.5", "opacity", "0.5"), kf("offset", "0.5", "opacity", "0.7"), kf("offset", "1", "opacity", "1"));
            anim.currentTime(250);
            assertEquals(0.15, opacity(div), 0.0001);
            anim.currentTime(500);
            assertEquals(0.7, opacity(div), 0.0001);
            anim.currentTime(750);
            assertEquals(0.85, opacity(div), 0.0001);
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
