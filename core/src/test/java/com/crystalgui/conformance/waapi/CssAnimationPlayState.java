package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-playState.tentative.html}. */
final class CssAnimationPlayState extends CssPage {

    CssAnimationPlayState() {
        super("css/css-animations/CSSAnimation-playState.tentative.html",
                "@keyframes anim { }");
        css("A new CSS animation is initially play-pending", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            assertTrue(animation.pending());
            assertEquals(PlayState.RUNNING, animation.playState());
            assertNull(animation.startTime());
        });
        css("Animation returns correct playState when paused", () -> {
            UIElement div = addDiv("animation", "anim 1000s paused");
            Animation animation = div.getAnimations().get(0);
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        css("Animation.playState updates when paused by script", () -> {
            UIElement div = addDiv("animation", "anim 1000s");
            Animation animation = div.getAnimations().get(0);
            animation.pause();
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        css("Animation.playState updates when resumed by setting style", () -> {
            UIElement div = addDiv("animation", "anim 1000s paused");
            Animation animation = div.getAnimations().get(0);
            style(div, "animation-play-state", "running");
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("Animation returns correct playState when canceled", () -> {
            UIElement div = addDiv("animation", "anim 1000s");
            Animation animation = div.getAnimations().get(0);
            animation.cancel();
            assertEquals(PlayState.IDLE, animation.playState());
        });
    }
}
