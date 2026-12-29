package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animate-with-color-mix.html}. */
final class CssColorMix extends CssPage {

    CssColorMix() {
        super("css/css-animations/animate-with-color-mix.html",
                "@keyframes missing-from-legacy-to { to { background-color: rgb(0, 255, 0) } } @keyframes missing-to-legacy-from { from { background-color: rgb(0, 255, 0) } } @keyframes missing-from-srgb-to { to { background-color: color(srgb 0 1 0) } } @keyframes missing-to-srgb-from { from { background-color: color(srgb 0 1 0) } } @keyframes missing-from-rgba-to { to { background-color: rgba(255, 255, 255, 0.75) } } @keyframes missing-to-rgba-from { from { background-color: rgba(255, 255, 255, 0.75) } } #target { color: black; background-color: color-mix(in srgb, white 50%, currentColor); animation-duration: 1s; animation-timing-function: linear; animation-play-state: paused; animation-fill-mode: forwards } .missing-from-legacy-to { animation-name: missing-from-legacy-to } .missing-to-legacy-from { animation-name: missing-to-legacy-from } .missing-from-srgb-to { animation-name: missing-from-srgb-to } .missing-to-srgb-from { animation-name: missing-to-srgb-from } .missing-from-rgba-to { background-color: color-mix(in srgb, transparent 50%, currentColor) } .missing-from-rgba-to { animation-name: missing-from-rgba-to } .missing-to-rgba-from { background-color: color-mix(in srgb, transparent 50%, currentColor) } .missing-to-rgba-from { animation-name: missing-to-rgba-from }");
        css("Animate from neutral keyframe with color-mix to legacy rgb", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("missing-from-legacy-to");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.5981 0 0)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.8664 -0.2338 0.1795)");
        });
        css("Animate from legacy rgb to neutral keyframe with color-mix", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("missing-to-legacy-from");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.8664 -0.2338 0.1795)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.5981 0 0)");
        });
        css("Animate from neutral keyframe with color-mix to srgb", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("missing-from-srgb-to");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.5981 0 0)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.8664 -0.2338 0.1795)");
        });
        css("Animate from srgb to neutral keyframe with color-mix", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("missing-to-srgb-from");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.8664 -0.2338 0.1795)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.7994 -0.1754 0.1346)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.7323 -0.1169 0.0898)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.6652 -0.0584 0.0449)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.5981 0 0)");
        });
        css("Animate from color-mix with transparency to legacy rgba", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("missing-from-rgba-to");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(0.5981 0 0)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.6784 0 0 / 0.9373)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.7702 0 0 / 0.8745)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.8762 0 0 / 0.8118)");
            anim.currentTime(1000);
            assertColor(target, "oklab(1 0 0 / 0.75)");
        });
        css("Animate from legacy rgba to color-mix with transparency", () -> {
            UIElement target = addDiv();
            target.setId("target");
            target.addClass("missing-to-rgba-from");
            Animation anim = target.getAnimations().get(0);
            anim.currentTime(0);
            assertColor(target, "oklab(1 0 0 / 0.75)");
            anim.currentTime(250);
            assertColor(target, "oklab(0.8762 0 0 / 0.8118)");
            anim.currentTime(500);
            assertColor(target, "oklab(0.7702 0 0 / 0.8745)");
            anim.currentTime(750);
            assertColor(target, "oklab(0.6784 0 0 / 0.9373)");
            anim.currentTime(1000);
            assertColor(target, "oklab(0.5981 0 0)");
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
