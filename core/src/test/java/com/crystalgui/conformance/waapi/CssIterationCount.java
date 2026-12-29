package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-iteration-count-009.html}. */
final class CssIterationCount extends CssPage {

    CssIterationCount() {
        super("css/css-animations/animation-iteration-count-009.html",
                "@keyframes margin-animation { from { margin-left: 0px } to { margin-left: 100px } }");
        css("Basic floating point iteration count", () -> {
            UIElement div = addDiv("animation", "margin-animation 1s -10s linear 1.5 normal forwards paused");
            assertStyle(div, "margin-left", "50px");
        });
        css("Floating point iteration count after multiple iterations", () -> {
            UIElement div = addDiv("animation", "margin-animation 1s -10s linear 3.25 normal forwards paused");
            assertStyle(div, "margin-left", "25px");
        });
        css("Floating point iteration count during first iteration", () -> {
            UIElement div = addDiv("animation", "margin-animation 1s -10s linear 0.75 normal forwards paused");
            assertStyle(div, "margin-left", "75px");
        });
        css("Floating point iteration count with alternating directions", () -> {
            UIElement div = addDiv("animation", "margin-animation 1s -10s linear 1.75 alternate forwards paused");
            assertStyle(div, "margin-left", "25px");
        });
    }
}
