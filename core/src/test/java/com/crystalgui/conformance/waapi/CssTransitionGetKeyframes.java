package com.crystalgui.conformance.waapi;

import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/KeyframeEffect-getKeyframes.tentative.html}. */
final class CssTransitionGetKeyframes extends CssPage {

    CssTransitionGetKeyframes() {
        super("css/css-transitions/KeyframeEffect-getKeyframes.tentative.html",
                ":root { --var-100px: 100px }");
        css("KeyframeEffect.getKeyframes() returns expected frames for a simple transition", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "100px");
            frames(div.getAnimations().get(0), "left", "0px", "100px");
        });
        css("KeyframeEffect.getKeyframes() returns frames unaffected by a non-default easing function", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s steps(2,end)");
            style(div, "left", "100px");
            frames(div.getAnimations().get(0), "left", "0px", "100px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for a transition with a CSS variable endpoint", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "var(--var-100px)");
            frames(div.getAnimations().get(0), "left", "0px", "100px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for a transition after resetting the effect target", () -> {
            UIElement div = addDiv();
            style(div, "left", "0px");
            styleOf(div, "transition-property");
            style(div, "transition", "left 100s");
            style(div, "left", "100px");
            Animation anim = div.getAnimations().get(0);
            ((KeyframeEffect) anim.effect()).target(null);
            frames(anim, "left", "0px", "100px");
        });
        css("KeyframeEffect.getKeyframes() returns expected frames for a custom property transition", () -> {
            UIElement div = addDiv();
            style(div, "transition", "--foo 100s allow-discrete");
            style(div, "--foo", "10");
            styleOf(div, "color");
            style(div, "--foo", "20");
            styleOf(div, "color");
            frames(div.getAnimations().get(0), "--foo", "10", "20");
        });
    }

    private static void frames(Animation animation, String property, String from, String to) {
        List<Keyframe> frames = ((KeyframeEffect) animation.effect()).keyframes();
        assertEquals(2, frames.size());
        for (int i = 0; i < 2; i++) {
            assertEquals(i, frames.get(i).computedOffset(), 0);
            assertEquals(CgEasings.LINEAR, frames.get(i).easing());
            assertNull(frames.get(i).composite());
            assertEquals(Map.of(property, i == 0 ? from : to), frames.get(i).text());
        }
    }
}
