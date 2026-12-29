package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-css-variable-in-keyframe-adjusted.html}. */
final class CssVariableAdjusted extends CssPage {

    CssVariableAdjusted() {
        super("css/css-animations/animation-css-variable-in-keyframe-adjusted.html",
                "@keyframes anim { from { margin-left: var(--margin-left) } to { margin-left: calc(var(--margin-left) * 2) } }");
        css("Animations reflect changes to variables on element", () -> {
            UIElement div = addDiv();
            style(div, "--margin-left", "100px");
            style(div, "animation", "anim 1s linear");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(500);
            assertStyle(div, "margin-left", "150px");
            style(div, "--margin-left", "200px");
            assertStyle(div, "margin-left", "300px");
        });
        css("Animations reflect changes to variables on parent element", () -> {
            UIElement parent = addDiv();
            UIElement div = addTo(parent);
            style(parent, "--margin-left", "100px");
            style(div, "animation", "anim 1s linear");
            Animation animation = div.getAnimations().get(0);
            animation.currentTime(500);
            assertStyle(div, "margin-left", "150px");
            style(parent, "--margin-left", "200px");
            assertStyle(div, "margin-left", "300px");
        });
    }
}
