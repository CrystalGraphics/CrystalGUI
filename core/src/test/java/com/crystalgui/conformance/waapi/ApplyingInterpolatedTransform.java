package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertArrayEquals;

import java.util.List;
import java.util.Locale;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.UIElement;

import org.joml.Matrix4f;

final class ApplyingInterpolatedTransform extends WaapiPage {

    ApplyingInterpolatedTransform() {
        super("web-animations/animation-model/combining-effects/applying-interpolated-transform.html");
        test("applying-interpolated-transform", () -> {
            List<Keyframe> first = List.of(kf("transform", "translateX(200px) rotate(360deg)"), kf("transform", "translateX(100%) scale(1)"));
            List<Keyframe> second = List.of(kf("transform", "translateX(200px) rotate(360deg)"), kf("transform", "translateX(100%) scale(1)"), kf("transform", "none"), Keyframe.of());
            UIElement one = createDiv();
            inline(one, "width", "100px");
            Animation a1 = one.animate(first, 3000);
            Animation a2 = one.animate(second, 3000);
            UIElement two = createDiv();
            inline(two, "width", "100px");
            Animation a3 = two.animate(first, 3000);
            Animation a4 = two.animate(second, 3000);
            a1.pause();
            a2.pause();
            a3.pause();
            a4.pause();
            for (int i = 0; i <= 30; i++) {
                a2.currentTime(100 * i);
                a4.currentTime(100 * i);
                float progress = i / 30f;
                float x = Math.max(200 - 300 * progress, 0) + Math.max(0, -400 + 600 * progress);
                float[] expected = { 1, 0, 0, 1, x, 0 };
                assertArrayEquals("at " + i, matrix(two), matrix(one), 0.01f);
                assertArrayEquals("at " + i, expected, matrix(two), 0.01f);
            }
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

    /** The computed transform as the six cells of a 2D {@code matrix()}. */
    private float[] matrix(UIElement element) {
        frame(0);
        Transform transform = element.computedStyle().get(StylePropertyRegistry.TRANSFORM);
        float[] m = transform.applyTo(new Matrix4f(), 0f, 0f, element.box().width(), element.box().height(), 0f, 0f)
                .get(new float[16]);
        return new float[] { m[0], m[1], m[4], m[5], m[12], m[13] };
    }
}
