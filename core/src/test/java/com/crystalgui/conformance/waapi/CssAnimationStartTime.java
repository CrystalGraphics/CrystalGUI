package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-startTime.tentative.html}. */
final class CssAnimationStartTime extends CssPage {

    CssAnimationStartTime() {
        super("css/css-animations/CSSAnimation-startTime.tentative.html",
                ".animated-div { margin-left: 10px; animation-timing-function: linear !important; } @keyframes anim { from { margin-left: 100px; } to { margin-left: 200px; } }");
        css("The start time of a CSS animation can be set", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            double time = timelineTime();
            animation.startTime(time);
            assertTime(time, animation.startTime());
        });
        css("The start time can be set to seek a CSS animation", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            animation.startTime(timelineTime() - 150 * SEC);
            assertStyle(div, "margin-left", "150px");
        });
        css("Seeking a CSS animation using the start time dispatches animation events", () -> {
            UIElement div = addDiv();
            div.addClass("animated-div");
            style(div, "animation", "anim 100s 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            animation.startTime(timelineTime() - 100 * SEC);
            waitFor(div, AnimationPhase.START);
            animation.startTime(timelineTime() - 200 * SEC);
            waitFor(div, AnimationPhase.END);
        });
    }
}
