package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.Animation;

/** {@code css/css-animations/CSSAnimation-id.tentative.html}. */
final class CssAnimationId extends CssPage {

    CssAnimationId() {
        super("css/css-animations/CSSAnimation-id.tentative.html",
                "@keyframes abc { }");
        css("Animation.id for CSS Animations", () -> {
            Animation animation = addDiv("animation", "abc 100s").getAnimations().get(0);
            assertEquals("", animation.id());
            animation.id("anim");
            assertEquals("anim", animation.id());
        });
    }
}
