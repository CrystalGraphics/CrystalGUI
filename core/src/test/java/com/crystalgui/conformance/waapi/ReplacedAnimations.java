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

final class ReplacedAnimations extends WaapiPage {

    ReplacedAnimations() {
        super("web-animations/animation-model/keyframe-effects/effect-value-replaced-animations.html");
        test("Removed animations do not contribute to animated style", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            Animation a = play(div, forwards(1), kf("opacity", "0.2"));
            Animation b = play(div, forwards(1), kf("opacity", "0.3"));
            finished(a);
            assertEquals(Animation.ReplaceState.REMOVED, a.replaceState());
            assertEquals(Animation.ReplaceState.ACTIVE, b.replaceState());
            b.cancel();
            assertEquals(0.1, opacity(div), 0.0001);
        });
        test("Removed animations do not contribute to the effect stack", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            Animation a = play(div, forwards(1), kf("opacity", "0.2"));
            Animation b = play(div, forwards(1), kf("opacity", "0.3", "composite", "add"));
            finished(a);
            assertEquals(Animation.ReplaceState.REMOVED, a.replaceState());
            assertEquals(Animation.ReplaceState.ACTIVE, b.replaceState());
            assertEquals(0.4, opacity(div), 0.0001);
        });
        test("Persisted animations contribute to animated style", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            Animation a = play(div, forwards(1), kf("opacity", "0.2"));
            Animation b = play(div, forwards(1), kf("opacity", "0.3"));
            finished(a);
            a.persist();
            b.cancel();
            assertEquals(0.2, opacity(div), 0.0001);
        });
        test("Persisted animations contribute to the effect stack", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            Animation a = play(div, forwards(1), kf("opacity", "0.2"));
            Animation b = play(div, forwards(1), kf("opacity", "0.3", "composite", "add"));
            finished(a);
            assertEquals(0.4, opacity(div), 0.0001);
            a.persist();
            assertEquals(0.5, opacity(div), 0.0001);
        });
        test("Animations persisted before they would be removed contribute to the effect stack", () -> {
            UIElement div = createDiv();
            inline(div, "opacity", "0.1");
            Animation a = play(div, forwards(1), kf("opacity", "0.2"));
            a.persist();
            Animation b = play(div, forwards(1), kf("opacity", "0.3", "composite", "add"));
            finished(a);
            assertEquals(0.5, opacity(div), 0.0001);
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
