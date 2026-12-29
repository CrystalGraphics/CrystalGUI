package com.crystalgui.conformance.waapi;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/CSSAnimation-compositeOrder.tentative.html}. */
final class CssAnimationCompositeOrder extends CssPage {

    CssAnimationCompositeOrder() {
        super("css/css-animations/CSSAnimation-compositeOrder.tentative.html",
                "@keyframes margin50 { from { margin-left: 50px; } to { margin-left: 50px; } } @keyframes margin100 { from { margin-left: 100px; } to { margin-left: 100px; } }");
        css("Animations are composited by their order in the animation-name property.", () -> {
            UIElement div = addDiv("animation", "margin100 100s");
            assertStyle(div, "margin-left", "100px");
            style(div, "animation", "margin50 100s, margin100 100s");
            assertStyle(div, "margin-left", "100px");
        });
        css("Web-animation replaces CSS animation", () -> {
            UIElement div = addDiv();
            Animation a = div.animate(List.of(Keyframe.of().set("margin", "100px"), Keyframe.of().set("margin", "100px")), EffectTiming.of(100000));
            assertStyle(div, "margin-left", "100px");
            style(div, "animation", "margin50 100s");
            ready(a);
            frames(1);
            assertStyle(div, "margin-left", "100px");
        });
    }
}
