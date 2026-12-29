package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/missing-values-first-keyframe.html}. */
final class CssMissingFirst extends CssPage {

    CssMissingFirst() {
        super("css/css-animations/missing-values-first-keyframe.html",
                "#box1, #box2 { position: relative; width: 100px; height: 100px; left: 0 } #box1 { left: 200px; animation: move-left 2s paused linear } #box2 { transform: translateX(200px); animation: move-transform 2s paused linear } @keyframes move-left { 0% { opacity: 1 } 25% { opacity: 1 } 50% { left: 0; opacity: 1 } 100% { left: 0; opacity: 0 } } @keyframes move-transform { 0% { opacity: 1 } 25% { opacity: 1 } 50% { transform: translateX(0); opacity: 1 } 100% { transform: translateX(0); opacity: 0 } }");
        css("Missing property values in the first keyframe are correctly interpolated from a neutral keyframe value", () -> {
            UIElement box1 = addDiv();
            box1.setId("box1");
            UIElement box2 = addDiv();
            box2.setId("box2");
            for (Animation anim : document.getAnimations()) anim.currentTime(500);
            assertStyle(box1, "left", "100px");
            assertStyle(box2, "transform", "translateX(100px)");
        });
    }
}
