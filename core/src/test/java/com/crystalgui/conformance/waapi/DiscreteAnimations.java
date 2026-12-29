package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

final class DiscreteAnimations extends WaapiPage {

    DiscreteAnimations() {
        super("web-animations/animation-model/animation-types/discrete.html");
        test("Test animating discrete values", () -> {
            UIElement div = createDiv();
            Animation anim = div.animate(Keyframe.indexed().values("font-style", "normal", "italic").build(), EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS));
            frame(0);
            assertStyle(div, "font-style", "normal");
            anim.currentTime(499.0);
            frame(0);
            assertStyle(div, "font-style", "normal");
            anim.currentTime(500.0);
            frame(0);
            assertStyle(div, "font-style", "italic");
            anim.finish();
            frame(0);
            assertStyle(div, "font-style", "italic");
        });
        test("Test discrete animation is used when interpolation fails", () -> {
            UIElement div = createDiv();
            String original = height(div);
            Animation anim = div.animate(Keyframe.indexed().values("height", "auto", "200px").build(), EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS));
            assertEquals(original, height(div));
            anim.currentTime(499.0);
            frame(0);
            assertEquals(original, height(div));
            anim.currentTime(500.0);
            frame(0);
            assertStyle(div, "height", "200px");
            anim.finish();
            frame(0);
            assertStyle(div, "height", "200px");
        });
        test("Test discrete animation is used only for pairs of values that cannot be interpolated", () -> {
            UIElement div = createDiv();
            String original = height(div);
            Animation anim = div.animate(Keyframe.indexed().values("height", "auto", "200px", "300px", "auto", "400px").build(), EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS));
            assertEquals(original, height(div));
            anim.currentTime(125.0);
            frame(0);
            assertStyle(div, "height", "200px");
            anim.currentTime(375.0);
            frame(0);
            assertStyle(div, "height", "250px");
            anim.currentTime(625.0);
            frame(0);
            assertEquals(original, height(div));
            anim.currentTime(875.0);
            frame(0);
            assertStyle(div, "height", "400px");
        });
        test("Test the 50% switch point for discrete animation is based on the effect easing", () -> {
            UIElement div = createDiv();
            Animation anim = div.animate(Keyframe.indexed().values("font-style", "normal", "italic").build(), EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS).easing("cubic-bezier(0.68,0,1,0.01)"));
            frame(0);
            assertStyle(div, "font-style", "normal");
            anim.currentTime(940.0);
            frame(0);
            assertStyle(div, "font-style", "normal");
            anim.currentTime(960.0);
            frame(0);
            assertStyle(div, "font-style", "italic");
        });
        test("Test the 50% switch point for discrete animation is based on the keyframe easing", () -> {
            UIElement div = createDiv();
            Animation anim = div.animate(List.of(Keyframe.of().set("font-style", "normal").easing("cubic-bezier(0.68,0,1,0.01)"),
                    Keyframe.of().set("font-style", "italic")), EffectTiming.of(1000).fill(EffectTiming.Fill.FORWARDS));
            frame(0);
            assertStyle(div, "font-style", "normal");
            anim.currentTime(940.0);
            frame(0);
            assertStyle(div, "font-style", "normal");
            anim.currentTime(960.0);
            frame(0);
            assertStyle(div, "font-style", "italic");
        });
    }

    private String height(UIElement element) {
        frame(0);
        return String.valueOf((Object) element.computedStyle().get(StylePropertyRegistry.byName("height")));
    }
}
