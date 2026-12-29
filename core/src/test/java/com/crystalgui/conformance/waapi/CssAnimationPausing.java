package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-pausing.tentative.html}. */
final class CssAnimationPausing extends CssPage {

    CssAnimationPausing() {
        super("css/css-animations/CSSAnimation-pausing.tentative.html",
                "@keyframes anim { 0% { margin-left: 0px } 100% { margin-left: 10000px } }");
        css("play() overrides animation-play-state", () -> {
            UIElement div = addDiv("animation", "anim 1000s paused");
            Animation animation = div.getAnimations().get(0);
            animation.play();
            ready(animation);
            frame(16);
            assertEquals(PlayState.RUNNING, animation.playState());
            style(div, "animation-play-state", "running");
            animation.playState();
            style(div, "animation-play-state", "paused");
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("play() does NOT override the animation-play-state if there was an error", () -> {
            UIElement div = addDiv("animation", "anim 100s infinite paused");
            Animation animation = div.getAnimations().get(0);
            animation.playbackRate(-1);
            animation.currentTime(-1.0);
            assertInvalidState(animation::play);
            assertEquals(PlayState.PAUSED, animation.playState());
            animation.playbackRate(1);
            style(div, "animation-play-state", "running");
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("pause() overrides animation-play-state", () -> {
            UIElement div = addDiv("animation", "anim 1000s paused");
            Animation animation = div.getAnimations().get(0);
            animation.pause();
            style(div, "animation-play-state", "running");
            animation.playState();
            ready(animation);
            frame(16);
            assertEquals(PlayState.PAUSED, animation.playState());
            style(div, "animation-play-state", "paused");
            animation.playState();
            style(div, "animation-play-state", "running");
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        css("reverse() overrides animation-play-state when it starts playing the animation", () -> {
            UIElement div = addDiv("animation", "anim 100s paused");
            Animation animation = div.getAnimations().get(0);
            animation.reverse();
            assertEquals(PlayState.RUNNING, animation.playState());
            style(div, "animation-play-state", "running");
            animation.playState();
            style(div, "animation-play-state", "paused");
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("reverse() does NOT override animation-play-state if the animation is already running", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            animation.reverse();
            assertEquals(PlayState.RUNNING, animation.playState());
            style(div, "animation-play-state", "paused");
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        css("Setting the startTime to null overrides animation-play-state if the animation is already running", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            animation.startTime(null);
            assertEquals(PlayState.PAUSED, animation.playState());
            style(div, "animation-play-state", "paused");
            animation.playState();
            style(div, "animation-play-state", "running");
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        css("Setting the startTime to non-null overrides animation-play-state if the animation is paused", () -> {
            UIElement div = addDiv("animation", "anim 100s paused");
            Animation animation = div.getAnimations().get(0);
            animation.startTime(timelineTime());
            assertEquals(PlayState.RUNNING, animation.playState());
            style(div, "animation-play-state", "running");
            animation.playState();
            style(div, "animation-play-state", "paused");
            assertEquals(PlayState.RUNNING, animation.playState());
        });
        css("Setting the startTime to non-null does NOT override the animation-play-state if the animation is already running", () -> {
            UIElement div = addDiv("animation", "anim 100s");
            Animation animation = div.getAnimations().get(0);
            animation.startTime(timelineTime());
            style(div, "animation-play-state", "paused");
            assertEquals(PlayState.PAUSED, animation.playState());
        });
        css("Setting the current time completes a pending pause", () -> {
            UIElement div = addDiv("animation", "anim 1000s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            style(div, "animation-play-state", "paused");
            assertTrue(animation.pending() && animation.playState() == PlayState.PAUSED);
            animation.currentTime(5 * SEC);
            assertEquals(PlayState.PAUSED, animation.playState());
            assertNull(animation.startTime());
            assertTime(5 * SEC, animation.currentTime());
            ready(animation);
        });
    }
}
