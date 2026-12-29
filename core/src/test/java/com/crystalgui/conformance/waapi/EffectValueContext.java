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

final class EffectValueContext extends WaapiPage {

    EffectValueContext() {
        super("web-animations/animation-model/keyframe-effects/effect-value-context.html");
        test("Effect values reflect changes to font-size on element", () -> {
            UIElement div = createDiv();
            inline(div, "font-size", "10px");
            Animation animation = play(div, EffectTiming.of(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.currentTime(500);
            assertStyle(div, "margin-left", "150px");
            inline(div, "font-size", "20px");
            assertStyle(div, "margin-left", "300px");
        });
        test("Effect values reflect changes to font-size on parent element", () -> {
            UIElement parent = createDiv();
            UIElement div = createDiv();
            parent.append(div);
            inline(parent, "font-size", "10px");
            Animation animation = play(div, EffectTiming.of(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.currentTime(500);
            assertStyle(div, "margin-left", "150px");
            inline(parent, "font-size", "20px");
            assertStyle(div, "margin-left", "300px");
        });
        test("Effect values reflect changes to font-size when computed style is not immediately flushed", () -> {
            UIElement parent = createDiv();
            UIElement div = createDiv();
            parent.append(div);
            inline(parent, "font-size", "10px");
            Animation animation = play(div, EffectTiming.of(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.pause();
            animation.currentTime(500);
            inline(parent, "font-size", "20px");
            ready(animation);
            assertStyle(div, "margin-left", "300px");
        });
        test("Effect values reflect changes to font-size from reparenting", () -> {
            UIElement ten = createDiv();
            inline(ten, "font-size", "10px");
            UIElement twenty = createDiv();
            inline(twenty, "font-size", "20px");
            UIElement div = createDiv();
            document.remove(div);
            Animation animation = play(div, EffectTiming.of(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.pause();
            frame(16);
            animation.currentTime(500);
            ten.append(div);
            assertStyle(div, "margin-left", "150px");
            ten.remove(div);
            twenty.append(div);
            assertStyle(div, "margin-left", "300px");
        });
        test("Effect values reflect changes to target element", () -> {
            UIElement a = createDiv();
            inline(a, "font-size", "10px");
            UIElement b = createDiv();
            inline(b, "font-size", "20px");
            Animation animation = play(a, EffectTiming.of(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.currentTime(500);
            assertStyle(a, "margin-left", "150px");
            effect(animation).target(b);
            assertStyle(b, "margin-left", "300px");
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
