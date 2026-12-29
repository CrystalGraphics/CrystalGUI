package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-finished.tentative.html}. */
final class CssAnimationFinished extends CssPage {

    CssAnimationFinished() {
        super("css/css-animations/CSSAnimation-finished.tentative.html",
                "@keyframes abc { to { transform: translate(10px) } } @keyframes def {}");
        css("finished promise is rejected when an animation is canceled by resetting the animation property", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            CompletionStage<Animation> original = animation.finished();
            style(div, "animation", "");
            styleOf(div, "animation-name");
            frame(16);
            assertAborted(original);
            assertNotSame(original, animation.finished());
        });
        css("finished promise is rejected when an animation is canceled by changing the animation property", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            CompletionStage<Animation> original = animation.finished();
            style(div, "animation", "def 100s");
            styleOf(div, "animation-name");
            frame(16);
            assertAborted(original);
            assertNotSame(original, animation.finished());
        });
        css("finished promise is not reset when animationPlayState is set to running", () -> {
            UIElement div = addDiv("animation", "abc 100s");
            Animation animation = div.getAnimations().get(0);
            CompletionStage<Animation> original = animation.finished();
            animation.currentTime(100 * SEC);
            finished(animation);
            style(div, "animation-play-state", "running");
            frames(2);
            assertSame(original, animation.finished());
            assertTime(100 * SEC, animation.currentTime());
        });
    }
}
