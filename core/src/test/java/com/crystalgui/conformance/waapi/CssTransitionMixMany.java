package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/animate-with-color-mix-variadic.html}. */
final class CssTransitionMixMany extends CssPage {

    CssTransitionMixMany() {
        super("css/css-transitions/animations/animate-with-color-mix-variadic.html",
                "#target-1, #target-2, #target-3, #target-4, #target-5, #target-6 { color: black; height: 100px; width: 100px; display: inline-block; transition: background-color 1s linear; } #target-1, #target-2.update-2 { background-color: color-mix(in srgb, currentcolor, white, black); } #target-3, #target-4.update-4 { background-color: color-mix(in srgb, currentcolor); } #target-5, #target-6.update-6 { background-color: color-mix(in srgb, red, lime, blue); } #target-1.update-1, #target-2, #target-3.update-3, #target-4, #target-5.update-5, #target-6 { background-color: rgb(0, 255, 0); }");
        css("Transition from color-mix with three colors and currentcolor to legacy rgb", () -> {
            UIElement div = addDiv();
            div.setId("target-1");
            styleOf(div, "background-color");
            div.addClass("update-1");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.4495 0 0)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.5538 -0.0585 0.0449)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.6580 -0.1169 0.0897)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.7622 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.8664 -0.2339 0.1795)");
        });
        css("Transition from legacy rgb to color-mix with three colors and currentcolor", () -> {
            UIElement div = addDiv();
            div.setId("target-2");
            styleOf(div, "background-color");
            div.addClass("update-2");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.8664 -0.2339 0.1795)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.7622 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.6580 -0.1169 0.0897)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.5538 -0.0585 0.0449)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.4495 0 0)");
        });
        css("Transition from color-mix with one color and currentcolor to legacy rgb", () -> {
            UIElement div = addDiv();
            div.setId("target-3");
            styleOf(div, "background-color");
            div.addClass("update-3");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0 0 0)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.2166 -0.0585 0.0449)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.4332 -0.1169 0.0897)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.6498 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.8664 -0.2339 0.1795)");
        });
        css("Transition from legacy rgb to color-mix with one color and currentcolor", () -> {
            UIElement div = addDiv();
            div.setId("target-4");
            styleOf(div, "background-color");
            div.addClass("update-4");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.8664 -0.2339 0.1795)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.6498 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.4332 -0.1169 0.0897)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.2166 -0.0585 0.0449)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0 0 0)");
        });
        css("Transition from color-mix with three colors to legacy rgb", () -> {
            UIElement div = addDiv();
            div.setId("target-5");
            styleOf(div, "background-color");
            div.addClass("update-5");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.4495 0 0)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.5538 -0.0585 0.0449)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.6580 -0.1169 0.0897)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.7622 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.8664 -0.2339 0.1795)");
        });
        css("Transition from legacy rgb to color-mix with three colors", () -> {
            UIElement div = addDiv();
            div.setId("target-6");
            styleOf(div, "background-color");
            div.addClass("update-6");
            Animation anim = div.getAnimations().get(0);
            ready(anim);
            anim.effect().updateTiming(anim.effect().timing().fill(EffectTiming.Fill.FORWARDS));
            anim.currentTime(0);
            assertColor(div, "oklab(0.8664 -0.2339 0.1795)");
            anim.currentTime(250);
            assertColor(div, "oklab(0.7622 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(div, "oklab(0.6580 -0.1169 0.0897)");
            anim.currentTime(750);
            assertColor(div, "oklab(0.5538 -0.0585 0.0449)");
            anim.currentTime(1000);
            assertColor(div, "oklab(0.4495 0 0)");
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
