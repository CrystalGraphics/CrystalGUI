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

final class BackgroundShorthand extends WaapiPage {

    BackgroundShorthand() {
        super("web-animations/animation-model/keyframe-effects/background-shorthand.html");
        test("Shorthand properties expand to longhand counterparts in computed keyframes.", () -> {
            UIElement div = createDiv();
            inline(div, "background-position-x", "10px");
            Animation animation = play(div, EffectTiming.of(1000), kf("background", "red"), kf("background-position-y", "10px", "background", "blue"));
            animation.currentTime(-100);
            at(div, "background-position-x", "10px");
            at(div, "background-position-y", "0%");
            animation.currentTime(0);
            at(div, "background-position-x", "0%");
            at(div, "background-position-y", "0%");
            animation.currentTime(200);
            at(div, "background-position-x", "0%");
            at(div, "background-position-y", "calc(0% + 2px)");
            animation.currentTime(500);
            at(div, "background-position-x", "0%");
            at(div, "background-position-y", "calc(0% + 5px)");
            animation.currentTime(800);
            at(div, "background-position-x", "0%");
            at(div, "background-position-y", "calc(0% + 8px)");
            animation.currentTime(1100);
            at(div, "background-position-x", "10px");
            at(div, "background-position-y", "0%");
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

    /** As {@link #assertStyle}, with a property nothing set read as its initial value. */
    private void at(UIElement element, String property, String css) {
        UIElement reference = createDiv();
        inline(reference, property, css);
        frame(0);
        assertEquals(String.valueOf((Object) reference.computedStyle().get(StylePropertyRegistry.byName(property))),
                String.valueOf((Object) element.computedStyle().get(StylePropertyRegistry.byName(property))));
    }
}
