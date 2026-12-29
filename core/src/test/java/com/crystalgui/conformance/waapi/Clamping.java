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

final class Clamping extends WaapiPage {

    Clamping() {
        super("web-animations/animation-model/combining-effects/clamping-001.tentative.html");
        test("1. opacity keyframes should not clamp before compositing, replace -1 + add 1 = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "-1", "-1").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "1", "1").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("2. opacity keyframes should not clamp before compositing, replace 1 + add -1 = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "1", "1").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "-1", "-1").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("3. opacity keyframes should not clamp before compositing, replace -2 + add 2 = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "-2", "-2").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "2", "2").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("4. opacity keyframes should not clamp before compositing, replace 2 + add -2 = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "2", "2").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "-2", "-2").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("5. opacity keyframes should not clamp before compositing, replace 2 + add -1 = 1", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "2", "2").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "-1", "-1").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(1, opacity(div), 1e-6);
        });
        test("6. opacity keyframes should not clamp before compositing, replace -1 + add 2 = 1", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "-1", "-1").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "2", "2").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(1, opacity(div), 1e-6);
        });
        test("7. opacity keyframes should not clamp before compositing, replace -100% + add 100% = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "-100%", "-100%").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "100%", "100%").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("8. opacity keyframes should not clamp before compositing, replace 100% + add -100% = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "100%", "100%").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "-100%", "-100%").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("9. opacity keyframes should not clamp before compositing, replace -200% + add 200% = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "-200%", "-200%").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "200%", "200%").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("10. opacity keyframes should not clamp before compositing, replace 200% + add -200% = 0", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "200%", "200%").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "-200%", "-200%").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(0, opacity(div), 1e-6);
        });
        test("11. opacity keyframes should not clamp before compositing, replace 200% + add -100% = 1", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "200%", "200%").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "-100%", "-100%").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
            assertEquals(1, opacity(div), 1e-6);
        });
        test("12. opacity keyframes should not clamp before compositing, replace -100% + add 200% = 1", () -> {
            UIElement div = createDiv();
            div.animate(Keyframe.indexed().values("opacity", "-100%", "-100%").build(), Double.POSITIVE_INFINITY);
            div.animate(Keyframe.indexed().values("opacity", "200%", "200%").composites(Composite.ADD).build(), Double.POSITIVE_INFINITY);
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
