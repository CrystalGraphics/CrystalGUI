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

final class EffectComposition extends WaapiPage {

    EffectComposition() {
        super("web-animations/animation-model/combining-effects/effect-composition.html");
        test("accumulate onto the base value", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = div.animate(Keyframe.indexed().values("margin-left", "0px", "10px").composites(Composite.ACCUMULATE).build(), 100);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "15px");
        });
        test("accumulate onto the base value when the interval does not include the 0 or 1 keyframe", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "20px", "offset", "0.25"), kf("margin-left", "30px", "offset", "0.75"));
            effect(anim).composite(Composite.ACCUMULATE);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "35px");
        });
        test("accumulate onto an underlying animation value", () -> {
            UIElement div = createDiv();
            Animation a = div.animate(Keyframe.indexed().values("margin-left", "10px", "20px").composites(Composite.REPLACE).build(), 100);
            Animation b = div.animate(Keyframe.indexed().values("margin-left", "0px", "10px").composites(Composite.ACCUMULATE).build(), 100);
            a.currentTime(50);
            b.currentTime(50);
            assertStyle(div, "margin-left", "20px");
        });
        test("accumulate onto an underlying animation value with implicit from values", () -> {
            UIElement div = createDiv();
            Animation a = play(div, EffectTiming.of(100), kf("transform", "translateX(100px)"));
            Animation b = play(div, EffectTiming.of(100), kf("transform", "translateY(100px)"));
            effect(b).composite(Composite.ACCUMULATE);
            a.currentTime(50);
            b.currentTime(50);
            assertArrayEquals(new float[] { 1, 0, 0, 1, 50, 50 }, matrix(div), 0.01f);
        });
        test("accumulate onto an underlying animation value with implicit to values", () -> {
            UIElement div = createDiv();
            Animation a = play(div, EffectTiming.of(100), kf("transform", "translateX(100px)", "offset", "1"));
            Animation b = play(div, EffectTiming.of(100), kf("transform", "translateY(100px)", "offset", "1"));
            effect(b).composite(Composite.ACCUMULATE);
            a.currentTime(50);
            b.currentTime(50);
            assertArrayEquals(new float[] { 1, 0, 0, 1, 50, 50 }, matrix(div), 0.01f);
        });
        test("Composite when mixing accumulate and replace", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "10px", "composite", "accumulate"), kf("margin-left", "30px", "composite", "replace"));
            anim.currentTime(50);
            assertStyle(div, "margin-left", "25px");
        });
        test("accumulate specified on a keyframe overrides the composite mode of the effect", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "10px", "composite", "replace"), kf("margin-left", "20px"));
            effect(anim).composite(Composite.ACCUMULATE);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "20px");
        });
        test("unspecified composite mode on a keyframe is overriden by setting accumulate of the effect", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "10px", "composite", "replace"), kf("margin-left", "20px"));
            ready(anim);
            effect(anim).composite(Composite.ACCUMULATE);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "20px");
        });
        test("add onto the base value", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = div.animate(Keyframe.indexed().values("margin-left", "0px", "10px").composites(Composite.ADD).build(), 100);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "15px");
        });
        test("add onto the base value when the interval does not include the 0 or 1 keyframe", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "20px", "offset", "0.25"), kf("margin-left", "30px", "offset", "0.75"));
            effect(anim).composite(Composite.ADD);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "35px");
        });
        test("add onto an underlying animation value", () -> {
            UIElement div = createDiv();
            Animation a = div.animate(Keyframe.indexed().values("margin-left", "10px", "20px").composites(Composite.REPLACE).build(), 100);
            Animation b = div.animate(Keyframe.indexed().values("margin-left", "0px", "10px").composites(Composite.ADD).build(), 100);
            a.currentTime(50);
            b.currentTime(50);
            assertStyle(div, "margin-left", "20px");
        });
        test("add onto an underlying animation value with implicit from values", () -> {
            UIElement div = createDiv();
            Animation a = play(div, EffectTiming.of(100), kf("transform", "translateX(100px)"));
            Animation b = play(div, EffectTiming.of(100), kf("transform", "translateY(100px)"));
            effect(b).composite(Composite.ADD);
            a.currentTime(50);
            b.currentTime(50);
            assertArrayEquals(new float[] { 1, 0, 0, 1, 50, 50 }, matrix(div), 0.01f);
        });
        test("add onto an underlying animation value with implicit to values", () -> {
            UIElement div = createDiv();
            Animation a = play(div, EffectTiming.of(100), kf("transform", "translateX(100px)", "offset", "1"));
            Animation b = play(div, EffectTiming.of(100), kf("transform", "translateY(100px)", "offset", "1"));
            effect(b).composite(Composite.ADD);
            a.currentTime(50);
            b.currentTime(50);
            assertArrayEquals(new float[] { 1, 0, 0, 1, 50, 50 }, matrix(div), 0.01f);
        });
        test("Composite when mixing add and replace", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "10px", "composite", "add"), kf("margin-left", "30px", "composite", "replace"));
            anim.currentTime(50);
            assertStyle(div, "margin-left", "25px");
        });
        test("add specified on a keyframe overrides the composite mode of the effect", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "10px", "composite", "replace"), kf("margin-left", "20px"));
            effect(anim).composite(Composite.ADD);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "20px");
        });
        test("unspecified composite mode on a keyframe is overriden by setting add of the effect", () -> {
            UIElement div = createDiv();
            inline(div, "margin-left", "10px");
            Animation anim = play(div, EffectTiming.of(100), kf("margin-left", "10px", "composite", "replace"), kf("margin-left", "20px"));
            ready(anim);
            effect(anim).composite(Composite.ADD);
            anim.currentTime(50);
            assertStyle(div, "margin-left", "20px");
        });
        test("Composite replace fully replaces the underlying animation value", () -> {
            UIElement div = createDiv();
            Animation a0 = div.animate(Keyframe.indexed().values("margin-left", "10px", "20px").composites(Composite.REPLACE).build(), 100);
            Animation a1 = div.animate(Keyframe.indexed().values("margin-left", "0px", "10px").composites(Composite.ADD).build(), 100);
            Animation a2 = div.animate(Keyframe.indexed().values("margin-left", "20px", "30px").composites(Composite.REPLACE).build(), 100);
            Animation a3 = div.animate(Keyframe.indexed().values("margin-left", "30px", "40px").composites(Composite.ADD).build(), 100);
            a0.currentTime(50);
            a1.currentTime(50);
            a2.currentTime(50);
            a3.currentTime(50);
            assertStyle(div, "margin-left", "60px");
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
