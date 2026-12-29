package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-ready.tentative.html}. */
final class CssAnimationReady extends CssPage {

    CssAnimationReady() {
        super("css/css-animations/CSSAnimation-ready.tentative.html",
                "@keyframes abc { to { transform: translate(10px) } }");
        css("A new ready promise is created when setting animation-play-state: running", () -> {
            UIElement div = addDiv("animation", "abc 100s paused");
            Animation animation = div.getAnimations().get(0);
            CompletionStage<Animation> original = animation.ready();
            ready(animation);
            style(div, "animation-play-state", "running");
            assertNotSame(original, animation.ready());
        });
        css("ready promise is rejected when an animation is canceled by resetting the animation property", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            assertTrue(animation.pending());
            CompletionStage<Animation> readied = animation.ready();
            style(div, "animation", "");
            styleOf(div, "animation-name");
            frame(16);
            assertAborted(readied);
        });
        css("ready promise is rejected when an animation is canceled by updating the animation property", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            assertTrue(animation.pending());
            CompletionStage<Animation> readied = animation.ready();
            style(div, "animation", "def 100s");
            styleOf(div, "animation-name");
            frame(16);
            assertAborted(readied);
        });
        css("A new ready promise is created when setting animation-play-state: paused", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            CompletionStage<Animation> original = animation.ready();
            ready(animation);
            style(div, "animation-play-state", "paused");
            assertNotSame(original, animation.ready());
        });
        css("Pausing twice re-uses the same Promise", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            style(div, "animation-play-state", "paused");
            CompletionStage<Animation> first = animation.ready();
            animation.pause();
            assertSame(first, animation.ready());
        });
    }
}
