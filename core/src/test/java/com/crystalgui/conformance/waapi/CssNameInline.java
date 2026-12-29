package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-name-inline-style.html}. */
final class CssNameInline extends CssPage {

    CssNameInline() {
        super("css/css-animations/animation-name-inline-style.html",
                "#target { color: red } @keyframes green { from, to { color: green } }");
        css("Animation starts when the name is mutated via inline style", () -> {
            UIElement target = addDiv("animation-duration", "1s");
            target.setId("target");
            style(target, "animation-name", "none");
            styleOf(target, "color");
            assertStyle(target, "color", "rgb(255, 0, 0)");
            style(target, "animation-name", "green");
            frame(0);
            assertStyle(target, "color", "rgb(0, 128, 0)");
        });
    }
}
