package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/animate-with-color-mix.html}. */
final class CssTransitionMix extends CssPage {

    CssTransitionMix() {
        super("css/css-transitions/animations/animate-with-color-mix.html",
                "#target-1, #target-2, #target-3, #target-4, #target-5, #target-6 { color: black; height: 100px; width: 100px; display: inline-block; transition: background-color 1s linear; } #target-1, #target-2.update-2, #target-3, #target-4.update-4 { background-color: color-mix(in srgb, white 50%, currentcolor); } #target-1.update-1, #target-2 { background-color: rgb(0, 255, 0); } #target-3.update-3, #target-4 { background-color: color(srgb 0.0 1.0 0.0); } #target-5, #target-6.update-6 { background-color: color-mix(in srgb, transparent 50%, currentcolor); } #target-6, #target-5.update-5 { background-color: rgba(255, 255, 255, 0.75); }");
        css("Transition from color-mix to legacy rgb", () -> {
            UIElement div = addDiv();
            div.setId("target-1");
            styleOf(div, "background-color");
            div.addClass("update-1");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.5981 0 0)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.8664 -0.2338 0.1795)");
        });
        css("Transition from legacy rgb to color-mix", () -> {
            UIElement div = addDiv();
            div.setId("target-2");
            styleOf(div, "background-color");
            div.addClass("update-2");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.8664 -0.2338 0.1795)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.5981 0 0)");
        });
        css("Transition from color-mix to srgb", () -> {
            UIElement div = addDiv();
            div.setId("target-3");
            styleOf(div, "background-color");
            div.addClass("update-3");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.5981 0 0)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.8664 -0.2338 0.1795)");
        });
        css("Transition from srgb to color-mix", () -> {
            UIElement div = addDiv();
            div.setId("target-4");
            styleOf(div, "background-color");
            div.addClass("update-4");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.8664 -0.2338 0.1795)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.5981 0 0)");
        });
        css("Transition from color-mix with transparency to legacy rgba", () -> {
            UIElement div = addDiv();
            div.setId("target-5");
            styleOf(div, "background-color");
            div.addClass("update-5");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0 0 0 / 0.5)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.3330 0 0 / 0.5623)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.5997 0 0 / 0.6245)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.8180 0 0 / 0.6868)");
            anim.currentTime(1000);
            assertColor(div, "oklab(1 0 0 / 0.75)");
        });
        css("Transition from legacy rgba to color-mix with transparency", () -> {
            UIElement div = addDiv();
            div.setId("target-6");
            styleOf(div, "background-color");
            div.addClass("update-6");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(1 0 0 / 0.75)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.8180 0 0 / 0.6868)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.5997 0 0 / 0.6245)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.3330 0 0 / 0.5623)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0 0 0 / 0.5)");
        });
    }
    private void assertColor(UIElement element, String expected) {
        UIElement reference = addDiv();
        style(reference, "background-color", expected);
        int want = argb(styleOf(reference, "background-color")), has = argb(styleOf(element, "background-color"));
        for (int shift = 0; shift < 32; shift += 8) {
            if (Math.abs((want >>> shift & 255) - (has >>> shift & 255)) > 1) {
                throw new AssertionError(expected + " is " + Integer.toHexString(want) + ", was " + Integer.toHexString(has));
            }
        }
    }

    private static int argb(String computed) {
        return (int) Long.parseLong(computed.replaceAll("[^0-9-]", ""));
    }
}
