package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;

/** {@code css/css-animations/CSSAnimation-animationName.tentative.html}. */
final class CssAnimationName extends CssPage {

    CssAnimationName() {
        super("css/css-animations/CSSAnimation-animationName.tentative.html",
                "@keyframes xyz { to { left: 100px } }");
        css("Animation name makes keyframe rule", () -> {
            assertEquals("xyz", addDiv("animation", "xyz 100s").getAnimations().get(0).animationName());
        });
        css("Escaped animation name", () -> {
            assertEquals("xyz", addDiv("animation", "x\\yz 100s").getAnimations().get(0).animationName());
        });
        css("Animation name with hex-escape", () -> {
            assertEquals("xyz", addDiv("animation", "x\\79 z 100s").getAnimations().get(0).animationName());
        });
    }
}
