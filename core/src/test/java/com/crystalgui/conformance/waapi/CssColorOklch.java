package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animate-with-background-color-oklch-002.html}. */
final class CssColorOklch extends CssPage {

    CssColorOklch() {
        super("css/css-animations/animate-with-background-color-oklch-002.html",
                "@keyframes bg-color-oklch { to { background-color: oklch(45% 0.2 264) } } @keyframes bg-mix-color-oklch { to { background-color: color-mix(in oklch, oklch(45% 0.2 264), oklch(45% 0.2 264)) } } #target { background: #ff0000; animation-duration: 1s; animation-timing-function: linear; animation-play-state: paused; animation-fill-mode: forwards } .bg-color-oklch { animation-name: bg-color-oklch } .bg-mix-color-oklch { animation-name: bg-mix-color-oklch }");
        css("Animate from legacy rgb to oklch", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("bg-color-oklch");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.627955 0.224863 0.125846)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.583475 0.163433 0.0446685)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.538983 0.101987 -0.0365225)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.494492 0.0405407 -0.117713)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.45 -0.0209057 -0.198904)");
        });
        css("Animate from legacy rgb to color-mix oklch", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("bg-mix-color-oklch");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.627955 0.224863 0.125846)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.583475 0.163433 0.0446685)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.538983 0.101987 -0.0365225)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.494492 0.0405407 -0.117713)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.45 -0.0209057 -0.198904)");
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
