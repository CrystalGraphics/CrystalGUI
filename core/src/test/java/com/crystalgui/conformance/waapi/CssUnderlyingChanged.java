package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-change-underlying-value-changed-in-flight.html}. */
final class CssUnderlyingChanged extends CssPage {

    CssUnderlyingChanged() {
        super("css/css-animations/animation-change-underlying-value-changed-in-flight.html",
                "@keyframes implicit-from { to { margin-left: 100px } } @keyframes implicit-to { from { margin-left: 100px } }");
        css("Changing the underlying value of an animated property with an implicit 0% keyframe", () -> {
            UIElement div = addDiv("animation", "implicit-from 10s paused steps(2, start)");
            assertStyle(div, "margin-left", "50px");
            style(div, "margin-left", "200px");
            assertStyle(div, "margin-left", "150px");
        });
        css("Changing the underlying value of an animated property with an implicit 100% keyframe", () -> {
            UIElement div = addDiv("animation", "implicit-to 10s paused steps(2, start)");
            assertStyle(div, "margin-left", "50px");
            style(div, "margin-left", "200px");
            assertStyle(div, "margin-left", "150px");
        });
    }
}
