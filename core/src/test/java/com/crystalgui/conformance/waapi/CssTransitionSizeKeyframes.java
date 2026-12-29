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

/** {@code css/css-transitions/KeyframeEffect-getKeyframes-width-and-height-transition.tentative.html}. */
final class CssTransitionSizeKeyframes extends CssPage {

    CssTransitionSizeKeyframes() {
        super("css/css-transitions/KeyframeEffect-getKeyframes-width-and-height-transition.tentative.html",
                ".animated-div { width: 100px; height: 100px }");
        css("getKeyframes() output for a width transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "width 10s");
            styleOf(div, "width");
            style(div, "width", "200px");
            frames(div.getAnimations().get(0), "width", "100px", "200px");
        });
        css("getKeyframes() output for a height transition", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "transition", "height 10s");
            styleOf(div, "height");
            style(div, "height", "200px");
            frames(div.getAnimations().get(0), "height", "100px", "200px");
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
