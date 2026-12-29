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

final class EffectValueContextFilling extends WaapiPage {

    EffectValueContextFilling() {
        super("web-animations/animation-model/keyframe-effects/effect-value-context-filling.html");
        test("Filling effect values reflect changes to font-size on element", () -> {
            UIElement div = createDiv();
            inline(div, "font-size", "10px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.finish();
            assertStyle(div, "margin-left", "200px");
            inline(div, "font-size", "20px");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to font-size on parent element", () -> {
            UIElement parent = createDiv();
            UIElement div = createDiv();
            parent.append(div);
            inline(parent, "font-size", "10px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "10em"), kf("margin-left", "20em"));
            animation.finish();
            assertStyle(div, "margin-left", "200px");
            inline(parent, "font-size", "20px");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to variables on element", () -> {
            UIElement div = createDiv();
            inline(div, "--target", "100px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "0px"), kf("margin-left", "var(--target)"));
            animation.finish();
            assertStyle(div, "margin-left", "100px");
            inline(div, "--target", "200px");
            assertStyle(div, "margin-left", "200px");
        });
        test("Filling effect values reflect changes to variables on parent element", () -> {
            UIElement parent = createDiv();
            UIElement div = createDiv();
            parent.append(div);
            inline(parent, "--target", "10em");
            inline(parent, "font-size", "10px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "0px"), kf("margin-left", "calc(var(--target) * 2)"));
            animation.finish();
            assertStyle(div, "margin-left", "200px");
            inline(parent, "--target", "20em");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to the animation's keyframes", () -> {
            UIElement div = createDiv();
            Animation animation = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px"));
            animation.finish();
            assertStyle(div, "margin-left", "200px");
            effect(animation).keyframes(List.of(kf("margin-left", "100px"), kf("margin-left", "300px")));
            assertStyle(div, "margin-left", "300px");
        });
        test("Filling effect values reflect changes to the animation's composite mode", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "100px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px"));
            animation.finish();
            assertStyle(div, "margin-left", "200px");
            effect(animation).composite(Composite.ADD);
            assertStyle(div, "margin-left", "300px");
        });
        test("Filling effect values reflect changes to the animation's iteration composite mode", () -> {
            UIElement div = createDiv();
            Animation animation = play(div, forwards(1000).iterations(2), kf("margin-left", "0px"), kf("margin-left", "100px"));
            animation.finish();
            assertStyle(div, "margin-left", "100px");
            effect(animation).iterationComposite(Composite.ACCUMULATE);
            assertStyle(div, "margin-left", "200px");
        });
        test("Filling effect values reflect changes to the base value when using additive animation", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "100px");
            Animation animation = div.animate(new KeyframeEffect(div, List.of(kf("margin-left", "100px"), kf("margin-left", "200px")), forwards(1000)));
            effect(animation).composite(Composite.ADD);
            animation.finish();
            assertStyle(div, "margin-left", "300px");
            inline(div, "margin-left", "200px");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to the base value when using additive animation on a single keyframe", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "100px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px", "composite", "add"));
            animation.finish();
            assertStyle(div, "margin-left", "300px");
            inline(div, "margin-left", "200px");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to the base value when using the fill value is an implicit keyframe", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "0px");
            Animation animation = play(div, forwards(1000), kf("margin-left", "100px", "offset", "0"));
            animation.finish();
            assertStyle(div, "margin-left", "0px");
            inline(div, "margin-left", "200px");
            assertStyle(div, "margin-left", "200px");
        });
        test("Filling effect values reflect changes to the base value via a parent element", () -> {
            UIElement parent = createDiv();
            UIElement div = createDiv();
            parent.append(div);
            inline(parent, "font-size", "10px");
            inline(div, "margin-left", "10em");
            Animation animation = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px"));
            effect(animation).composite(Composite.ADD);
            animation.finish();
            assertStyle(div, "margin-left", "300px");
            inline(parent, "font-size", "20px");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to underlying animations", () -> {
            UIElement div = createDiv();
            Animation a = play(div, forwards(2000).easing("step-end"), kf("margin-left", "0px"), kf("margin-left", "100px"));
            Animation b = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px"));
            effect(b).composite(Composite.ADD);
            b.finish();
            assertStyle(div, "margin-left", "200px");
            a.finish();
            assertStyle(div, "margin-left", "300px");
        });
        test("Filling effect values reflect changes to underlying animations via a a parent element", () -> {
            UIElement parent = createDiv();
            UIElement div = createDiv();
            parent.append(div);
            inline(parent, "font-size", "10px");
            Animation a = play(div, forwards(2000).easing("step-start"), kf("margin-left", "0px"), kf("margin-left", "10em"));
            Animation b = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px"));
            effect(b).composite(Composite.ADD);
            b.finish();
            assertStyle(div, "margin-left", "300px");
            inline(parent, "font-size", "20px");
            assertStyle(div, "margin-left", "400px");
        });
        test("Filling effect values reflect changes to underlying animations made by directly changing the keyframes", () -> {
            UIElement div = createDiv();
            Animation a = play(div, forwards(2000), kf("margin-left", "0px"), kf("margin-left", "0px"));
            Animation b = play(div, forwards(1000), kf("margin-left", "100px"), kf("margin-left", "200px"));
            effect(b).composite(Composite.ADD);
            b.finish();
            assertStyle(div, "margin-left", "200px");
            effect(a).keyframes(List.of(kf("margin-left", "100px"), kf("margin-left", "100px")));
            assertStyle(div, "margin-left", "300px");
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
