package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertThrows;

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

final class KeyframeExceptions extends WaapiPage {

    KeyframeExceptions() {
        super("web-animations/animation-model/keyframe-effects/keyframe-exceptions.html");
        test("Offsets must be loosely sorted", () -> {
            assertThrows(IllegalArgumentException.class, () -> createDiv().animate(List.of(Keyframe.at(0.6), Keyframe.at(0.4)), 0));
        });
        test("Offsets must be null or in the range [0,1]", () -> {
            assertThrows(IllegalArgumentException.class, () -> createDiv().animate(List.of(Keyframe.at(-1)), 0));
        });
        leaveOut("Invalid offset");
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
