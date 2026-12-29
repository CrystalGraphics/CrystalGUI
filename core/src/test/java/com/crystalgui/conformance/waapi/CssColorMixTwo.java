package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animate-with-color-mix-2.html}. */
final class CssColorMixTwo extends CssPage {

    CssColorMixTwo() {
        super("css/css-animations/animate-with-color-mix-2.html",
                "@keyframes colorize { from { background-color: color-mix(in srgb, black 50%, currentcolor) } to { background-color: color-mix(in srgb, white 50%, currentcolor) } } #target { color: green; animation: colorize 1s linear paused forwards }");
        css("animate-with-color-mix-2", () -> {
            UIElement target = addDiv();
            target.setId("target");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.321876 -0.0868704 0.066684)");
            anim.currentTime(200);
            assertColor(target, "oklab(0.406791 -0.0876562 0.0663775)");
            anim.currentTime(400);
            assertColor(target, "oklab(0.491706 -0.088442 0.066071)");
            anim.currentTime(600);
            assertColor(target, "oklab(0.576621 -0.0892277 0.0657646)");
            anim.currentTime(800);
            assertColor(target, "oklab(0.661536 -0.0900135 0.0654581)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.746451 -0.0907992 0.0651516)");
        });
    }

    /** {@code assert_oklab_color}: the background, within a step of each channel. */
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
