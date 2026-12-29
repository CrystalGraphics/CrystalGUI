package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-canceling.tentative.html}. */
final class CssAnimationCanceling extends CssPage {

    CssAnimationCanceling() {
        super("css/css-animations/CSSAnimation-canceling.tentative.html",
                "@keyframes translateAnim { to { transform: translate(100px) } } @keyframes marginLeftAnim { to { margin-left: 100px } } @keyframes marginLeftAnim100To200 { from { margin-left: 100px } to { margin-left: 200px } }");
        css("Animated style is cleared after canceling a running CSS animation", () -> {
            UIElement div = addDiv("animation", "translateAnim 100s");
            Animation animation = div.getAnimations().get(0);
            String none = computed(createDiv(), "transform");
            ready(animation);
            frame(16);
            assertNotEquals(none, styleOf(div, "transform"));
            animation.cancel();
            assertEquals(none, styleOf(div, "transform"));
        });
        css("Animated style is cleared after canceling a filling CSS animation", () -> {
            UIElement div = addDiv("animation", "translateAnim 100s forwards");
            Animation animation = div.getAnimations().get(0);
            String none = computed(createDiv(), "transform");
            animation.finish();
            ready(animation);
            frame(16);
            assertNotEquals(none, styleOf(div, "transform"));
            animation.cancel();
            assertEquals(none, styleOf(div, "transform"));
        });
        css("After canceling an animation, it can still be seeked", () -> {
            UIElement div = addDiv("animation", "marginLeftAnim 100s linear");
            Animation animation = div.getAnimations().get(0);
            animation.cancel();
            assertStyle(div, "margin-left", "0px");
            animation.currentTime(50 * SEC);
            assertStyle(div, "margin-left", "50px");
        });
        css("After canceling an animation, it can still be re-used", () -> {
            UIElement div = addDiv("animation", "marginLeftAnim100To200 100s linear");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.cancel();
            assertStyle(div, "margin-left", "0px");
            animation.play();
            assertStyle(div, "margin-left", "100px");
            ready(animation);
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("After canceling an animation, updating animation properties doesn't make it live again", () -> {
            UIElement div = addDiv("animation", "marginLeftAnim100To200 100s linear");
            Animation animation = div.getAnimations().get(0);
            animation.cancel();
            assertStyle(div, "margin-left", "0px");
            style(div, "animation-duration", "200s");
            assertStyle(div, "margin-left", "0px");
            assertEquals(PlayState.IDLE, animation.playState());
        });
        css("After canceling an animation, updating animation-play-state doesn't make it live again", () -> {
            UIElement div = addDiv("animation", "marginLeftAnim100To200 100s linear");
            Animation animation = div.getAnimations().get(0);
            animation.cancel();
            assertStyle(div, "margin-left", "0px");
            style(div, "animation-play-state", "running");
            assertEquals(PlayState.IDLE, animation.playState());
            style(div, "animation-play-state", "paused");
            assertEquals(PlayState.IDLE, animation.playState());
            style(div, "animation-play-state", "running");
            assertEquals(PlayState.IDLE, animation.playState());
        });
        css("Setting animation-name to 'none' cancels the animation", () -> {
            UIElement div = addDiv("animation", "translateAnim 10s both");
            Animation animation = div.getAnimations().get(0);
            style(div, "margin-left", "0px");
            ready(animation);
            assertEquals(PlayState.RUNNING, animation.playState());
            style(div, "animation-name", "none");
            frame(16);
            assertEquals(PlayState.IDLE, animation.playState());
            assertStyle(div, "margin-left", "0px");
        });
        css("Setting display:none on an element cancel its animations", () -> {
            UIElement div = addDiv("animation", "translateAnim 10s both");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            assertEquals(PlayState.RUNNING, animation.playState());
            style(div, "display", "none");
            frame(16);
            assertEquals(PlayState.IDLE, animation.playState());
        });
        css("Setting display:none on an ancestor element cancels animations on descendants", () -> {
            UIElement parent = addDiv();
            UIElement child = addTo(parent, "animation", "translateAnim 10s both");
            Animation animation = child.getAnimations().get(0);
            ready(animation);
            assertEquals(PlayState.RUNNING, animation.playState());
            style(parent, "display", "none");
            frame(16);
            assertEquals(PlayState.IDLE, animation.playState());
        });
    }
}
