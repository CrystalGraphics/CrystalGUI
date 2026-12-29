package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/missing-values-last-keyframe.html}. */
final class CssMissingLast extends CssPage {

    CssMissingLast() {
        super("css/css-animations/missing-values-last-keyframe.html",
                "#box1, #box2 { position: relative; width: 100px; height: 100px; left: 0 } #box1 { left: 200px; animation: move-left 10s linear } #box2 { transform: translateX(200px); animation: move-transform 10s linear } @keyframes move-left { 0% { left: 0; opacity: 0 } 50% { left: 0; opacity: 1 } 75% { opacity: 1 } 100% { opacity: 1 } } @keyframes move-transform { 0% { transform: translateX(0); opacity: 0 } 50% { transform: translateX(0); opacity: 1 } 75% { opacity: 1 } 100% { opacity: 1 } }");
        css("Missing property values in the last keyframe are correctly interpolated from a neutral keyframe value", () -> {
            UIElement box1 = addDiv();
            box1.setId("box1");
            UIElement box2 = addDiv();
            box2.setId("box2");
            for (Animation anim : document.getAnimations()) anim.currentTime(7500);
            assertStyle(box1, "left", "100px");
            assertStyle(box2, "transform", "translateX(100px)");
        });
    }
}
