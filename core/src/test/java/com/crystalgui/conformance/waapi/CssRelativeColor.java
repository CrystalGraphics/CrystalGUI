package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animate-with-relative-color.html}. */
final class CssRelativeColor extends CssPage {

    CssRelativeColor() {
        super("css/css-animations/animate-with-relative-color.html",
                "@keyframes oklch { 0% { background: oklch(0% 0 0deg) } 100% { background: oklch(from oklch(0% 0 0deg) calc(l + 0.5) c h) } } @keyframes rgb { 0% { background: black } 100% { background: rgb(from green r g 255) } } #target { background: oklch(0% 0 0deg); animation-duration: 1s; animation-timing-function: linear; animation-play-state: paused; animation-fill-mode: forwards } .oklch { animation-name: oklch } .rgb { animation-name: rgb }");
        css("Animate from absolute oklch to relative oklch", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("oklch");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0 0 0)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.125 0 0)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.25 0 0)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.375 0 0)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.5 0 0)");
        });
        css("Animate from color keyword to relative rgb", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("rgb");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0 0 0)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.153779 -0.0126551 -0.0511623)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.307559 -0.0253101 -0.102325)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.461338 -0.0379652 -0.153487)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.615117 -0.0506203 -0.204649)");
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
